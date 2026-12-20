from collections import Counter
from itertools import permutations
import json
import unittest
from unittest.mock import patch

from experiments.press.match import WORD
from experiments.press.strips import Game, inventory
from instruments.joins import can_finish, first_break

STRIPS = ["Begin ", "a b ", "a c ", "a d ", "a end."]
ORDERS = [[0, 1, 2, 3, 4], [0, 2, 3, 1, 4], [0, 3, 1, 2, 4]]


def pairs(strips, order):
    words = WORD.findall("".join(strips[i] for i in order))
    return Counter(zip(words, words[1:]))


class Strips(unittest.TestCase):
    def test_two_players_at_a_single_table(self):
        joins = inventory(STRIPS, ORDERS)
        game = Game(STRIPS, joins).play()
        self.assertEqual(game.status, "complete")
        self.assertEqual([row["seat"] for row in game.history], [0, 1, 1, 0, 0])
        self.assertCountEqual(game.order(), range(len(STRIPS)))
        self.assertFalse(game.record()["joins"])
        self.assertEqual(pairs(STRIPS, game.order()), pairs(STRIPS, ORDERS[0]))
        with patch("experiments.press.strips.answer", side_effect=lambda bit, line: (bit, None)):
            passive = Game(STRIPS, joins).play()
        self.assertNotEqual(game.order(), passive.order())

    def test_one_copy_of_a_strip_and_every_split_of_a_stride(self):
        for s, orders in [(["There."], [[0]]*3), (STRIPS, ORDERS)]:
            joins = inventory(s, orders)
            finished = Game(s, joins).play().record()
            for i in range(len(s)+1):
                partial = Game(s, joins).play(i).record()
                self.assertEqual(len(partial["loose"]), len(s)-i)
                checkpoint = json.loads(json.dumps(partial))
                replay = Game.resume(s, joins, checkpoint)
                self.assertEqual(replay.play().record(), finished)
            finished["turn"] += 1
            with self.assertRaises(ValueError):
                Game.resume(s, joins, finished)

    def test_a_stranded_game_accounts_for_every_strip(self):
        s = ["Start ", "b ", "b ", "a ", "a ", "a ", "end."]
        joins = inventory(s, [list(range(len(s)))]*3)
        game = Game(s, joins).play()
        self.assertEqual(game.status, "stuck")
        self.assertEqual(len(game.loose), 2)
        self.assertCountEqual(game.hands[0]+game.hands[1]+game.loose, range(len(s)))
        self.assertEqual(len(game.record()["joins"]), 3)
        with self.assertRaises(ValueError):
            game.order()
        self.assertEqual(Game.resume(s, joins, game.record()).record(), game.record())

    def test_a_missing_join_or_doubled_strip_is_detected(self):
        with self.assertRaises(ValueError):
            inventory(STRIPS, [ORDERS[0]]*2+[[0, 1, 2, 3, 3]])
        with self.assertRaises(ValueError):
            inventory(STRIPS, [ORDERS[0]]*2+[[1, 0, 2, 3, 4]])
        with self.assertRaises(ValueError):
            Game(STRIPS, inventory(STRIPS, ORDERS)[1:])

    def test_connectivity_matches_every_possible_finish(self):
        for s in (STRIPS, ["Start ", "b ", "b ", "a ", "a ", "a ", "end."]):
            order = list(range(len(s)))
            joins = inventory(s, [order]*3)
            game = Game(s, joins)
            first = None
            while game.status == "playing":
                game.step()
                possible = any(inventory(s, [game.hands[0]+list(p)+game.hands[1][::-1]]*3)
                               == joins for p in permutations(game.loose))
                self.assertEqual(can_finish(game), possible)
                if not possible and first is None:
                    first = len(game.history)
            cut = dict(strips=s, joins=joins)
            self.assertEqual(first_break(cut, game.history), first)
