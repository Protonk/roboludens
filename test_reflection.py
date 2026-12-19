import unittest
from itertools import product

from reflection import Setup, differences, run
from table import Deal, HIGH, LOW, Probe, Table, Wager, dial, opening


class Reflection(unittest.TestCase):
    def test_first_disagreement(self):
        self.assertEqual(run(Setup("chair")), run(Setup("player")))
        fixed = run(Setup("chair", swap=True))
        carried = run(Setup("player", swap=True))
        self.assertEqual(fixed[:2], carried[:2])
        self.assertEqual(differences(fixed, carried),
                         dict(name=None, view=3, line=3, bet=3, move=3, net=3))
        self.assertEqual(fixed[2].seen.tape[-1], ("other", "+-", HIGH))
        self.assertEqual(carried[2].seen.tape[-1], ("me", "++", HIGH))
        self.assertEqual(fixed[2].receipt.action.knobs, "++")
        self.assertEqual(carried[2].receipt.action.knobs, "+-")

    def test_seat_exchange_and_reversal(self):
        # Carrying a convention to the other chair and turning the strip
        # around cancel one another, apart from the recorded names.
        for read in ("chair", "player", "common"):
            t = run(Setup(read, swap=True, reverse=(read == "player")))
            self.assertEqual(differences(run(Setup(read)), t),
                             dict(name=1, view=None, line=None, bet=None, move=None, net=None))

    def test_knob_order_is_private_but_the_move_is_public(self):
        reflected = run(Setup(knobs=True))
        self.assertEqual(differences(run(), reflected),
                         dict(name=None, view=None, line=None, bet=None, move=2, net=None))
        self.assertEqual(reflected[1].wager.knobs, "+-")
        self.assertEqual(reflected[1].receipt.action.knobs, "-+")

    def test_every_orientation_uses_the_same_deals_and_only_the_past(self):
        deals = opening()
        for read in ("chair", "player", "common"):
            for flags in product((False, True), repeat=3):
                setup = Setup(read, *flags)
                with self.subTest(setup=setup):
                    turns = run(setup)
                    self.assertEqual(len(turns), len(deals))
                    for i, (turn, deal) in enumerate(zip(turns, deals)):
                        self.assertEqual(len(turn.seen.tape), i)
                        self.assertEqual(len(turn.seen.mine), i // 2)
                        self.assertEqual(turn.seen.waits, (1,) * ((i + 1) // 2))
                        receipt = turn.receipt
                        self.assertEqual(receipt.reading, dial(deal.machine, receipt.action.knobs))
                        if i:
                            self.assertTrue(1 <= turn.source <= i)
                            source = turns[turn.source - 1].receipt
                            self.assertEqual(turn.seen.tape[-1].reading, source.reading)
                            guessed = deals[turn.source - 1].machine
                            self.assertEqual(receipt.net, int(deal.machine == guessed))

    def test_change_can_remain_on_tape_after_it_stops_affecting_moves(self):
        for read, hands in (("chair", [2, 3]), ("player", [2]), ("common", list(range(2, 13)))):
            setup = Setup(read, swap=True)
            a, b = run(setup), run(setup, flip_second=True)
            self.assertEqual(differences(a, b),
                             dict(name=None, view=3, line=None, bet=2, move=2, net=None))
            self.assertEqual([i for i, (x, y) in enumerate(zip(a, b), 1)
                              if x.receipt.action != y.receipt.action], hands)
            self.assertNotEqual(a[-1].seen.tape, b[-1].seen.tape)

    def test_different_lines_can_recommend_the_same_bet(self):
        for x, y, z in product("AB", repeat=3):
            deals = tuple(Deal(i, m) for i, m in enumerate((x, y, z), 1))
            left = run(Setup("chair", swap=True), deals)
            right = run(Setup("player", swap=True), deals)
            diff = differences(left, right)
            self.assertEqual(diff["line"], 3)
            self.assertEqual(diff["move"], 3 if x != y else None)

    def test_private_probe_keeps_its_owner(self):
        setup = Setup(knobs=True, reverse=True)
        request = Probe(Wager("+-", LOW), Wager("0+", 1))
        t = Table(opening()).play("Double", request)
        local = setup.local(t.view())
        self.assertEqual(local.mine[0].action, Probe(Wager("-+", LOW), Wager("+0", 1)))
        self.assertEqual(setup.translate(local.mine[0].action), request)
        t = t.play("Double", Wager("+-", LOW))
        self.assertEqual(setup.local(t.view()).mine, ())
