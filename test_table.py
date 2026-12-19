import unittest
from fractions import Fraction
from itertools import product

from first import echo, openings
from table import Deal, HIGH, LOW, Line, Probe, Table, Wager, beats, dial, opening


class TwoKnobs(unittest.TestCase):
    def test_opening_from_multiplication(self):
        # Directly count the halvings. Keep a date when the possible interval
        # for the stride in turns shrinks, including a change of either end.
        hand = Fraction(1)
        turns = 0
        lo, hi = 0, 1
        deals = []
        for tick in range(1, 201):
            hand *= Fraction(3, 2)
            halved = hand >= 2
            if halved:
                hand /= 2
                turns += 1
            old = lo, hi
            lo = max(lo, Fraction(turns, tick))
            hi = min(hi, Fraction(turns + 1, tick))
            if (lo, hi) != old:
                deals.append(Deal(tick, "B" if halved else "A"))
        self.assertEqual(tuple(deals), opening())

    def test_dial(self):
        for a, b in product("+-0", repeat=2):
            if "0" in (a, b):
                self.assertEqual(dial("A", a+b), 1)
                self.assertEqual(dial("B", a+b), 1)
            else:
                self.assertEqual(dial("A", a+b), LOW if a == b else HIGH)
                self.assertEqual(dial("B", a+b), HIGH if a == b else LOW)

    def test_wait_and_reconsider(self):
        start = Table(opening())
        wrong = Wager("++", LOW)
        request = Probe(wrong, wrong)
        middle = start.play("Double", request)
        self.assertEqual(middle.tape, ())
        self.assertEqual(middle.view().mine[0].reading, HIGH)
        with self.assertRaisesRegex(ValueError, "Wait"):
            middle.play("Gambler", wrong)
        with self.assertRaisesRegex(ValueError, "one probe"):
            middle.play("Double", request)

        win = middle.play("Double", Wager("+-", LOW))
        lose = middle.play("Double", wrong)
        self.assertEqual(win.events[0].before, start.view())
        self.assertEqual(win.events[1].before.mine[0].action.if_refused, wrong)
        self.assertEqual(sum(r.net for _, r in win.events), Fraction(7, 8))
        self.assertEqual(sum(r.net for _, r in lose.events), Fraction(-1, 8))
        self.assertEqual(middle.tape, ())

    def test_zero_only_on_trial(self):
        t = Table(opening())
        invalid = Wager("0+", 1)
        for action in (invalid, Probe(invalid, invalid), Wager("+++", LOW),
                       Wager("++", 2), Probe(Wager("++", LOW), Wager("x0", 1))):
            with self.assertRaises(ValueError):
                t.play("Double", action)
        self.assertEqual(t.events, ())

    def test_what_the_gambler_can_tell(self):
        direct, both, one = openings()
        self.assertEqual(direct.view(), both.view())
        self.assertEqual(both.view(), one.view())
        self.assertEqual(both.view().tape, (Line("Double", "+-", LOW),))
        self.assertEqual(both.view().mine, ())
        quick, slow, idle = (t.replay(clock=beats).view() for t in openings())
        self.assertEqual(quick.waits, (1,))
        self.assertEqual(slow.waits, (2,))
        self.assertEqual(slow, idle)

    def test_replay_stops_before_the_first_different_choice(self):
        direct, both, _ = openings()
        for t in (direct, both):
            played = t.play("Gambler", echo(t.view()))
            self.assertEqual(played.replay(), played)
            replay = played.replay(clock=beats)
            if t == direct:
                self.assertEqual(replay.events, played.events)
            else:
                self.assertEqual(replay.events, both.events)
                self.assertEqual(replay.view().player, "Gambler")
                self.assertEqual(replay.play("Gambler", Wager("++", LOW)).tape[-1].reading, LOW)

    def test_receipts_follow_their_owners_for_twelve_hands(self):
        t = Table(opening(), clock=beats)
        for _ in range(6):
            t = t.play("Double", Probe(Wager("++", LOW), Wager("00", 1)))
            t = t.play("Double", Wager("--", LOW))
            t = t.play("Gambler", echo(t.view()))
        self.assertEqual(t.view().waits, (1,) * 6)
        self.assertEqual(t.events[-1].before.waits, (2,) * 6)
        self.assertEqual(len(t.view().mine), 12)
        self.assertEqual(len(t.events[-1].before.mine), 5)
        self.assertEqual(t.replay(), t)
        with self.assertRaisesRegex(ValueError, "Out of deals"):
            t.play("Double", Wager("++", LOW))
