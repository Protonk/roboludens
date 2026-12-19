from itertools import combinations, product
from pathlib import Path
import unittest

from first import openings
from instruments import dumps, load
from instruments.observer import observe, possible, reading
from instruments.table import reading as table_reading
from match import Match
from walk import Walk

SHELF = Path(__file__).resolve().parents[1] / "positions"


class Observer(unittest.TestCase):
    def test_table_counts_only_commitments_as_deals(self):
        for i, table in enumerate(openings()):
            text = table_reading(table)
            self.assertIn("commitments 1", text)
            self.assertIn("deals consumed 1", text)
            self.assertIn("beats 1" if i == 0 else "beats 2", text)

    def test_parcel_and_witness_agree(self):
        for game in [load(p) for p in SHELF.glob("*.json")] + [Match.open("a man of a kind of his own")]:
            before = dumps(game)
            lines = []
            result, counts = observe(game, 512, lines.append)
            self.assertEqual(before, dumps(game))
            game.play(512)
            self.assertEqual(game, result)
            self.assertEqual(dumps(game), dumps(result))
            self.assertEqual(sum(row.endswith("   exchange") for row in lines), counts["exchanges"])

    def test_outstanding_question(self):
        waiting = load(SHELF / "bell.json")
        self.assertIn("4 beats left", reading(waiting))
        lines = []
        settled, counts = observe(waiting, 4, lines.append)
        self.assertEqual(counts["returns"], 1)
        self.assertEqual(counts["questions"], 0)
        self.assertIsNone(settled.asker)
        self.assertIn("French", lines[0])

    def test_two_visits_one_complete_stride(self):
        game = Walk.open("A house and a door")
        game.play_beats(2)
        text = reading(game)
        self.assertIn("decisions used   2", text)
        self.assertIn("Completed strides        1", text)
        self.assertIn("Gambler   second beat", text)

    def test_read_a_hand(self):
        key = load(SHELF / "key.json")
        self.assertIn("hand “key”", reading(key))
        self.assertIn("next word 5", reading(key))
        self.assertEqual(possible(key), ((3, 4), (10, 11)))
        self.assertIsNone(possible(load(SHELF / "door.json")))
        game = Walk.open(key.text(), clock="circuit")
        _, counts = observe(game, 512)
        self.assertEqual(counts["decisions"], 0)
        game.set_clock("intercalary")
        _, counts = observe(game, 65)
        self.assertEqual(counts["exchanges"], 1)

    def test_structural_check_against_all_disjoint_spans(self):
        for words in product(("a", "b"), repeat=7):
            for gap in (" ", ", ", "\n\n"):
                game = Match.open(" ".join(words[:3])+gap+" ".join(words[3:]))
                legal = {((a, b), (c, d)) for a, b, c, d in combinations(range(8), 4)
                         if game.fits((a, b), (c, d))
                         and not any("\n" in g for g in game.gaps[a+1:b]+game.gaps[c+1:d])}
                found = possible(game)
                if legal:
                    self.assertIn(found, legal)
                else:
                    self.assertIsNone(found)
