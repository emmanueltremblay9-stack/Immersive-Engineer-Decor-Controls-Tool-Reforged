#!/usr/bin/env python3
"""Record the ordinary artifact from a clean exact source before a native run."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
from zipfile import ZipFile


def record(root, expected_source):
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=root, text=True).strip()

    source = git("rev-parse", "HEAD")
    if not re.fullmatch(r"[a-f0-9]{40}", expected_source) or source != expected_source:
        raise ValueError("Ordinary build source differs from the requested head")
    if git("status", "--porcelain", "--untracked-files=all"):
        raise ValueError("Ordinary build checkout is dirty")
    properties = dict(line.split("=", 1) for line in (root / "gradle.properties").read_text().splitlines()
                      if "=" in line and not line.lstrip().startswith("#"))
    jar = root / "build" / "libs" / (properties["mod_id"].strip() + "-" + properties["mod_version"].strip() + ".jar")
    with ZipFile(jar) as archive:
        names = archive.namelist()
        if (len(names) != len(set(names)) or "META-INF/neoforge.mods.toml" not in names
                or any(name.startswith("com/oblixorprime/iedctrtest/") for name in names)):
            raise ValueError("Expected an ordinary mod JAR without the separate native harness")
    with jar.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    return {"source_sha": source, "jar_sha256": digest, "jar_bytes": jar.stat().st_size,
            "jar_path": jar.relative_to(root).as_posix()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--expected-source", required=True)
    parser.add_argument("--receipt", type=Path, required=True)
    args = parser.parse_args()
    result = record(Path.cwd(), args.expected_source)
    args.receipt.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    if output := os.environ.get("GITHUB_OUTPUT"):
        with open(output, "a", encoding="utf-8") as stream:
            stream.write(f"sha256={result['jar_sha256']}\n")
    print(json.dumps(result, indent=2))


if __name__ == "__main__":
    main()
