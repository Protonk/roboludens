from itertools import product
import unittest

from proof import SOURCE, cards, play, proof
from table import HIGH, LOW


class FirstProof(unittest.TestCase):
    def test_one_more_letter(self):
        short, long = play(cards(), last=4), play(cards(), last=5)
        self.assertEqual(short[2].visible, ("aire", "aire"))
        self.assertEqual(long[2].visible, ("naire", "saire"))
        self.assertEqual(proof(short)[2].count("opponent"), 2)
        self.assertEqual(proof(long)[2].count("opponent"), 1)
        for last in range(1, 11):
            reading = proof(play(cards(), last=last))
            self.assertEqual(reading, proof(short if last < 5 else long))
        with self.assertRaises(ValueError):
            play(cards(), last=0)

    def test_change_only_the_french(self):
        before = play(cards())
        flat = SOURCE[:-1] + (SOURCE[-1].replace("[partenaire]", "[adversaire]"),)
        after = play(cards(flat))
        self.assertEqual(before[:2], after[:2])
        self.assertEqual(before[2].offer.knobs, after[2].offer.knobs)
        self.assertEqual((before[2].offer.reading, after[2].offer.reading), (HIGH, LOW))
        self.assertEqual((before[2].setting, after[2].setting), ("-+", "++"))
        self.assertEqual(proof(after)[2].count("opponent"), 2)

    def test_no_orientation_on_the_dial(self):
        for pair in cards():
            for a, b in product("+-", repeat=2):
                swapped = (a+b).translate(str.maketrans("+-", "-+"))
                self.assertEqual(pair.read(a+b), pair.read(swapped))
                self.assertEqual(pair.read(a+b) == LOW,
                                 (a == b) == (pair.french[0] == pair.french[1]))
        book = play(cards())
        self.assertEqual(proof(book, offers=True)[2].count("opponent"), 2)
        for mirror, first, last in ((False, "partner", "opponent"),
                                    (True, "opponent", "partner")):
            sentence = proof(book, mirror=mirror)[2]
            self.assertLess(sentence.index(first), sentence.index(last))

    def test_handshake_first(self):
        front, back = play(cards()), play(cards(handshake=True))
        self.assertIn("virtue", proof(front)[0])
        self.assertIn("merit", proof(back)[0])
        for left, right in zip(back, back[1:]):
            self.assertEqual((left.reader, left.setting), right.offer[:2])
        self.assertEqual(back[2].before, back[0].after)
        self.assertNotEqual(back[2].before, back[1].after)

    def test_a_refusal_leaves_two_spaces(self):
        pairs = cards(handshake=True)
        yes, no = play(pairs), play(pairs, "--")
        self.assertEqual(yes[-1].offer, no[-1].offer)
        self.assertNotEqual(yes[-1].before, no[-1].before)
        self.assertIsNotNone(yes[-1].reply)
        self.assertIsNone(no[-1].reply)
        self.assertEqual([s.count("____") for s in proof(no)], [1, 1, 0])
        self.assertEqual(play(pairs * 2, "--"), no)
