"""The circuits from the first Sol visits, including the inert one."""
from collections import Counter
from dataclasses import asdict
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from match import Match
from press import Press
from walk import Walk

PAGE = "He put the key in his pocket. She put the house in his name."
FRENCH = "Il a mis la clef dans sa poche. Elle a mis la maison à son nom."


class Clocks(unittest.TestCase):
    def test_same_journey_different_pickups(self):
        circuit = Walk.open(PAGE, FRENCH, clock="circuit")
        walk = Walk.open(PAGE, FRENCH)
        for w in (walk, circuit):
            w.play_beats(64)
            self.assertEqual(w.text(), PAGE)
            w.play_beats(1)
        self.assertNotEqual(walk.text(), PAGE)
        self.assertEqual(circuit.text(), PAGE)
        self.assertEqual(circuit.visits, walk.visits)
        self.assertEqual(sum(walk.visits), 65)
        self.assertEqual((circuit.turn, circuit.midstride), (walk.turn, walk.midstride))
        self.assertEqual(Counter(walk.words), Counter(circuit.words))
        circuit.play_beats(1000)
        self.assertEqual([p[0] for p in circuit.hands], [0, 13])

    def test_empty_beat_only_at_the_same_pickup(self):
        w = Walk.open("one two three")
        for _ in range(3):
            w.visit(0)
        self.assertEqual(w.left_to_walk[0], 1)
        w.visit(0)
        self.assertEqual(w.hands, [None, None])
        self.assertEqual(w.visits, [4, 0])
        w.visit(0)
        self.assertEqual(w.hands[0], [1, 2])

    def test_unavailable_exchange_stays_unavailable(self):
        page = "She left the door open. He kept the window shut."
        w = Walk.open(page)
        w.play_beats(4096)
        self.assertEqual(w.text(), page)
        self.assertEqual(w.bits, [-1, -1])

    def test_legacy_book_restores_clock_and_word_counts(self):
        with TemporaryDirectory() as d:
            press = Press(Path(d))
            original = Match.open(PAGE, FRENCH)
            original.play_turns(5)
            w = Walk.from_match(original, clock="circuit")
            w.play_beats(19)
            for i, game in enumerate((original, w), 1):
                folder = press.vault / str(i)
                folder.mkdir(parents=True)
                data = asdict(game)
                data.pop("visits", None)
                data.pop("clock", None)
                state = dict(instant=i, match=data, rules="original" if i == 1 else "walk",
                             parent=None if i == 1 else "1")
                (folder / "state.json").write_text(json.dumps(state))
            saved, _ = press.load(folder)
            self.assertEqual(saved, w)
            self.assertEqual(saved, saved.revise(saved.text()))
            self.assertEqual(sum(saved.visits), 19)
            with self.assertRaises(ValueError):
                saved.set_clock("unknown")
