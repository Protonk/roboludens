from contextlib import redirect_stdout
from io import StringIO
from importlib.util import find_spec
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.__main__ import load_game, main, play, returned
from experiments.press.edition import examination, table
from experiments.press.strips import inventory
from tests.test_assault import ACCOUNTS, PAGE, OTHER


class Sitting(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.home = Path(folder.name)
        self.source = self.home/".press"
        self.source.mkdir()
        (self.source/"en.txt").write_text(PAGE)
        (self.source/"fr.txt").write_text(ACCOUNTS[1])

    def run_press(self, *args):
        with redirect_stdout(StringIO()) as output:
            main(args, home=self.home, compositor=str.encode)
        return output.getvalue().strip()

    def test_sit_to_return_with_an_interruption(self):
        shelf = Path(self.run_press("sit", "Act"))
        self.assertTrue((table(self.home, "Act")/"cut.json").is_file())
        paths = self.run_press("read", "Act").splitlines()
        self.assertEqual(len(paths), 3)
        copies = [Path(p).read_text() for p in paths]
        self.assertCountEqual(copies, [PAGE, OTHER, OTHER])
        self.assertIn("Common strips   4", self.run_press("examine", "Act"))
        self.assertIn("playing", self.run_press("deal", "Act", "--beats", "2"))
        with self.assertRaises(ValueError):
            returned(self.home, "Act")
        _, half, _, _ = load_game(self.home, "Act")
        self.assertTrue(half.midstride)
        self.assertIn("complete", self.run_press("deal", "Act"))
        cut, whole, _, count = load_game(self.home, "Act")
        self.assertEqual(count, 2)
        self.assertEqual(half.play().record(), whole.record())
        self.assertIn("repeat", self.run_press("deal", "Act"))
        self.assertEqual(load_game(self.home, "Act")[3], count)
        fourth = Path(self.run_press("read", "Act", "--fourth"))
        self.assertEqual(fourth.read_text(), "".join(cut["strips"][i] for i in whole.order()))
        self.assertEqual(len(list(shelf.glob("*.pdf"))), 3)

        # A return uses the stored French even when the desk has changed.
        (self.source/"fr.txt").write_text("Something else.")
        score = self.home/"guest"
        score.write_text("introduce\nplay 2\npull\n")
        self.run_press("return", "Act", "Again", "--score", str(score),
                       "--seats", "visitor", "original", "wrestler")
        second = self.source/"sets"/"Again"
        record = json.loads((second/"deal.json").read_text())
        self.assertEqual(record["parent"], "Act")
        self.assertCountEqual(record["covers"].values(), ["visitor", "original", "wrestler"])
        self.assertEqual(record["visitor"], score.read_text())
        self.assertEqual((second/"fr.txt").read_text(), ACCOUNTS[1])
        self.assertEqual((second/"copyist.txt").read_text(), fourth.read_text())
        self.assertEqual([Path(p).read_text() for p in paths], copies)

    def test_an_archived_sitting_keeps_its_files(self):
        vault = self.source/"sets"/"Old"
        vault.mkdir(parents=True)
        files = {"deal.json": json.dumps({"covers": dict(I="x", II="y", III="z")}),
                 "x.txt": PAGE, "y.txt": OTHER, "z.txt": PAGE}
        for name, data in files.items():
            (vault/name).write_text(data)
        self.assertEqual(examination(self.home, "Old")["lower"], 4)
        self.assertEqual({p.name: p.read_text() for p in vault.iterdir()}, files)
        (vault/"x.txt").write_text(OTHER)
        with self.assertRaises(ValueError):
            play(self.home, "Old")
        with self.assertRaises(ValueError):
            table(self.home, "../Old")

    @unittest.skipUnless(find_spec("reportlab") and find_spec("pypdf"), "Needs PDF tools")
    def test_unfinished_proof_cannot_be_returned(self):
        from pypdf import PdfReader
        vault = self.source/"sets"/"Loose"
        vault.mkdir(parents=True)
        strips = ["Start ", "b ", "b ", "a ", "a ", "a ", "end."]
        orders = [list(range(len(strips)))]*3
        cut = dict(strips=strips, orders=orders, joins=inventory(strips, orders),
                   lower=1, median=7, bits32=None)
        folder = table(self.home, "Loose")
        folder.mkdir(parents=True)
        (folder/"cut.json").write_text(json.dumps(cut))
        for role in "xyz":
            (vault/(role+".txt")).write_text("".join(strips))
        (vault/"deal.json").write_text(json.dumps({"covers": dict(I="x", II="y", III="z")}))
        self.assertIn("stuck", self.run_press("deal", "Loose"))
        self.assertIn("First impossible remainder", self.run_press("examine", "Loose"))
        with self.assertRaises(ValueError):
            returned(self.home, "Loose")
        path = self.run_press("read", "Loose", "--proof")
        pages = PdfReader(path).pages
        self.assertEqual(len(pages), 3)
        self.assertEqual(pages[1].extract_text().split(), ["a", "b", "2"])
