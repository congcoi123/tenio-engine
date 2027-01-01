#!/usr/bin/env python3
"""Run the current Engine workloads and record fresh, categorized benchmark evidence."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import time

ROOT = Path(__file__).resolve().parent.parent
RESULTS = ROOT / "benchmarks" / "target"
QUICK = ("EnginePressureTest",)
EXTENDED = ("EnginePressureTest", "WorldPerformanceTest")
SUITES = re.compile(r"Tests run: (\d+), Failures: (\d+), Errors: (\d+), Skipped: (\d+).*? -- in ([\w.$]+)\s*$", re.MULTILINE)
METRIC = re.compile(r"^TENIO_BENCHMARK (\S+) operations=(\d+) nanos=(\d+) nsPerOp=([\d.]+) observed=(\d+)$", re.MULTILINE)
AOI = re.compile(r"^(distributed-\d+|hotspot-\d+|spatial entities=).*?$", re.MULTILINE)


def run():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--suite", choices=("quick", "extended"), default="quick")
    parser.add_argument("--maven", default="mvn.cmd" if os.name == "nt" else "mvn")
    parser.add_argument("--repo", "--repository", dest="repository", type=Path)
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--json-only", action="store_true")
    args = parser.parse_args()
    RESULTS.mkdir(parents=True, exist_ok=True)
    out = Path(tempfile.mkdtemp(prefix="run-", dir=RESULTS))
    requested = EXTENDED if args.suite == "extended" else QUICK
    command = [args.maven, "--batch-mode", "--no-transfer-progress", "-Dstyle.color=never", "-Pbenchmarks"]
    if args.offline:
        command.append("-o")
    if args.repository:
        command.append("-Dmaven.repo.local=" + str(args.repository.resolve()))
    command += ["-Dtenio.build.directory=" + str(out / "build"), "-Dtest=" + ",".join(requested), "test"]
    log = out / "maven.log"
    started = time.monotonic()
    evidence = {"suite": args.suite, "status": "failed", "log": str(log)}
    try:
        with log.open("w", encoding="utf-8") as handle:
            result = subprocess.run(command, cwd=ROOT, stdout=handle, stderr=subprocess.STDOUT,
                                    timeout=1200, check=False)
        text = re.sub(r"\x1b\[[0-?]*[ -/]*[@-~]", "", log.read_text(encoding="utf-8", errors="replace"))
        runs = {}
        for ran, failed, errored, skipped, qualified in SUITES.findall(text):
            name = qualified.rsplit(".", 1)[-1]
            if name in requested:
                if name in runs:
                    raise ValueError(f"Duplicate suite: {name}")
                runs[name] = dict(zip(("tests", "failures", "errors", "skipped"),
                                      map(int, (ran, failed, errored, skipped))))
        if result.returncode or set(runs) != set(requested):
            raise ValueError("Maven failed or a requested suite did not execute")
        if any(not row["tests"] or row["failures"] or row["errors"] or row["skipped"] for row in runs.values()):
            raise ValueError("A requested test suite did not pass completely")
        metrics = {}
        for label, operations, nanos, per_op, observed in METRIC.findall(text):
            if label in metrics:
                raise ValueError(f"Duplicate measurement: {label}")
            metrics[label] = {"operations": int(operations), "nanos": int(nanos),
                              "nanosPerOperation": float(per_op), "observed": int(observed)}
        if set(metrics) != {"ecs-ownership", "physics-queries", "bounded-scheduler"}:
            raise ValueError("Incomplete Engine measurements")
        aoi = [match.group(0) for match in AOI.finditer(text)]
        if args.suite == "extended" and not all(any(row.startswith(label) for row in aoi)
                                                     for label in ("spatial entities=", "distributed-100 ",
                                                                   "distributed-500 ", "distributed-1000 ",
                                                                   "hotspot-500 ")):
            raise ValueError("Incomplete AOI measurements")
        evidence.update(status="passed", tests=runs, metrics=metrics, aoi=aoi)
    except (OSError, ValueError, subprocess.TimeoutExpired) as failure:
        evidence["error"] = str(failure)
    evidence["seconds"] = round(time.monotonic() - started, 3)
    receipt = out / "receipt.json"
    receipt.write_text(json.dumps(evidence, indent=2) + "\n", encoding="utf-8")
    if args.json_only:
        print(json.dumps(evidence))
    else:
        print(f"TenIO Engine benchmark | {args.suite} | {evidence['status'].upper()}")
        for label, row in evidence.get("metrics", {}).items():
            print(f"{label:24} {row['operations']:>10,} operations | {row['nanosPerOperation']:>12,.3f} ns/op")
        for line in evidence.get("aoi", ()):
            print(line)
        if "error" in evidence:
            print(evidence["error"], file=sys.stderr)
        print(f"Receipt: {receipt}")
    return 0 if evidence["status"] == "passed" else 1


if __name__ == "__main__":
    sys.exit(run())
