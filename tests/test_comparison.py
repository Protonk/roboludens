import unittest

from experiments.press.comparison import ACTIVE, J, V, accusation, results
from experiments.press.walk import Walk
from instruments.observer import observe


class Comparison(unittest.TestCase):
    def test_only_credit_both_roles(self):
        self.assertEqual(accusation(J), "J")
        self.assertEqual(accusation(V), "J")
        self.assertEqual(accusation(J.replace("Louise", "Jeanne")), "?")

    def test_first_sitting_with_the_visitors_pages(self):
        rows = list(results())
        self.assertEqual([key for _, key, _ in rows], ["JL", "LJ", "JL", "JL"])
        for column, expected in (
            ("copyist", ["JJ", "LL", "LL", "JJ"]),
            ("original", ["LL", "JJ", "JJ", "LL"]),
            ("mechanical", ["JL", "JL", "LJ", "LL"]),
        ):
            self.assertEqual([r[column] for _, _, r in rows], expected)
        for _, _, r in rows:
            self.assertEqual(r["mechanical"], r["luna"])
            self.assertEqual(r["original"], r["wrestler"])
            self.assertEqual(r["original-luna"], r["wrestler-luna"])

    def test_one_exchange_short(self):
        for policy in ("original", "wrestler"):
            start = Walk.open(J, ACTIVE[0], policy=policy)
            prior, counts = observe(start, 65_533)
            self.assertEqual(counts["exchanges"], 4882)
            self.assertEqual(prior.text(), J)
            prior.play(1)
            self.assertEqual(accusation(prior.text()), "L")
