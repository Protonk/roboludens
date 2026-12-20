import json
import unittest
from copy import deepcopy
from itertools import product

from experiments.ring.player import Readout, hear
from experiments.ring.stages import Stages
from instruments.appointments import kept, openings, rehear
from instruments.exchange import schedule
from instruments.stages import play, replay


def at_noon():
    game = Stages("combat savoir.", ["at noon."]*3)
    game.next = [[0, 1]]
    # The nine signs of each reader just before the later combat.
    game.clock.players[0].fast = 115
    game.clock.players[1].fast = 251
    game.clock.players[1].slow = 1
    return game.record()


class Hearing(unittest.TestCase):
    def test_every_pair_of_stopping_places_including_the_window_edge(self):
        # Both players read "ter". Fast states here stop at 1, 2 and 3.
        seeds = {1: 34, 2: 1, 3: 0}
        for a, b in product(seeds, repeat=2):
            g = Stages("porter mot.", ["at noon."]*3, tape="T")
            g.clock.players[0].fast = seeds[a]
            g.clock.players[1].fast = seeds[b]
            old = Stages.resume(g.record())
            event, = g.advance("split", echo=True)
            control, = old.advance("split")
            self.assertEqual((event["proposal"]["heard"], event["reply"]["heard"]), (a, b))
            self.assertEqual(g.clock.players[1], old.clock.players[1])
            self.assertEqual(g.loans, old.loans)
            self.assertEqual(event["move"], control["move"])
            self.assertNotIn("arrivals", control)
            fast = old.clock.players[0].fast
            expected = []
            for i in range(a, b):
                expected.append(dict(beat=2, letter="ter"[i], offset=i-1))
                fast = hear(fast, "ter"[i])
            expected.insert(max(0, b-a-1), dict(beat=2, reply=event["reply"]["yes"]))
            self.assertEqual(event["arrivals"], expected)
            self.assertEqual(g.clock.players[0].fast, fast)
            self.assertEqual((g.clock.beat, g.clock.cursor), (2, 4))
            if a >= b:
                self.assertEqual(g.record(), old.record())

    def test_one_accented_letter_and_no_second_fit(self):
        g = Stages("haussés pour.", ["at noon."]*3)
        giver = g.clock.players[0]
        giver.fast = 32
        event, = g.advance("split", skip_fit=[0], echo=True)
        self.assertEqual(event["arrivals"][-1], dict(beat=2, letter="é", offset=0))
        self.assertEqual(giver.fast, hear(hear(32, "s"), "é"))
        self.assertEqual(giver.readout, Readout())
        self.assertIsNone(g.loans[0].features)

    def test_order_alone_can_change_who_opens(self):
        plan = schedule(3, order="walk", echo=True)
        original = play(at_noon(), plan)
        self.assertEqual(original["log"][0]["events"][0]["arrivals"], [
            dict(beat=2, letter="a", offset=0), dict(beat=2, reply=False),
            dict(beat=2, letter="t", offset=1)])
        position = list(replay(original))[1]
        self.assertEqual(kept(original), {(1, 2, 0, 1, "savoir"): 1})
        self.assertEqual(kept(play(at_noon(), plan[:2])), {})
        for change in ("reply-first", "reply-last"):
            altered = rehear(original, 0, 0, change)
            self.assertEqual(kept(altered), {(1, 2, 0, 1, "savoir"): 0})
            after = list(replay(json.loads(json.dumps(altered))))[1]
            self.assertEqual(after["clock"]["players"][1]["slow"], 1)
            after["clock"]["players"][1]["slow"] = -1
            self.assertEqual(position, after)
        muted = rehear(original, 0, 0, "mute")
        ordinary = play(at_noon(), [dict(phase="split")])
        self.assertEqual(muted["log"][0]["events"], ordinary["log"][0]["events"])
        self.assertNotIn("alter_echo", plan[0])
        original["log"][0]["events"][0]["arrivals"][0]["beat"] += 1
        with self.assertRaises(ValueError):
            list(replay(original))

    def test_opening_leaves_everything_else_in_place(self):
        pos = at_noon()
        pos["number"] = 20
        left, right = openings(pos, 0, schedule(3, order="walk", echo=True))
        self.assertEqual(right["start"], pos)
        first = deepcopy(left["start"])
        self.assertEqual(first["next"], [[0, 0]])
        first["next"][0][1] = 1
        self.assertEqual(first, pos)
        self.assertEqual(kept(right), {(21, 22, 0, 1, "savoir"): 1})
        for r in (left, right):
            self.assertEqual(list(replay(r))[-1], r["end"])
        with self.assertRaises(ValueError):
            rehear(right, 0, 0, "mute")
        with self.assertRaises(ValueError):
            openings(right["end"], 0, schedule(1))

    def test_changes_belong_to_one_ordinary_split(self):
        for options in (dict(phase="gang", echo=True), dict(phase="triangle", echo=True),
                        dict(phase="split", alter_echo=[[0, "mute"]]),
                        dict(phase="split", echo=True, alter_echo=[[1, "mute"]]),
                        dict(phase="split", echo=True, alter_echo=[[0, "bad"]]),
                        dict(phase="split", echo=True, alter_echo=[[0, "mute"], [0, "mute"]])):
            g = Stages.resume(at_noon())
            with self.assertRaises(ValueError):
                g.advance(**options)
            self.assertEqual(g.record(), at_noon())
