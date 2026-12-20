from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
import json
from math import log2
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.__main__ import main
from experiments.press.anneal import Page
from experiments.press.circuit import Return, choose, compare, deliver, opening, play
from experiments.press.examine import information, pieces
from experiments.press.joins import inventory
from experiments.press.questions import nominations, questions
from experiments.press.quotations import current
from experiments.press.relay import DIRECT, RETRACE, VIA_ENGLISH, VIA_GERMAN, relay
from instruments.circuit import continue_play, replay
from instruments.returns import Record, common_actions, partition


QUOTES = ["at the sea", "at the door"]
READER = "We see the tree by day. I see the door by day. A sea and the street."


def sample():
    nouns = "tree sea tree door street end hall".split()
    text = "Start. " + " ".join(f"Look at the {noun} by day." for noun in nouns) + " Enough."
    return Page([list(pieces(text))], {}, [-1, -1])


def deck():
    return relay("Retour.", lambda text, source, target: READER if target == "en" else text + " " + target)


class Journeys(unittest.TestCase):
    def test_each_leg_reads_only_the_last_arrival(self):
        deliveries = []

        def translate(text, source, target):
            self.assertEqual(text.split("-")[-1], source)
            deliveries.append(text)
            return text + "-" + target

        pages = relay("fr", translate)
        self.assertEqual(len(deliveries), 10)
        self.assertEqual(pages, {name: name for name in pages})
        self.assertTrue({DIRECT, VIA_GERMAN, VIA_ENGLISH, RETRACE} <= pages.keys())
        with self.assertRaises(ValueError):
            relay("Un.\n\nDeux.", lambda *args: "One.")

    def test_equal_weight_for_different_lengths(self):
        self.assertAlmostEqual(information(["aa", "bbb", "cccc"], 1), log2(3))
        self.assertAlmostEqual(information(["AB", "ABAB", "ABABAB"], 1), 0)
        self.assertIsNone(information(["a", "bb", "ccc"], 2))

    def test_late_question_and_common_action(self):
        r = Record((0, 1, 2))
        table = [{0: (1, True), 1: (2, True), 2: None},
                 {0: (3, True), 1: (3, False), 2: (3, False)}]
        report = choose(r, table)
        self.assertEqual(report["D"], [3, 2])
        self.assertEqual(report["chosen"], 1)
        self.assertEqual(report["appointment"], [1])
        self.assertEqual(report["motion"], [])
        self.assertEqual(report["bits"], 2)
        narrowed = r.receive(table[1], (3, False))
        self.assertEqual(narrowed.rows, (1, 2))
        self.assertEqual(narrowed.handoff_bits([table[1]]), 0)
        self.assertEqual(narrowed.handoff_bits(table), 1)
        self.assertEqual(common_actions([{1, 2}, {2, 3}]), {2})
        self.assertEqual(common_actions([{1}, {2}]), set())
        with self.assertRaises(ValueError):
            r.receive(table[1], (5, True))

    def test_hold_the_corner_and_move_between_rows(self):
        before = sample()
        pages, receipts, live = opening(before, QUOTES)
        self.assertEqual(len(pages), 35)
        self.assertEqual(receipts[live]["rank"], live+1)
        self.assertEqual(partition(pages, 3), [list(range(35))])
        self.assertGreater(len(partition(pages, 5)), 1)
        record = Record(tuple(range(35)))
        corner = Return.carry(pages, record, VIA_GERMAN, deck())
        self.assertEqual(corner.french, deck()["fr-de-en-fr"])
        self.assertEqual(corner.visit(live).beat, pages[live].beat+3)
        self.assertEqual(corner.visit(live, 35), corner.visit(live))
        self.assertEqual(corner.visit(live, -1), corner.visit(live, 34))
        self.assertNotEqual(corner.visit(live, 1), corner.visit(live))
        snapshot = corner.pages[live].record()
        corner.visit(live).lines[0][0] = "Edited. "
        self.assertEqual(corner.pages[live].record(), snapshot)
        menu = questions(before.paper()[0], READER)
        pair, replies, _ = deliver(corner, menu)
        self.assertIsNone(compare(corner, [], pair, replies))
        answer, page, _ = corner.ask(live, pair)
        self.assertEqual(replies[live], answer)
        self.assertGreater(page.beat, corner.pages[live].beat)
        self.assertEqual(corner.pages[live].record(), snapshot)
        self.assertEqual(before, sample())
        with self.assertRaises(ValueError):
            Return.carry(pages, record, DIRECT, deck())
        with self.assertRaises(ValueError):
            nominations(before, ["at the sea", "Enough."])

    def test_turns_replay_and_change_departure(self):
        start = sample()
        turns = play(start, 99, QUOTES, deck())
        self.assertEqual(turns, play(start, 99, QUOTES, deck()))
        reverse = play(start, 99, QUOTES, deck(), reverse=True)
        self.assertEqual(turns[0], reverse[0])
        self.assertEqual(reverse[1]["circuit"]["route"], VIA_ENGLISH)
        self.assertEqual([t["remaining"] for t in turns], [98, 97, 96])
        self.assertEqual([len(t["circuit"]["surviving"]) for t in turns], [35, 7, 2])
        for turn in turns:
            self.assertEqual(inventory(turn["page"]["lines"]), inventory(start.lines))
        for t in turns[1:]:
            report = t["circuit"]
            self.assertEqual(report["tick"], t["start"]+3)
            self.assertGreater(report["done"], report["tick"])
            self.assertEqual(report["done"], t["page"]["beat"])
            self.assertEqual(report["controls"][DIRECT]["different_replies"], 0)
        self.assertIn("at_first_return", turns[-1]["circuit"])
        self.assertEqual(sample(), start)
        with self.assertRaises(ValueError):
            play(start, 2, QUOTES, deck())

    def test_advance_one_clock_without_a_consultation(self):
        p, q = sample(), sample()
        q.advance()
        q.advance()
        frozen = q.record()
        self.assertEqual(continue_play(p, q, 12), dict(reply=None, paper=None, same_state=0))
        self.assertEqual(p, sample())
        self.assertEqual(q.record(), frozen)
        q.cursor += 1
        with self.assertRaises(ValueError):
            continue_play(p, q, 12)
        with self.assertRaises(ValueError):
            continue_play(q, p, 12)


class Shelf(unittest.TestCase):
    def test_same_ledger_and_no_partial_charge(self):
        with TemporaryDirectory() as folder, redirect_stdout(StringIO()):
            home = Path(folder)
            vault = home / ".press" / "sets" / "Pilot"
            vault.mkdir(parents=True)
            (vault/"fr.txt").write_text("Retour.")
            (vault/"deal.json").write_text(json.dumps(dict(covers={"III": "maker"}, anneal={"stop": 0})))
            (vault/"maker.json").write_text(json.dumps(sample().record()))
            (vault/"maker.txt").write_text(sample().paper()[0])
            (vault/"relay.json").write_text(json.dumps(dict(pages=deck())))
            args = ["circuit", "Pilot", "III", *QUOTES]
            shelf = home / "output/pdf/Quotations/Pilot/III"
            shelf.mkdir(parents=True)
            conflict = shelf / "002.pdf"
            conflict.write_bytes(b"earlier")
            with self.assertRaises(SystemExit), redirect_stderr(StringIO()):
                main(args, home=home, compositor=str.encode)
            self.assertEqual(conflict.read_bytes(), b"earlier")
            self.assertEqual(current(home, "Pilot", "III"), (sample(), 100))
            self.assertFalse((shelf/"001.pdf").exists())
            conflict.unlink()
            main(args, home=home, compositor=str.encode)
            self.assertEqual(current(home, "Pilot", "III")[1], 97)
            self.assertEqual(len(list(shelf.glob("*.pdf"))), 3)
            for _ in range(2):
                main(["read", "Pilot", "--relay"], home=home, compositor=str.encode)
            self.assertEqual(current(home, "Pilot", "III")[1], 97)
            self.assertEqual(len(list((home/"output/pdf/Circuits/Pilot").glob("*.pdf"))), 3)
            ledger = home / ".press/quotations/Pilot/III"
            snapshot = {p: p.read_bytes() for p in ledger.glob("*.json")}
            run = replay(home, "Pilot", "III", 1, compare=True)
            self.assertEqual(run["surviving"], [35, 7, 2])
            self.assertEqual(run["controls"][VIA_GERMAN]["after"][VIA_ENGLISH], 2)
            self.assertEqual(run["controls"][DIRECT]["after"][DIRECT], 2)
            self.assertEqual(run["held"]["both"][0], 7)
            for key in ("motion", "choices"):
                for part, both in zip(run["held"][key], run["held"]["both"]):
                    self.assertGreaterEqual(part, both)
            reverse = replay(home, "Pilot", "III", 1, reverse=True)
            self.assertEqual(reverse["order"], "reversed")
            self.assertEqual(snapshot, {p: p.read_bytes() for p in ledger.glob("*.json")})
            self.assertEqual(current(home, "Pilot", "III", after=0), (sample(), 100))
            filename = ledger/"002.json"
            receipt = json.loads(filename.read_bytes())
            receipt["circuit"]["chosen"] = 88
            filename.write_text(json.dumps(receipt))
            with self.assertRaisesRegex(ValueError, "disagrees"):
                replay(home, "Pilot", "III", 1)
