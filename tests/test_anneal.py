from contextlib import redirect_stdout
from io import StringIO
from itertools import combinations
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.__main__ import main
from experiments.press.anneal import Opening, Page, open_page
from experiments.press.edition import COVERS, examination, table
from experiments.press.examine import pieces
from experiments.press.joins import inventory, newton, splice
from experiments.press.pulls import ROLES, pull
from experiments.press.strips import Game, inventory as loose_joins
from instruments.annealing import follow

STRIPS = ["I saw ", "a comma, ", "a drama, ", "a flea, ", "a job, ", "a llama, ",
          "a mob, ", "a mess."]


def cut(strips=STRIPS):
    orders = [list(range(len(strips)))] * 3
    return dict(strips=strips, orders=orders, joins=loose_joins(strips, orders))


def three():
    return [open_page(cut()), open_page(cut(), back=8), open_page(cut(), transfers=False)]


class Rewiring(unittest.TestCase):
    def test_two_passages(self):
        self.assertEqual(list(newton(3)), [(1, 0, 0), (1, 1, -1), (1, 1, 1)])
        self.assertEqual(list(newton(2)), [(1, 0), (1, 1)])
        left = ["The "] + ["long "]*213 + ["night. "]
        right = ["The "] + ["short "]*90 + ["day. "]
        end = ["The ", "end."]
        lines = [["Start. "] + left + right + end]
        cuts = [(0, 1), (0, 216), (0, 308)]
        for at in cuts:
            out, moved = splice(lines, cuts, pinned=at)
            self.assertEqual(out[0], ["Start. "] + right + left + end)
            self.assertEqual(inventory(lines), inventory(out))
            self.assertEqual(moved[0, 216], (0, 1))

    def test_every_exchange_on_small_page(self):
        line = list(pieces("Do you? Do I? Do you? I do."))
        expected = inventory([line])
        for a, b, c in combinations(range(1, len(line)), 3):
            permuted = [line[:a]+line[b:c]+line[a:b]+line[c:]]
            cuts = [(0, i) for i in (a, b, c)]
            if inventory(permuted) == expected:
                self.assertEqual(splice([line], cuts)[0], permuted)
            else:
                with self.assertRaises(ValueError):
                    splice([line], cuts)

    def test_splice_two_circuits_then_rejoin_page(self):
        lines = [["Start ", "the ", "end."], ["the ", "day, "], ["the ", "night, "]]
        two, _ = splice(lines, [(1, 0), (2, 0)])
        one, _ = splice(two, [(0, 1), (1, 0)])
        self.assertEqual(inventory(lines), inventory(one))
        self.assertEqual(len(one), 1)
        self.assertCountEqual(one[0], sum(lines, []))
        for cuts in ([(0, 1), (0, 2)], [(0, 1), (0, 1)], [(0, 0), (1, 0)]):
            with self.assertRaises(ValueError):
                splice(lines, cuts)


class Annealing(unittest.TestCase):
    def test_intervention_after_the_memory_update(self):
        joins = cut()["joins"]
        ordinary = Game(STRIPS, joins).play().record()
        for back in (None, 8):
            game = Opening(STRIPS, joins, back=back).play()
            self.assertEqual(game.record(), ordinary)
            self.assertIn(8, game.refusals)
        for at in (0, 1, 100):
            with self.assertRaises(ValueError):
                open_page(cut(), back=at)

    def test_the_other_player_can_answer_and_the_difference_disappear(self):
        a, b, c = three()
        self.assertEqual(a.lines, b.lines)
        self.assertEqual(a.bits, b.bits)
        self.assertEqual(sum(a.marks[p] != b.marks[p] for p in a.marks), 1)
        report = follow([a, b, c], 3)
        self.assertEqual(report["first"], dict(different_replies=[3, "stand", "cover stand"],
                                               back_same_state=3, maker_different_paper=3))
        self.assertEqual(a.record(), b.record())
        self.assertNotEqual(a.paper(), c.paper())
        self.assertEqual(a.play(50), b.play(50))

    def test_withhold_one_reply_after_the_same_update(self):
        a, b, _ = three()
        a.play(2)
        b.play(2)
        self.assertEqual(a.step(), "stand")
        self.assertEqual(b.step(withhold_cover=True), "release")
        self.assertEqual(a, b)

        line = list(pieces("Look up. The day. The way. The end."))
        a = Page([line], {(0, i): 0 for i in range(1, len(line))}, [1, -1])
        b = Page.resume(a.record())
        self.assertEqual(a.step(), "cover exchange")
        self.assertEqual(b.step(withhold_cover=True), "release")
        self.assertEqual(a.bits, b.bits)
        self.assertEqual(a.paper(), ["Look up. The way. The day. The end."])
        self.assertEqual(b.lines, [line])

    def test_no_old_label_needed_for_a_fresh_cut(self):
        a = three()[0]
        a.play(len(a.marks))
        self.assertFalse(a.marks)
        before = a.paper()
        self.assertEqual(a.step(), "stand")
        self.assertTrue(a.marks)
        self.assertEqual(a.paper(), before)
        a.play(4)
        self.assertNotEqual(a.paper(), before)
        one = open_page(cut(["Alone."]))
        self.assertEqual(one.step(), "no cut")
        self.assertEqual(one.play(10).paper(), ["Alone."])

    def test_words_and_joins_survive_every_beat_including_the_loose_slips(self):
        s = ["Start ", "b ", "b ", "a ", "a ", "a ", "end."]
        a = open_page(cut(s))
        self.assertEqual(a.paper(), ["Start b a a end.", "a ", "b "])
        expected = inventory([list(pieces("".join(s)))])
        for _ in range(120):
            self.assertEqual(inventory(a.lines), expected)
            self.assertCountEqual(sum(a.lines, []), pieces("".join(s)))
            a.step()
        self.assertEqual(len(a.lines), 1)

    def test_resume_at_every_split(self):
        a, b, c = three()
        for p in (a, b, c):
            final = Page.resume(p.record()).play(16)
            for n in range(17):
                held = p.record()
                resumed = Page.resume(json.loads(json.dumps(held)))
                self.assertEqual(resumed.play(16-n), final)
                self.assertEqual(p.record(), held)
                p.step()
        with self.assertRaises(ValueError):
            Page.resume(dict(a.record(), marks=[[0, 0, 1]]))
        with self.assertRaises(ValueError):
            Page.resume(dict(a.record(), lines=[["I saw ", "a comma."]], marks=[]))
        with self.assertRaises(ValueError):
            Page.resume(dict(a.record(), cursor=2.5))

    def test_follow_is_an_observer(self):
        seen = three()
        direct = three()
        follow(seen, 60)
        for p in direct:
            p.play(60)
        self.assertEqual(seen, direct)
        seen[0].cursor += 1
        with self.assertRaisesRegex(ValueError, "clocks"):
            follow(seen, 0)


class Impressions(unittest.TestCase):
    def setUp(self):
        folder = TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.home = Path(folder.name)
        self.sets = self.home / ".press" / "sets"
        self.sitting(STRIPS)

    def sitting(self, strips):
        vault = self.sets / "Old"
        vault.mkdir(parents=True, exist_ok=True)
        (vault / "fr.txt").write_text("Bonjour.")
        covers = dict(zip(COVERS, "xyz"))
        (vault / "deal.json").write_text(json.dumps(dict(covers=covers)))
        for name in covers.values():
            (vault / (name+".txt")).write_text("".join(strips))
        folder = table(self.home, "Old")
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "cut.json").write_text(json.dumps(cut(strips)))

    def run_press(self, *args):
        with redirect_stdout(StringIO()) as output:
            main(args, home=self.home, compositor=str.encode)
        return output.getvalue().strip()

    def test_slips_can_return_without_a_fictitious_join(self):
        self.sitting(["Start ", "b ", "b a ", "a ", "a a ", "end."])

        def proof(main, slips, right):
            self.assertEqual(right, "")
            return "|".join([main] + slips).encode()

        shelf = pull(self.home, "Old", "Proof", str.encode, at=2, beats=0, proof=proof)
        for cover in COVERS:
            self.assertEqual((shelf / (cover+".pdf")).read_bytes(), b"Start b b a end.|a |a a ")
        with self.assertRaisesRegex(ValueError, "slips"):
            examination(self.home, "Proof")
        self.assertFalse(table(self.home, "Proof").exists())
        pull(self.home, "Proof", "Joined", str.encode, beats=60)
        self.assertTrue(examination(self.home, "Joined")["joins"])

    def test_saved_position_must_match_the_impression(self):
        pull(self.home, "Old", "First", str.encode, at=8, beats=2)
        (self.sets / "First" / "pass.txt").write_text("Another page.")
        with self.assertRaisesRegex(ValueError, "printed words"):
            pull(self.home, "First", "Next", str.encode, beats=2)
        self.assertFalse((self.sets / "Next").exists())

    def test_pause_print_continue_and_examine(self):
        shelf = Path(self.run_press("anneal", "Old", "First", "--at", "8", "--beats", "2"))
        self.assertEqual(len(list(shelf.glob("*.pdf"))), 3)
        originals = [Path(f).read_bytes() for f in self.run_press("read", "First").splitlines()]
        self.assertEqual(len(set(originals)), 1)
        self.run_press("anneal", "First", "Next", "--beats", "12")
        self.run_press("anneal", "Old", "Whole", "--at", "8", "--beats", "14")
        for role in ROLES:
            self.assertEqual((self.sets/"Next"/(role+".json")).read_bytes(),
                             (self.sets/"Whole"/(role+".json")).read_bytes())
        self.assertEqual(originals, [Path(f).read_bytes() for f in self.run_press("read", "First").splitlines()])
        self.assertEqual((self.sets/"Next"/"fr.txt").read_text(), "Bonjour.")
        self.assertTrue(examination(self.home, "Next")["joins"])
        with self.assertRaises(FileExistsError):
            pull(self.home, "First", "Next", str.encode)
        with self.assertRaises(ValueError):
            pull(self.home, "Old", "Invalid", str.encode)
        with self.assertRaises(ValueError):
            pull(self.home, "First", "Invalid", str.encode, beats=-1)
        self.assertFalse((self.sets/"Invalid").exists())
