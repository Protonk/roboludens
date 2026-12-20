import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.edition import COVERS, READERS, deal, edition
from instruments import load
from tests.test_assault import PAGE, ACCOUNTS


class Edition(unittest.TestCase):
    def test_private_record_and_unchosen_coincidences(self):
        with TemporaryDirectory() as folder:
            home = Path(folder)
            source = home/".press"
            source.mkdir()
            (source/"en.txt").write_text(PAGE)
            (source/"fr.txt").write_text(ACCOUNTS[0])
            # A text-only compositor makes the contents easy to check.
            shelf = edition(home, "Three", str.encode)
            vault = source/"sets"/"Three"
            record = json.loads((vault/"deal.json").read_text())
            self.assertNotIn("visitor", record)
            self.assertEqual(record["covers"], deal(PAGE, ACCOUNTS[0]))
            self.assertCountEqual(record["covers"].values(), READERS)
            self.assertCountEqual([p.name for p in shelf.iterdir()], [c+".pdf" for c in COVERS])
            for cover, role in record["covers"].items():
                self.assertEqual((shelf/(cover+".pdf")).read_text(), PAGE)
                self.assertEqual((vault/(role+".txt")).read_text(), PAGE)
            self.assertEqual(load(vault/"luna.json").text(), PAGE)
            self.assertTrue((vault/"wrestler.json").exists())
            self.assertIn("vetoes", record["events"]["mechanical"])
            with self.assertRaises(FileExistsError):
                edition(home, "Three", str.encode)
            with self.assertRaises(ValueError):
                edition(home, "../Three", str.encode)
