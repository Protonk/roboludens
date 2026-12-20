from collections import Counter
from copy import deepcopy
import json
import unittest

from experiments.ring.stages import Stages
from experiments.ring.triangle import tables
from instruments.stages import alternate, play, replay, working
from instruments.triangle import compare, three, visit


FRENCH = "La vertu du catch, c'est d'être un spectacle excessif."
SAME = ["Catch today is a thing for me."]*3


def setup(books=SAME, *, live=0):
    game = Stages(FRENCH, books)
    initial, before, after = list(replay(play(game.record(), alternate(2))))
    layouts = tables(before, after, "Le monde est un spectacle.", initial, before, book=live)
    return after, layouts


def witness(record):
    return record["log"][0]["events"][0]["witness"]


class Triangle(unittest.TestCase):
    def test_the_same_type_has_two_histories(self):
        start, layouts = setup()
        lent = visit(start, layouts["return"], "lend", 1)
        w = witness(lent)
        self.assertEqual(w["steps"], [
            ["catch", "est", "Catch"], ["cat", "estch", "Catch"],
            ["catch", "estch", "Cat"], ["catch", "est", "Catch"]])
        self.assertEqual((w["offer"], w["answer"]), ("est", "Cat"))
        self.assertEqual(w["closed"], w["opened"]+1)
        self.assertEqual(w["first"]["number"], w["repaid"]["number"])
        self.assertNotEqual(w["first"]["number"], w["borrowed"]["number"])
        self.assertEqual([w[k]["deliveries"] for k in ("first", "borrowed", "repaid")], [1, 1, 2])
        self.assertEqual(start["books"], lent["end"]["books"])
        self.assertEqual(start["clock"]["issued"]+3, lent["end"]["clock"]["issued"])

    def test_the_address_can_receive_a_different_word(self):
        start, layouts = setup(["Bread", "Catch", "Other"])
        lent = visit(start, layouts["return"], "lend", 1)
        w = witness(lent)
        self.assertEqual(w["destination"], [2, 0])
        self.assertEqual(w["at_return"], "Other")
        self.assertEqual(lent["end"]["books"], [["Otherch"], ["Bread"], ["Cat"]])
        self.assertEqual(w["steps"][-1], ["catch", "est", "Otherch"])

    def test_same_copies_can_separate_and_the_exchange_preserves_every_letter(self):
        text = "The cat goes to a Catch today."
        start, layouts = setup([text]*3)
        ordinary = play(start, alternate(6))
        spoken = visit(start, layouts["return"], "speak", 6)
        lent = visit(start, layouts["return"], "lend", 6)
        self.assertEqual(spoken["end"]["books"], start["books"])
        self.assertNotEqual(lent["end"]["books"], start["books"])
        self.assertEqual(compare(ordinary, lent)["moved"], [0])
        for position in replay(lent):
            self.assertEqual(Counter("".join(b[0] for b in position["books"])), Counter(text*3))
        self.assertEqual(sum(v > 0 for v in three(ordinary, spoken, lent, width=1)), 2)
        self.assertEqual(three(ordinary, spoken, lent), [None]*3)

    def test_speaking_uses_the_next_word_once_and_never_reopens_the_old_fit(self):
        start, layouts = setup()
        spoken = visit(start, layouts["return"], "speak", 8)
        w = witness(spoken)
        self.assertEqual((w["word"], w["following"], w["answer"]), ("Catch", "today", "tod"))
        self.assertNotIn("steps", w)
        history = list(replay(spoken))
        self.assertNotIn("table", history[1])
        self.assertEqual(history[1]["clock"]["issued"], start["clock"]["issued"]+1)
        self.assertEqual(play(history[1], alternate(8)[1:])["end"], spoken["end"])
        self.assertTrue(all("witness" not in s["events"][0] for s in spoken["log"][1:]))
        self.assertEqual(history[1]["clock"]["beat"], start["clock"]["beat"]+2)

    def test_missing_witness_or_withheld_paragraph_runs_an_ordinary_turn(self):
        start, layouts = setup(["Bread", "ch.", "Catch"])
        control = play(start, alternate(3))
        for mode in ("speak", "lend"):
            absent = visit(start, layouts["return"], mode, 3)
            self.assertIsNone(witness(absent)["place"])
            self.assertEqual(control["end"], absent["end"])
            self.assertEqual(compare(control, absent)["missed"], [0])
        start, layouts = setup()
        empty = visit(start, layouts["return"], "lend", 3, only=[])
        self.assertEqual(empty["end"], play(start, alternate(3))["end"])

    def test_all_five_tables_replay_unchanged_from_json(self):
        start, layouts = setup(["Match alone", "Catch again", "Watch together"], live=1)
        original = deepcopy(start)
        self.assertEqual(set(layouts), {"journey", "return", "books", "dates", "copies"})
        self.assertEqual(layouts["dates"]["dates"], [0, 1, 2])
        row = layouts["copies"]["rows"][0]
        self.assertNotEqual(row["donor"][0], row["holder"][0])
        for table in layouts.values():
            for mode in ("speak", "lend"):
                result = visit(start, table, mode, 4)
                positions = list(replay(json.loads(json.dumps(result))))
                self.assertEqual(positions[4], result["end"])
                self.assertEqual(Stages.resume(positions[1]).record(), positions[1])
                self.assertEqual(working(positions[0]), working(original))
        self.assertEqual(start, original)

    def test_tampering_and_stale_supplies(self):
        start, layouts = setup()
        control = play(start, alternate(1))
        trial = visit(start, layouts["return"], "speak", 1)
        bad = deepcopy(trial)
        witness(bad)["answer"] = "bad"
        with self.assertRaises(ValueError):
            list(replay(bad))
        trial["end"]["books"][0][0] = "Changed."
        with self.assertRaises(ValueError):
            compare(control, trial)
        with self.assertRaises(ValueError):
            visit(control["end"], layouts["return"], "lend", 1)
        with self.assertRaises(ValueError):
            visit(start, layouts["return"], "lend", 1, only=[-1])
