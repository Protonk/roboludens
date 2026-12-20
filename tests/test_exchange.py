from collections import Counter
from copy import deepcopy
import json
import unittest

from experiments.ring.exchange import carry_signs, destination, exchange
from experiments.ring.player import Player, Readout
from experiments.ring.stages import Stages
from instruments.exchange import counts, matched, rolling, schedule, small
from instruments.stages import alternate, play, replay, working


LINE = "La vertu du catch, c'est d'être un spectacle excessif."
BOOKS = ["Catch today is a thing for me."]*3


class Orders(unittest.TestCase):
    def test_exchange_is_its_own_inverse_and_identical_words_are_silent(self):
        for pair in (["Catch", "today"], ["today", "Catch"], ["Catch", "Catch"]):
            for old in (1, -1):
                words = pair.copy()
                new, moved = exchange(words, 0, 1, old)
                self.assertEqual(moved, old != new)
                self.assertEqual(moved, pair != words)
                self.assertEqual(exchange(words, 0, 1, new), (old, moved))
                self.assertEqual(pair, words)

    def test_every_opening_and_every_hand(self):
        self.assertEqual(small(), dict(positions=1024, hands=4, minimum=256, maximum=256))
        self.assertEqual(small(seats=(1, 1, 0)), small())
        self.assertEqual(small([("I", "I"), ("a", "watch")])["minimum"], 2)

    def test_an_old_sign_travels_and_an_identical_strip_has_no_visible_reverse(self):
        strips = [["one", "two", "three"], ["A", "B", "C"], ["it", "it"]]
        old = (-1, 1)
        receipts = carry_signs(strips, 0, old, [Player(slow=1), Player(slow=-1)])
        self.assertEqual(strips[:2], [["three", "two", "one"], ["A", "B", "C"]])
        move = dict(starts=[4, 0, 3], direction=-1, width=3, carried=receipts)
        self.assertEqual(destination(move, 0, 4), (2, 5))
        self.assertEqual(destination(move, 1, 0), (0, 4))
        self.assertEqual(destination(move, 0, 3), (0, 3))
        silent = carry_signs(strips, 2, old, [Player(slow=1), Player(slow=1)])
        self.assertEqual(len(silent), 1)
        self.assertFalse(silent[0]["distinct"])

    def test_a_return_can_pass_the_same_word_to_the_other_reader(self):
        g = Stages(LINE, BOOKS)
        g.advance("split")
        sign = Stages.resume(g.record())
        a, = sign.advance("gang", order="sign")
        b, = g.advance("gang", order="turn")
        self.assertEqual(a["appointment"], [5, 1])
        self.assertEqual(b["appointment"], [5, 0])
        self.assertTrue(b["order"]["passed"])
        self.assertEqual(b["order"]["old"], -1)
        self.assertEqual(g.clock.players[0].slow, 1)
        self.assertEqual(g.clock.players[0].readout, Readout())
        self.assertEqual(g.clock.record(), sign.clock.record())
        self.assertEqual(g.books, sign.books)
        self.assertTrue(g.books[b["order"]["book"]][0].startswith("today Catch"))
        self.assertEqual(sign.advance("split")[0]["received"], "catchst")
        self.assertEqual(g.advance("split")[0]["received"], "êtrest")

    def test_no_exchange_before_return_or_without_a_fitted_answer(self):
        for skip, forget in [([], False), ([0], True)]:
            g = Stages(LINE, BOOKS)
            g.advance("split", skip_fit=skip)
            before = g.record()
            e, = g.advance("gang", order="walk", forget=forget)
            self.assertNotIn("order", e)
            self.assertEqual(g.books, before["books"])
            self.assertIsNone(g.bookmarks)
        g = Stages(LINE, BOOKS)
        g.advance("split")
        e, = g.advance("gang", witnesses=[], order="walk")
        self.assertEqual(e["action"], "wait")
        self.assertIsNone(g.bookmarks)
        copy = Stages.resume(g.record())
        self.assertNotIn("order", copy.advance("gang", witnesses=[], order="turn")[0])
        self.assertIn("order", g.advance("gang", witnesses=[], order="walk")[0])

    def test_bookmarks_visit_all_addresses_on_unequal_pages_and_resume(self):
        g = Stages(LINE, BOOKS)
        rows = [["a"], ["b", "c", "d"], ["e", "f"]]
        self.assertEqual([g.walk(0, rows) for _ in range(7)],
                         [(0, 0), (1, 0), (2, 0), (1, 1), (2, 1), (1, 2), (0, 0)])
        rec = play(Stages(LINE, BOOKS).record(), schedule(12, carry=True, order="walk"))
        positions = list(replay(json.loads(json.dumps(rec))))
        self.assertNotIn("bookmarks", positions[0])
        self.assertIn("bookmarks", working(positions[2]))
        changed = deepcopy(positions[2])
        changed["bookmarks"][0][1] = 500
        with self.assertRaises(ValueError):
            Stages.resume(changed)
        self.assertEqual(play(positions[4], schedule(8, carry=True, order="walk"))["end"], rec["end"])
        rec["log"][1]["events"][0]["order"]["old"] *= -1
        with self.assertRaises(ValueError):
            list(replay(rec))

    def test_the_marked_word_stays_with_the_hand_during_an_exchange(self):
        g = Stages(LINE, BOOKS)
        g.advance("split")
        g.insert(0, "ch", 0, 0, 0)
        self.assertEqual(g.hand.pair.place, 0)
        event, = g.advance("gang", order="turn", witnesses=[0])
        self.assertTrue(event["order"]["changed"])
        self.assertEqual(g.hand.pair.place, 1)
        self.assertEqual(Stages.resume(g.record()).record(), g.record())


class Observer(unittest.TestCase):
    def test_invisible_difference_in_the_live_books(self):
        # Both "I" and "a" precede every other word in either paragraph.
        # They never meet and neither can answer a two-letter question.
        openings = {}
        for name, words in [("I", ["I watch.", "a watch."]), ("a", ["a watch.", "I watch."])]:
            books = ["\n\n".join(words), "we catch.\n\nwe catch.", "still here.\n\nstill here."]
            openings[name] = Stages(LINE+"\n\n"+LINE, books).record()
        self.assertEqual(matched(openings), [["I", "a"]])
        runs = {key: play(p, schedule(48, carry=True, order="walk")) for key,p in openings.items()}
        self.assertEqual(counts(runs, 48)[0], dict(names=["I", "a"], books=2,
                                                    votes=1, heard=1, french=1, moves=1))
        windows = list(rolling(runs, 8))
        self.assertEqual(len(windows), 41)
        self.assertTrue(all(w[0]["books"] == 2 and w[0]["moves"] == 1 for w in windows))
        self.assertTrue(any("I" in e.get("order", {}).get("words", [])
                            for step in runs["I"]["log"] for e in step["events"]))
        for r in runs.values():
            inventory = Counter("".join(map("".join, r["start"]["books"])))
            for state in replay(r):
                self.assertEqual(Counter("".join(map("".join, state["books"]))), inventory)

    def test_match_requires_the_clock_and_the_whole_fit(self):
        a = Stages(LINE, BOOKS).record()
        b, c = deepcopy(a), deepcopy(a)
        b["clock"]["cursor"] += 1
        c["clock"]["players"][0]["readout"]["rhs"][0] += 1
        self.assertEqual(len(matched({"a":a, "b":b, "c":c})), 3)
        runs = dict(old=play(a, alternate(2)), new=play(a,schedule(2, order="turn")))
        with self.assertRaises(ValueError):
            counts(runs, 2)
        with self.assertRaises(ValueError):
            list(rolling(runs, 3))
