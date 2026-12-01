import hashlib
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import unittest
from zipfile import ZipFile

from ordinary_jar_receipt import record


class OrdinaryJarReceiptTests(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.git("init", "-q")
        (self.root / ".gitignore").write_text("/build/\n")
        (self.root / "gradle.properties").write_text("mod_id=fixture\nmod_version=1\n")
        self.git("add", ".gitignore", "gradle.properties")
        self.git("-c", "user.name=Fixture", "-c", "user.email=fixture@example.invalid",
                 "commit", "-qm", "Ordinary artifact source")
        self.source = self.git("rev-parse", "HEAD")
        self.jar = self.root / "build/libs/fixture-1.jar"
        self.jar.parent.mkdir(parents=True)

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.root, text=True).strip()

    def test_exact_source_and_ordinary_jar_receipt(self):
        with ZipFile(self.jar, "w") as jar:
            jar.writestr("META-INF/neoforge.mods.toml", "fixture")
        self.assertEqual(record(self.root, self.source),
                         dict(source_sha=self.source, jar_sha256=hashlib.sha256(self.jar.read_bytes()).hexdigest(),
                              jar_bytes=self.jar.stat().st_size, jar_path="build/libs/fixture-1.jar"))
        with self.assertRaisesRegex(ValueError, "requested head"):
            record(self.root, "0" * 40)
        (self.root / "untracked.txt").write_text("unverified source")
        with self.assertRaisesRegex(ValueError, "dirty"):
            record(self.root, self.source)

    def test_refuses_harness_class_in_ordinary_jar(self):
        with ZipFile(self.jar, "w") as jar:
            jar.writestr("META-INF/neoforge.mods.toml", "fixture")
            jar.writestr("com/oblixorprime/iedctrtest/Fake.class", "")
        with self.assertRaisesRegex(ValueError, "separate native harness"):
            record(self.root, self.source)
