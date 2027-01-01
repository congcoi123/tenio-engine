#!/usr/bin/env python3
"""Verify independently versioned Engine artifacts without publishing anything."""
import argparse
from pathlib import Path
import struct
import xml.etree.ElementTree as ET
import zipfile

root = Path(__file__).resolve().parent.parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--target", type=Path, default=root / "target")
args = parser.parse_args()
namespace = {"m": "http://maven.apache.org/POM/4.0.0"}
pom = ET.parse(root / "pom.xml")
version = pom.findtext("m:version", namespaces=namespace)
name = pom.findtext("m:artifactId", namespaces=namespace)
license_text = (root / "LICENSE").read_text(encoding="utf-8").strip()
base = args.target / f"{name}-{version}"
for suffix in ("", "-sources", "-javadoc"):
    path = Path(str(base) + suffix + ".jar")
    with zipfile.ZipFile(path) as archive:
        if not archive.namelist():
            raise SystemExit(f"Empty archive: {path}")
        if suffix == "":
            packaged = archive.read("META-INF/LICENSE").decode("utf-8").replace("\r\n", "\n").strip()
            if packaged != license_text:
                raise SystemExit(f"License mismatch: {path}")
            classes = [item for item in archive.namelist() if item.endswith(".class")]
            if not classes:
                raise SystemExit(f"No production classes: {path}")
            for item in classes:
                magic, _, major = struct.unpack(">IHH", archive.read(item)[:8])
                if magic != 0xCAFEBABE or major != 65:
                    raise SystemExit(f"Incorrect Java 21 class: {item}")
print(f"Verified {name} {version}: packaged MIT license, {len(classes)} Java 21 classes, source and JavaDoc jars")
