"""Pruebas del generador de evidencias con XML sinteticos, sin Android."""
from contextlib import redirect_stdout
import io
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from test_report import collect, main, render


class TestReportTest(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.unit = self.root / "unit"
        self.device = self.root / "device"
        self.unit.mkdir()
        self.device.mkdir()
        self.output = self.root / "report.md"

    def write(self, xml, directory=None, name="TEST-example.xml"):
        (directory or self.unit).joinpath(name).write_text(xml, encoding="utf-8")

    def run_report(self, suite):
        with redirect_stdout(io.StringIO()):
            return main(["--suite", suite, "--unit-dir", str(self.unit),
                         "--device-dir", str(self.device), "--output", str(self.output)])

    def test_success_and_partial_skip(self):
        self.write('<testsuite tests="2" skipped="1"><testcase name="a"/>'
                   '<testcase name="b"><skipped/></testcase></testsuite>')
        result = collect(self.unit)
        self.assertEqual((2, 1, 1), (result.total, result.passed, result.skipped))
        self.assertTrue(result.ok)
        self.assertEqual(0, self.run_report("unit"))

    def test_failures_and_errors(self):
        self.write('<testsuite tests="3" failures="1" errors="1"><testcase/>'
                   '<testcase><failure/></testcase><testcase><error/></testcase></testsuite>')
        result = collect(self.unit)
        self.assertEqual((1, 1, 1), (result.passed, result.failures, result.errors))
        self.assertFalse(result.ok)
        self.assertEqual(1, self.run_report("unit"))

    def test_missing_and_empty_results(self):
        self.assertEqual(1, self.run_report("unit"))
        self.assertIn("INCOMPLETO", self.output.read_text(encoding="utf-8"))
        self.write('<testsuite tests="0"/>')
        self.assertFalse(collect(self.unit).ok)

    def test_all_skipped_is_not_success(self):
        self.write('<testsuite tests="1" skipped="1"><testcase><skipped/>'
                   '</testcase></testsuite>')
        self.assertEqual(1, self.run_report("unit"))

    def test_malformed_or_inconsistent_xml_is_not_success(self):
        self.write('<testsuite><testcase/></testsuite>')
        self.write('<testsuite', name="TEST-broken.xml")
        self.write('<testsuite tests="1" errors="1"><testcase/></testsuite>',
                   name="TEST-inconsistent.xml")
        result = collect(self.unit)
        self.assertEqual(1, result.passed)
        self.assertEqual(2, len(result.problems))
        self.assertFalse(result.ok)

    def test_nested_suites_and_device_runs_are_not_combined(self):
        xml = '<testsuites tests="1"><testsuite tests="1"><testcase/></testsuite></testsuites>'
        self.write(xml)
        self.assertEqual(1, collect(self.unit).total)
        self.assertEqual(1, self.run_report("all"))  # falta el dispositivo
        self.write(xml, self.device)
        self.assertEqual(0, self.run_report("all"))
        report = self.output.read_text(encoding="utf-8")
        self.assertIn("Android Host (JVM) | 1 | 1 | 1", report)
        self.assertIn("Android Device (instrumentadas) | 1 | 1 | 1", report)
        self.assertNotIn("| 2 |", report)
        self.assertIn("no se suman", render([]))


if __name__ == "__main__":
    unittest.main()
