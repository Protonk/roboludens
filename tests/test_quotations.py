from contextlib import redirect_stdout
from io import StringIO
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import Mock, patch

from experiments.press.__main__ import main
from experiments.press.anneal import Page
from experiments.press.examine import pieces
from experiments.press.joins import inventory
from experiments.press.quotations import current, hear, offers, quote


FIRST, LAST = "The bell rang.", "What remains."


def sample():
    text = FIRST + " " + "".join(f"What {i} now. " for i in range(9)) + LAST
    return Page([list(pieces(text))], {}, [-1, -1])


class Quotations(unittest.TestCase):
    def test_edges_are_found_without_the_reader_naming_the_cut(self):
        line = sample().lines[0]
        expected = [(3, i, 30) for i in range(6, 30, 3)]
        self.assertEqual(offers(line, FIRST, LAST), expected)
        self.assertEqual(offers(line, LAST, "rang."), expected)
        self.assertEqual(offers(line, "The bell rang.", "What 0 now."), [])
        self.assertEqual(offers(pieces("Start now. Take it now. Say it now. Leave."),
                                "Start now.", "Leave."), [(2, 5, 8)])
        for invalid in ("rang", "ng.", "later", ".", "WHAT"):
            with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                offers(line, FIRST, invalid)

    def test_every_possible_nomination(self):
        for rank in range(8):
            p = sample()
            old = inventory(p.lines)
            faces = f"{rank:03b}".translate(str.maketrans("01", "TH"))
            with patch("experiments.press.anneal.strip", return_value=faces):
                receipt = hear(p, FIRST, LAST)
            self.assertEqual(receipt["rank"], rank+1)
            self.assertEqual(receipt["result"], "exchange")
            self.assertEqual((p.beat, p.cursor), (3, 3+faces.count("T")))
            self.assertTrue(p.paper()[0].startswith(f"{FIRST} What {rank+1} now."))
            self.assertTrue(p.paper()[0].endswith(LAST))
            self.assertEqual(inventory(p.lines), old)

    def test_stand_keeps_the_paper_and_changes_the_position(self):
        p = sample()
        p.marks[0, 4] = 1
        before = p.paper()
        with patch("experiments.press.anneal.strip", return_value="HHH"):
            result = hear(p, FIRST, LAST)
        self.assertEqual(result["rank"], 8)
        self.assertEqual(result["result"], "stand")
        self.assertEqual(p.paper(), before)
        self.assertEqual(p.bits, [-1, 1])
        self.assertEqual(p.marks, {(0, 4): 1, (0, 27): 0, (0, 30): 1})

    def test_a_refusal_can_be_covered(self):
        p = sample()
        p.marks = {(0, 4): 0, (0, 29): 1}
        p.bits = [-1, 1]
        with patch("experiments.press.anneal.strip", return_value="HHH"):
            result = hear(p, FIRST, LAST)
        self.assertEqual(result["result"], "cover exchange")
        self.assertTrue(p.paper()[0].startswith(f"{FIRST} What 8 now."))

    def test_repeated_quotation_and_two_sides_of_a_join_count_once(self):
        line = pieces("Now. I stop. I stop. I stop. I stop. I leave.")
        moves = offers(line, "I stop.", "I leave.")
        self.assertTrue(moves)
        self.assertEqual(moves, sorted(set(moves)))
        self.assertEqual(moves, offers(line, "I leave.", "I stop."))


class Credit(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.home = Path(temp.name)
        src = self.home / ".press" / "sets" / "First"
        src.mkdir(parents=True)
        p = sample()
        p.marks[0, 4] = 1
        (src / "deal.json").write_text(json.dumps(dict(covers={"II": "maker"}, anneal={"stop": 0})))
        (src / "maker.json").write_text(json.dumps(p.record()))
        (src / "maker.txt").write_text(p.paper()[0])
        self.args = (self.home, "First", "II")

    def test_one_paid_call_even_when_the_paper_stands(self):
        before, balance = current(*self.args)
        self.assertEqual(balance, 100)
        with patch("experiments.press.anneal.strip", return_value="HHH"), redirect_stdout(StringIO()) as output:
            main(["quote", "First", "II", FIRST, LAST], home=self.home, compositor=str.encode)
        printed = Path(output.getvalue().strip())
        heard, balance = current(*self.args)
        self.assertEqual(printed.read_text(), before.paper()[0])
        self.assertEqual(balance, 99)
        self.assertEqual(heard.beat, 3)
        self.assertNotEqual(before.bits, heard.bits)
        # A valid pair with no intervening cut still takes a turn.
        second = quote(*self.args, FIRST, "What 0 now.", str.encode)
        self.assertNotEqual(second, printed)
        self.assertEqual(second.read_bytes(), printed.read_bytes())
        after, balance = current(*self.args)
        self.assertEqual((after.beat, balance), (4, 98))
        self.assertEqual(after.marks, heard.marks)

    def test_bad_copy_and_failed_composition_spend_nothing(self):
        before = current(*self.args)
        with self.assertRaises(ValueError):
            quote(*self.args, FIRST, "Invented.", str.encode)
        with self.assertRaises(OSError):
            quote(*self.args, FIRST, LAST, Mock(side_effect=OSError))
        (self.home / "output").write_text("Blocking the shelf")
        with self.assertRaises(OSError):
            quote(*self.args, FIRST, LAST, str.encode)
        self.assertEqual(before, current(*self.args))

    def test_last_unit(self):
        with patch("experiments.press.quotations.CREDITS", 1):
            quote(*self.args, FIRST, LAST, str.encode)
            self.assertEqual(current(*self.args)[1], 0)
            with self.assertRaisesRegex(ValueError, "credit"):
                quote(*self.args, FIRST, LAST, str.encode)
