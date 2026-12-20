from itertools import combinations_with_replacement, permutations
from math import log2
from statistics import median
import unittest

from experiments.press.examine import examine, information, reader
from experiments.press.match import strip
from experiments.press.partition import partition


def cuts(tape):
    """All partitions, forgetting order but keeping every occurrence."""
    result = set()
    for mask in range(1 << (len(tape)-1)):
        boundaries = [0] + [i for i in range(1, len(tape)) if mask & (1 << (i-1))] + [len(tape)]
        result.add(tuple(sorted(tape[a:b] for a, b in zip(boundaries, boundaries[1:]))))
    return result


def naive_reader(tapes):
    sizes = []
    for tape in tapes:
        for i in range(len(tape)):
            a, b = i, i+1
            while all(tape[a:b] in other for other in tapes):
                size = b-a
                if size == len(tape):
                    break
                if b == len(tape) or (a and strip()[i+size-1] == "H"):
                    a -= 1
                else:
                    b += 1
            sizes.append(size)
    return median(sizes)


class Examinations(unittest.TestCase):
    def test_triad(self):
        a, b, c = "ABC", "BCA", "CAB"
        self.assertEqual(partition([a, b, c])[2], 3)
        for x, y in permutations([a, b, c], 2):
            self.assertEqual(partition([x, y, x])[2], 2)

    def test_every_three_arrangements_of_aabc(self):
        possibilities = {"".join(t): cuts(t) for t in permutations("AABC")}
        for tapes in combinations_with_replacement(possibilities, 3):
            common = set.intersection(*(possibilities[t] for t in tapes))
            blocks, orders, lower = partition(tapes)
            self.assertEqual(lower, min(map(len, common)), tapes)
            self.assertEqual(len(blocks), lower)
            self.assertIn(tuple(sorted(blocks)), common)
            for order, tape in zip(orders, tapes):
                self.assertCountEqual(order, range(lower))
                self.assertEqual("".join(w for i in order for w in blocks[i]), tape)
            self.assertEqual(reader(tapes), naive_reader(tapes))

    def test_no_unproved_claim_after_a_limit(self):
        tapes = ["ABACA", "ACABA", "CABAA"]
        blocks, orders, lower = partition(tapes, budget=0)
        self.assertLess(lower, len(blocks))
        for order, tape in zip(orders, tapes):
            self.assertEqual("".join(w for i in order for w in blocks[i]), tape)
        self.assertEqual(partition(tapes[::-1], budget=0)[0], blocks)

    def test_punctuation_and_identity(self):
        pages = ["After Joe, and May, and Joe.", "After May, and Joe, and Joe."] * 2
        result = examine(pages[:3])
        for order, page in zip(result["orders"], pages):
            self.assertEqual("".join(result["strips"][i] for i in order), page)
        self.assertIsNone(result["bits32"])
        self.assertEqual(examine([pages[0]]*3)["median"], 6)
        self.assertEqual(examine([pages[0]]*3)["lower"], 1)
        with self.assertRaises(ValueError):
            examine(["missing", "missing", "lost"])

    def test_information(self):
        tapes = ["ABC", "BCA", "CAB"]
        self.assertEqual(information(tapes, 1), 0)
        self.assertAlmostEqual(information(tapes, 3), log2(3))
        self.assertEqual(information(["A"*40]*3), 0)
