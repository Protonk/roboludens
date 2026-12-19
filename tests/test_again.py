import unittest
from itertools import product

from again import answer, run
from table import LOW, Line, dial


class Continuation(unittest.TestCase):
    def test_every_input(self):
        for bit, a, b, machine in product((-1, 1), "+-", "+-", "AB"):
            line = Line("other", a + b, dial(machine, a + b))
            after, bet = answer(bit, line)
            self.assertIn(after, (-1, 1))
            self.assertEqual(answer(bit, line, hold=True)[0], bit)
            if bet is not None:
                self.assertEqual(bet.expected, LOW)
                self.assertEqual(dial(machine, bet.knobs), LOW)

    def test_two_histories_one_public_difference(self):
        a, b = run(), run(flip=(2,))
        self.assertEqual(len(a), len(b))
        self.assertEqual(len(a), 12)
        self.assertEqual(a[1].proposed, b[1].proposed)
        self.assertEqual([i for i, (x, y) in enumerate(zip(a, b), 1)
                          if (x.played, x.reading) != (y.played, y.reading)], [2])
        self.assertEqual([i for i, (x, y) in enumerate(zip(a, b), 1)
                          if x.after != y.after], [3, 5, 7])
        self.assertNotEqual(a[8].before, b[8].before)
        self.assertEqual(a[8].after, b[8].after)
        self.assertEqual(a[9:], b[9:])

    def test_same_score_different_reply(self):
        for earlier in ((), (2,)):
            normal, changed = run(flip=earlier), run(flip=earlier + (8,))
            self.assertEqual(normal[:7], changed[:7])
            self.assertEqual(normal[7].reading, changed[7].reading)
            self.assertEqual(normal[7].reading, LOW)
            self.assertEqual(normal[7].played.knobs, "++")
            self.assertEqual(changed[7].played.knobs, "--")
            self.assertEqual(normal[8].played.knobs, "++")
            if earlier:
                self.assertEqual(changed[8].played, normal[8].played)
            else:
                self.assertEqual(len(changed), 9)
                self.assertIsNone(changed[8].played)
                self.assertIsNone(changed[8].reading)

    def test_hold_the_bit_for_one_update(self):
        a, held = run(), run(hold=(9,))
        self.assertEqual(a[:8], held[:8])
        self.assertEqual(a[8].seen, held[8].seen)
        self.assertEqual(held[-1].player, "Double")
        self.assertIsNone(held[8].proposed)
        self.assertEqual(run(flip=(2,)), run(flip=(2,), hold=(9,)))
