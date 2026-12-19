import unittest
from collections import Counter
from itertools import product

from coin import LENGTH, START, call, play, sight
from receipt import candidates, ceiling, tosses, windows
from table import HIGH, opening


class FifthFace(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tape = "".join(tosses())
        cls.deals = windows(cls.tape[START-1:START-1+LENGTH])

    def test_borrowed_coin(self):
        prefix = "".join("H" if d.machine == "B" else "T" for d in opening())
        self.assertTrue(self.tape.startswith(prefix))
        with self.assertRaises(ArithmeticError):
            list(tosses(100, bits=16))

    def test_selection(self):
        starts = list(candidates(self.tape))
        self.assertEqual(starts, [(23273, 10), (46973, 14), (46974, 14), (46975, 14)])
        self.assertEqual(max(starts, key=lambda pair: pair[1]), (START, 14))

    def test_balance_through_four(self):
        self.assertEqual(set(dict(self.deals)), set(map("".join, product("HT", repeat=4))))
        for width in range(1, 5):
            counts = Counter((four + fifth)[-width:] for four, fifth in self.deals)
            self.assertEqual(len(counts), 2**width)
            self.assertEqual(set(counts.values()), {16 // 2**width})
        self.assertEqual([four for four, fifth in self.deals if four[0] == fifth],
                         ["HHHT", "THHT"])

    def test_one_bit_and_one_line(self):
        same, opposite = [], []
        for four, fifth in self.deals:
            a, b = play(four, False), play(four, True)
            self.assertEqual([r.reading for r in a.tape], [r.reading for r in b.tape])
            self.assertEqual([r.net for _, r in a.events], [r.net for _, r in b.events])
            same.append((sight(a), fifth))
            opposite.append((sight(b), fifth))
            # The loss bit on hand three and the left knob on four recover the first face.
            self.assertEqual(sight(b).lost ^ (sight(b).reply.knobs[0] == "-"), four[0] == "H")
        self.assertEqual(len(set(s for s, _ in opposite)), 16)
        self.assertEqual(ceiling(same), 8)
        self.assertEqual(ceiling((s.reply, f) for s, f in opposite), 10)
        self.assertEqual(sum(call(s) == f for s, f in same), 8)
        self.assertEqual(sum(call(s) == f for s, f in opposite), 16)

    def test_two_exceptions(self):
        a, b = (sight(play(four)) for four in ("HHHT", "THHT"))
        self.assertEqual(a.lost, b.lost)
        self.assertEqual(a.reply, ("Gambler", "-+", HIGH))
        self.assertEqual(b.reply, ("Gambler", "+-", HIGH))
        self.assertEqual((call(a), call(b)), ("H", "T"))
