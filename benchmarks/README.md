<p align="center">
  <a href="https://github.com/congcoi123/tenio"><img src="https://raw.githubusercontent.com/congcoi123/tenio/master/assets/tenio-github-logo.png" alt="TenIO"></a>
</p>

<h1 align="center">TenIO Engine Benchmarks</h1>

[Engine](../README.md) | [World integration](../docs/WORLD-REVIEW.md) | [License](../LICENSE)

The headless benchmarks exercise the current simulation primitives. Java 21, Maven and Python 3 are required.

| Catalogue | Suite | Workload and measured result |
| --- | --- | --- |
| ECS ownership | Quick | Repeated entity/component checkout, removal, identity and capacity checks; count and ns/op. |
| Physics | Quick | Spatial partition with moving entities and neighborhood queries; correctness and ns/op. |
| Scheduler | Quick | Fixed-step zone admission, execution and bounded rejection; count and ns/op. |
| Area of interest | Extended | Seeded spatial queries against brute force; hit count and median query time. |
| World replication | Extended | Distributed and clustered observer loads; tick p50/p95/p99/max, ticks over 50 ms, allocation, GC and visibility deltas. |

From the repository root:

```sh
bash benchmarks/run.sh --suite quick
bash benchmarks/run.sh --suite extended
```

Windows CMD:

```bat
benchmarks\run.cmd --suite quick
benchmarks\run.cmd --suite extended
```

Both runners accept `--repo PATH` (alias `--repository PATH`), `--offline`, `--maven PATH` and `--json-only`.
Every invocation uses a fresh Maven build directory under `benchmarks/target/run-*/`; the
receipt records tests, operations and measured time, and the Maven log provides raw evidence.
A missing test, failed assertion, skipped workload or missing measurement fails the runner.

Normal Maven tests exclude these pressure cases. The opt-in `benchmarks` profile adds
benchmark sources for direct profiling. CI runs quick checks for pull requests and
extended checks on develop/master pushes.

Results depend on JDK, GC, machine, population distribution, and workload. The 50 ms
reference corresponds to 20 Hz simulation; exceeding it is reported. These local
measurements do not prove network, gameplay, production-user or cross-host capacity.

> Happy Coding
