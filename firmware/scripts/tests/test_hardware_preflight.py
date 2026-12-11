import importlib.util
import pathlib
import unittest


ROOT = pathlib.Path(__file__).resolve().parents[3]
SCRIPT = ROOT / "firmware" / "hardware" / "check_hardware_preflight.py"


class HardwarePreflightTest(unittest.TestCase):
    def test_placeholder_template_passes_preflight(self):
        spec = importlib.util.spec_from_file_location("hardware_preflight", SCRIPT)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        self.assertEqual(module.main(), 0)


if __name__ == "__main__":
    unittest.main()
