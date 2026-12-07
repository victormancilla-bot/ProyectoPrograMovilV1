"""Resume los resultados JUnit de Gradle y Android sin dependencias externas."""
import argparse
from dataclasses import dataclass, field
from pathlib import Path
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
UNIT_DIR = Path("shared/build/test-results/testAndroidHostTest")
DEVICE_DIR = Path("shared/build/outputs/androidTest-results/connected")
OUTPUT = Path("shared/build/reports/test-evidence/summary.md")


@dataclass
class Results:
    files: int = 0
    passed: int = 0
    failures: int = 0
    errors: int = 0
    skipped: int = 0
    problems: list[str] = field(default_factory=list)

    @property
    def total(self):
        return self.passed + self.failures + self.errors + self.skipped

    @property
    def ok(self):
        return not self.problems and self.passed > 0 and not (self.failures or self.errors)


def case_status(case):
    if case.find("error") is not None:
        return "errors"
    if case.find("failure") is not None:
        return "failures"
    if case.find("skipped") is not None:
        return "skipped"
    return "passed"


def collect(directory):
    result = Results()
    paths = sorted(directory.rglob("TEST-*.xml"))
    if not paths:
        result.problems.append("No se encontraron resultados JUnit XML.")
    for path in paths:
        result.files += 1
        try:
            root = ET.parse(path).getroot()
            if root.tag not in ("testsuite", "testsuites"):
                raise ValueError("raiz XML no reconocida")
            # Verifica los contadores declarados: un error de suite no debe
            # quedar oculto si no aparece como un testcase individual.
            for suite in root.iter():
                if suite.tag not in ("testsuite", "testsuites"):
                    continue
                cases = list(suite.iter("testcase"))
                expected = {"tests": len(cases)}
                for status in ("failures", "errors", "skipped"):
                    expected[status] = sum(case_status(c) == status for c in cases)
                for name, count in expected.items():
                    if name in suite.attrib and int(suite.attrib[name]) != count:
                        raise ValueError(f"contador {name} inconsistente")
            # Cuenta cada testcase una sola vez, incluso con suites anidadas.
            for case in root.iter("testcase"):
                status = case_status(case)
                setattr(result, status, getattr(result, status) + 1)
        except (ET.ParseError, OSError, ValueError) as error:
            result.problems.append(f"{path.relative_to(directory)}: {error}")
    if result.files and result.total == 0:
        result.problems.append("No se encontraron casos de prueba en los XML validos.")
    elif result.total and result.skipped == result.total:
        result.problems.append("Todas las pruebas fueron omitidas.")
    return result


def render(suites):
    lines = [
        "# Resultados de pruebas - UCB Encuentra", "",
        "| Ejecucion | XML | Total | Aprobadas | Fallos | Errores | Omitidas | Estado |",
        "|---|---:|---:|---:|---:|---:|---:|---|",
    ]
    for name, r in suites:
        status = "INCOMPLETO" if r.problems else ("OK" if r.ok else "FALLO")
        lines.append(f"| {name} | {r.files} | {r.total} | {r.passed} | "
                     f"{r.failures} | {r.errors} | {r.skipped} | {status} |")
    for name, r in suites:
        for problem in r.problems:
            lines.append(f"\n- {name}: {problem}")
    lines.extend([
        "", "Los resultados son ejecuciones, no cobertura de lineas o ramas.",
        "Android Device puede repetir commonTest y ejecutar en varios dispositivos; "
        "no se suman los totales entre suites.",
        "El estado OK permite omisiones parciales, que deben revisarse.", "",
    ])
    return "\n".join(lines)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--suite", choices=("unit", "device", "all"), required=True)
    parser.add_argument("--unit-dir", type=Path, default=ROOT / UNIT_DIR)
    parser.add_argument("--device-dir", type=Path, default=ROOT / DEVICE_DIR)
    parser.add_argument("--output", type=Path, default=ROOT / OUTPUT)
    args = parser.parse_args(argv)
    suites = []
    if args.suite in ("unit", "all"):
        suites.append(("Android Host (JVM)", collect(args.unit_dir)))
    if args.suite in ("device", "all"):
        suites.append(("Android Device (instrumentadas)", collect(args.device_dir)))
    report = render(suites)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(report, encoding="utf-8")
    print(report)
    return 0 if all(result.ok for _, result in suites) else 1


if __name__ == "__main__":
    raise SystemExit(main())
