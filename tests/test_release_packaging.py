"""Run after :fabric:shadowJar :neoforge:shadowJar; baseline under build/packaging-baseline."""
import pathlib
import re
import unittest
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
VERSION = re.search(r"(?m)^mod_version\s*=\s*(\S+)", (ROOT / "gradle.properties").read_text()).group(1)

class ReleasePackagingTest(unittest.TestCase):
    def test_release_contents_and_size(self):
        for loader in ("fabric", "neoforge"):
            with self.subTest(loader=loader):
                name = f"overlayer-{loader}-{VERSION}.jar"
                baseline = ROOT / "build/packaging-baseline" / name
                release = ROOT / loader / "build/libs" / name
                self.assertTrue(baseline.exists(), "Capture the unmodified shadowJar baseline first; see tests/README.md")
                with zipfile.ZipFile(baseline) as old, zipfile.ZipFile(release) as new:
                    old_names, new_names = set(old.namelist()), set(new.namelist())
                    # All public mod code, image decoders and runtime resources stay intact.
                    protected = {n for n in old_names if not n.endswith("/")}
                    self.assertEqual(old_names, new_names)
                    self.assertEqual(old.namelist(), new.namelist())
                    self.assertEqual(len(new.namelist()), len(new_names), "duplicate ZIP entries")
                    self.assertIsNone(new.testzip())
                    for n in protected:
                        self.assertEqual(old.read(n), new.read(n), n)
                    self.assertFalse(any(n.endswith(".jar") for n in new_names), "unexpected nested dependencies")
                self.assertLess(release.stat().st_size, baseline.stat().st_size, "release did not shrink")

if __name__ == "__main__":
    unittest.main()