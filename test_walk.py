from collections import Counter
from importlib.util import find_spec
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from match import Match
from press import INTERVAL, Press
from walk import Walk


def joins(tape):
    return Counter(zip([""]+tape.words, tape.gaps, tape.words+[""]))


def question():
    w = Walk.open("a red bird and a blue jay bird.")
    w.cues[1], w.cues[5] = "rouge", "noir"
    w.hold(0, [1, 2])
    w.at = [0, 5]
    w.turn = 3
    w.visit(1)
    return w


class Walking(unittest.TestCase):
    def test_no_lookahead_or_return_to_start(self):
        w = Walk.open("It is a house. It was a horse.")
        w.hold(0, (1, 2))
        before = w.text()
        w.visit(1)
        self.assertEqual(w.at, [0, 6])
        w.visit(0)
        w.visit(1)
        self.assertEqual(w.at, [1, 5])
        self.assertEqual(w.text(), before)
        w.visit(1)
        self.assertEqual(w.at, [1, 4])
        self.assertEqual(w.text(), "It was a house. It is a horse.")
        self.assertEqual(w.hands, [None, [1, 2]])

    def test_unanswered_offer_costs_a_leaf(self):
        w = Walk.open(" ".join("w"+str(i) for i in range(600)))
        for seat in [0, 1]*256:
            w.visit(seat)
        self.assertEqual(w.at, [256, 343])
        self.assertEqual(w.hands, [[0, 1], [599, 600]])
        w.visit(0)
        self.assertEqual(w.hands[0], [256, 257])

    def test_second_word_of_a_long_stride_gets_its_own_beat(self):
        w = Walk.open("one two three four five six seven eight")
        w.play(2)  # H then the first half of T
        self.assertEqual(w.at, [1, 6])
        self.assertTrue(w.midstride)
        w.play(1)
        self.assertFalse(w.midstride)
        self.assertEqual(w.at, [1, 5])

    def test_french_can_arrive_too_late(self):
        held = question()
        changed = question()
        self.assertEqual((held.asker, held.delay, held.machine), (1, 2, "B"))
        changed.left_to_walk[0] = 1
        for w in held, changed:
            w.visit(0)
            self.assertEqual(w.delay, 1)
            self.assertEqual(w.text(), "a red bird and a blue jay bird.")
            w.visit(1)
            self.assertIsNone(w.asker)
            self.assertEqual(w.at, [1, 3])
        self.assertEqual(held.text(), "a blue jay bird and a red bird.")
        self.assertEqual(changed.text(), "a red bird and a blue jay bird.")
        self.assertEqual(joins(held), joins(changed))

    def test_edit_during_a_trip(self):
        w = question()
        w.midstride = True
        self.assertEqual(w, w.revise(w.text()))
        cut = w.revise("a bird and a blue jay bird.")
        self.assertEqual(cut.hands, [None, [4, 6]])
        cut.visit(1)
        cut.visit(1)
        self.assertEqual(cut.delay, 0)
        self.assertEqual(cut.asker, 1)
        cut.visit(0)
        self.assertIsNone(cut.asker)

    def test_fork_keeps_original_and_all_joins(self):
        old = Match.open("a red bird and a blue jay bird. a grey bird and a long white bird.")
        old.play(1)
        original = old.text()
        w = Walk.from_match(old)
        self.assertEqual(w.hands, [old.offer, None])
        w.play(331)
        copy = w.revise(w.text())
        w.play(4096)
        copy.play(1000)
        copy.play(3096)
        self.assertEqual(w, copy)
        self.assertEqual(joins(w), joins(old))
        self.assertEqual(original, old.text())


@unittest.skipUnless(find_spec("reportlab"), "PDF tests need ReportLab")
class Branches(unittest.TestCase):
    def test_saved_positions_and_equal_beats(self):
        with TemporaryDirectory() as directory:
            p = Press(Path(directory))
            orig = p.start("main", "un deux trois", "a key to a door to a garden.", 0)
            old, _ = p.load(p.latest("main"))
            one = p.walk(orig, "one", 100, 200)
            two = p.walk(orig, "two", 700, 200, old.text())
            self.assertEqual(one.read_bytes(), two.read_bytes())
            self.assertEqual(old, p.load(p.latest("main"))[0])
            p.pull("one", 100+87*INTERVAL)
            after, _ = p.load(p.latest("one"))
            direct = Walk.from_match(old)
            direct.play(287)
            self.assertEqual(direct, after)
            with self.assertRaises(ValueError):
                p.walk(orig, "one", 0, 1)
            w = question()
            w.midstride = True
            v = p.print(w, "waiting", 0)
            p.resume(v, w.text(), "reply", 0)
            self.assertEqual(w, p.load(p.latest("reply"))[0])


if __name__ == "__main__":
    unittest.main()
