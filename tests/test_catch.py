import json
from pathlib import Path
import shutil
import subprocess
import unittest

import catch
from table import opening


class ReadingTable(unittest.TestCase):
    def test_dealer(self):
        data = catch.deal()
        self.assertEqual(len(data["net"]), 16)
        self.assertTrue(data["coin"].startswith(
            "".join("H" if d.machine == "B" else "T" for d in opening())))
        self.assertIn(catch.load("play.js"), catch.build())

    def test_play(self):
        # Exercise the same script that runs in the browser.
        jsc = "/System/Library/Frameworks/JavaScriptCore.framework/Versions/A/Helpers/jsc"
        engine = shutil.which("node") or shutil.which("jsc")
        if not engine and not Path(jsc).exists():
            self.skipTest("JavaScriptCore or Node required for the browser rules")
        script = ("const deal=" + json.dumps(catch.deal()) + ";\n" +
                  catch.load("play.js") + "\n" + catch.load("test.js"))
        run = subprocess.run([engine or jsc, "-e", script], capture_output=True, text=True)
        self.assertEqual(run.returncode, 0, run.stdout + run.stderr)
