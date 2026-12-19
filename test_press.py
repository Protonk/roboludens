from collections import Counter
from importlib.util import find_spec
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from match import Match
from press import Press, INTERVAL, OPENING

EN = "In a room of my own is a box of old keys. In a field of rye is a row of trees."
FR = "Dans ma chambre il y a une boîte de vieilles clés. Dans un champ de seigle il y a une rangée d’arbres."


def joins(m):
    return Counter(zip([""]+m.words, m.gaps, m.words+[""]))


class Play(unittest.TestCase):
    def test_plain_text(self):
        text = "“Don’t go in,” I said.\n\nGo in."
        self.assertEqual(Match.open(text).text(), text)
        with self.assertRaises(ValueError):
            Match.open(text, FR)

    def test_turns_and_replay(self):
        m = Match.open(EN, FR)
        before = joins(m)
        m.play(17)
        self.assertNotEqual(m.text(), EN)
        m.play(233)
        self.assertEqual(before, joins(m))
        other = Match.open(EN, FR)
        other.play(250)
        self.assertEqual(m, other)

    def test_short_word(self):
        m = Match.open("It is a house. It was a horse.")
        m.offer = [1, 2]
        self.assertEqual(m.reply(7, -1), (5, 6))
        m.exchange((5, 6))
        self.assertEqual(m.text(), "It was a house. It is a horse.")

    def test_carry_both_directions(self):
        text = "a quiet life of sorts.\n\na day of rest."
        for offer, reply in (([1, 3], (6, 7)), ([6, 7], (1, 3))):
            m = Match.open(text, "une vie tranquille.\n\nun jour de repos.")
            initial = joins(m)
            displaced = m.cues[slice(*reply)]
            m.offer = offer
            m.exchange(reply)
            self.assertEqual(m.cues[slice(*m.offer)], displaced)
            self.assertEqual(m.text(), "a day of sorts.\n\na quiet life of rest.")
            self.assertEqual(joins(m), initial)

    def test_french_and_memory(self):
        m = Match.open("a red bird in a room with a chair")
        m.offer = [1, 2]
        # The single and the pair draw a question. Two single cues can settle it.
        self.assertFalse(m.take(1, (5, 7)))
        m.cues[1], m.cues[5] = "rouge", "pièce"
        self.assertTrue(m.take(1, (5, 7)))
        m = Match.open("two tall trees by two small trees")
        m.offer = [0, 2]
        self.assertTrue(m.take(1, (4, 6)))
        m.bits[1] = 1
        self.assertFalse(m.take(1, (4, 6)))

    def test_edit_preserves_seat_offer_cues(self):
        m = Match.open(EN, FR)
        m.play(1)
        m.bits[0] = 1
        self.assertEqual(m.revise(m.text()), m)
        changed = m.revise("Once more. " + EN)
        self.assertEqual(changed.at, [i+2 for i in m.at])
        self.assertEqual(changed.bits, m.bits)
        self.assertEqual(changed.turn, m.turn)
        self.assertEqual(changed.cues[2:], m.cues)
        self.assertEqual(changed.offer, [2, 3])
        self.assertIsNone(m.revise(EN[3:]).offer)


@unittest.skipUnless(find_spec("reportlab"), "PDF tests need ReportLab")
class Printing(unittest.TestCase):
    def test_archive_clock_and_return(self):
        with TemporaryDirectory() as home:
            p = Press(Path(home))
            first = p.start("main", EN, FR, 0)
            saved = first.read_bytes()
            self.assertTrue(saved.startswith(b"%PDF-"))
            second = p.pull("main", INTERVAL-1)
            self.assertEqual(saved, second.read_bytes())
            p.pull("main", 43*INTERVAL)
            now, _ = p.load(p.latest("main"))
            check = Match.open(EN, FR)
            check.play(OPENING+43)
            self.assertEqual(now, check)
            old, _ = p.load(p.find(first))
            copy = p.edit(first)
            self.assertEqual(old.text(), copy.read_text().strip())
            with self.assertRaises(FileExistsError):
                p.edit(first)
            manuscript = "Again.\n\n" + copy.read_text()
            p.resume(first, manuscript, "another", 99*INTERVAL)
            new, _ = p.load(p.latest("another"))
            self.assertEqual(new, old.revise(manuscript))
            self.assertEqual(p.load(p.latest("main"))[0], now)
            with self.assertRaises(ValueError):
                p.resume(first, manuscript, "main", 0)
            first.unlink()
            self.assertEqual(p.reprint(first, first).read_bytes(), saved)


if __name__ == "__main__":
    unittest.main()
