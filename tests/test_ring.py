from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.joins import inventory
from experiments.ring.__main__ import DEMO, main
from experiments.ring.game import Game, window
from experiments.ring.player import Player, Readout, SIZE, bit, dot, hear, tick, trace
from instruments.ring import probe, run


PAGE = DEMO


class Ring(unittest.TestCase):
    def test_parallel_vote_for_every_input_and_state(self):
        for state in range(256):
            for byte in range(256):
                expected = 0
                for i in range(8):
                    vote = bit(state, (i-1) % 8) + bit(byte, i) + bit(byte, (i+1) % 8)
                    if vote > 0:
                        expected |= 1 << i
                self.assertEqual(tick(state, byte), expected)

    def test_direction_and_utf8(self):
        self.assertEqual(list(trace("of their")), [256, 16, 4, 2, 2, 1, 1, 1, 1])
        self.assertEqual(list(trace("in")), [256, 64, 8])
        self.assertEqual(list(trace("ni")), [256, 16, 4])
        self.assertEqual(list(trace("d’")), [256, 16, 1])
        self.assertEqual(list(trace("d'")), [256, 16, 8])
        self.assertEqual(list(trace("U"*8)), [256]*9)
        self.assertEqual(hear(83, "U"*8), 83)

    def test_separate_memories_and_a_slow_vote(self):
        a, b = Player(), Player()
        turn = a.listen("U after", proposing=True)
        self.assertEqual(turn.forecast, 0)
        self.assertEqual(a.slow, -1)
        a.fast = 16
        a.observe(True)
        self.assertEqual((a.fast, a.slow), (16, 1))
        a.readout.learn(a.features(), 1)
        self.assertEqual(b, Player())
        self.assertEqual(a.listen("is", proposing=False).forecast, 0)

    def test_early_action_can_leave_the_tail_unheard(self):
        a, b = Player(), Player()
        x = a.listen("different", proposing=True)
        self.assertLess(x.heard, len("different"))
        self.assertEqual(b.listen("different"[:x.heard], proposing=True), x)
        self.assertEqual(a, b)
        self.assertEqual(Player().listen("different", proposing=True, wait=True).heard, 9)
        with self.assertRaises(ValueError):
            a.listen("", proposing=True)

    def test_recursive_fit_against_the_batch_normal_equations(self):
        reader = Readout()
        gram = [[int(i == j) for j in range(SIZE)] for i in range(SIZE)]
        rhs = [0]*SIZE
        for i in range(40):
            x = Player((73*i) % 256, (-1)**i).features()
            y = 1 if i % 3 else -1
            reader.learn(x, y)
            for j, v in enumerate(x):
                rhs[j] += v*y
                for k, w in enumerate(x):
                    gram[j][k] += v*w
            self.assertEqual(rhs, reader.rhs)
            self.assertGreater(reader.det, 0)
            for j, row in enumerate(reader.adj):
                for k, column in enumerate(gram):
                    self.assertEqual(dot(row, column), reader.det if j == k else 0)
        reader = Readout()
        reader.learn(x, 1)
        self.assertEqual(reader.predict(x), 1)
        reader.learn(x, -1)
        self.assertEqual(reader.predict(x), 0)
        reader.learn(x, -1)
        self.assertEqual(reader.predict(x), -1)


class Encounter(unittest.TestCase):
    def test_opposite_windows_respect_cuts_and_unicode(self):
        line = ["a ", "près ", "de ", "l’autre ", "main ", "ici"]
        cuts = [(0, 1), (0, 3), (0, 5)]
        self.assertEqual(window(line, cuts, 0, 100), "près de ")
        self.assertEqual(window(line, cuts, 1, 100), " niam ertua’l")
        self.assertEqual(window(line, cuts, 1, 3), "a’l")
        self.assertEqual(window(line, cuts, 0, 3), "de ")
        self.assertEqual(window(line, cuts, 0, 3, before_space=True), "de")
        with self.assertRaises(ValueError):
            Game.open(PAGE, width=0)

    def test_the_final_space_always_declines_a_reply(self):
        for h in range(256):
            for s in (-1, 1):
                self.assertFalse(Player(h, s).listen(" ", proposing=False).yes)

    def test_answers_train_only_the_proposer_and_only_after_delivery(self):
        game = Game.open(PAGE)
        counts = [0, 0]
        for _ in range(128):
            old = [p.slow for p in game.players]
            turn = game.step()
            if turn.reply is None:
                if turn.proposal:
                    self.assertEqual(game.players[turn.seat].slow, old[turn.seat])
            else:
                counts[turn.seat] += 1
                p = game.players[turn.seat]
                if counts[turn.seat] == 1:
                    self.assertEqual(turn.proposal.forecast, 0)
                    self.assertEqual(p.readout.rhs[-2], old[turn.seat]*(1 if turn.reply.yes else -1))
            for i, p in enumerate(game.players):
                self.assertEqual(p.readout.det == 1, counts[i] == 0)
        self.assertGreater(min(counts), 0)

    def test_save_between_beats_and_keep_every_join(self):
        game = Game.open(PAGE)
        before = inventory(game.page.lines)
        game.play(10)
        middle = json.loads(json.dumps(game.record()))
        copy = Game.resume(middle)
        turns = []
        copy.play(118, observe=turns.append)
        self.assertEqual(Game.open(PAGE).play(128), copy)
        self.assertEqual(game.record(), middle)
        self.assertEqual(inventory(copy.page.lines), before)
        self.assertNotEqual(copy.page.paper(), [PAGE])
        self.assertEqual({t.result for t in turns}, {"exchange", "stand", "decline", "release"})
        self.assertEqual(copy.page.beat, 128)
        middle["players"][1]["fast"] = 256
        with self.assertRaises(ValueError):
            Game.resume(middle)

    def test_same_clock_in_all_three_interventions(self):
        turns = []
        full = Game.open(PAGE).play(128)
        held = Game.open(PAGE).play(128, hold=True)
        fixed = Game.open(PAGE).play(128, learn=False)
        waited = Game.open(PAGE).play(128, wait=True, observe=turns.append)
        self.assertTrue(all(p.slow == -1 for p in held.players))
        self.assertTrue(all(p.readout == Readout() for p in fixed.players))
        for t in turns:
            for decision, n in zip((t.proposal, t.reply), t.limits):
                self.assertEqual(decision.heard, n)
        for game in (held, fixed, waited):
            self.assertEqual(game.page.cursor, full.page.cursor)
            self.assertNotEqual(game, full)
        self.assertEqual(Game.open("Once only.").step().result, "no cut")


class Replay(unittest.TestCase):
    def test_visible_agreement_can_be_broken_by_the_readout_alone(self):
        original = Game.open(PAGE)
        result = probe(original, 1, 1, 128)
        self.assertEqual(result["restored"], 9)
        self.assertEqual(result["only_readouts_differ"], 10)
        self.assertEqual(result["different_action"], (53, "exchange", "stand"))
        self.assertEqual(result["different_paper"], 53)
        self.assertEqual(original, Game.open(PAGE))
        self.assertEqual(probe(original, 1, 1, 8), {})
        self.assertEqual(probe(original, 1, 1, 128, hold=True), {})
        self.assertEqual(probe(original, 1, 1, 128, learn=False)["same_state"], 10)
        self.assertEqual(probe(original, 1, 1, 128, skip_fit=10)["same_state"], 10)
        self.assertEqual(probe(original, 1, 1, 128, skip_fit=11)["different_paper"], 53)

    def test_score_against_always_accept_on_the_same_offers(self):
        report = run(Game.open(PAGE), 128)
        self.assertEqual(report["scored"], 19)
        self.assertEqual(report["always_yes"], 9)
        self.assertEqual(report["right"], 9)
        self.assertEqual(run(Game.open(PAGE), 128, learn=False)["scored"], 0)

    def test_cli_resumes_separately_from_the_printed_words(self):
        with TemporaryDirectory() as folder:
            home = Path(folder)
            state = str(home / "turn.json")
            text = home / "input.txt"
            text.write_text(PAGE)
            with redirect_stdout(StringIO()), redirect_stderr(StringIO()) as err:
                main(["--text", str(text), "--save", state, "--beats", "10", "--watch"])
                self.assertEqual(json.loads(err.getvalue())["stop"], 10)
            with redirect_stdout(StringIO()) as out:
                main(["--resume", state, "--beats", "118"])
            self.assertEqual(out.getvalue(), Game.open(PAGE).play(128).page.paper()[0]+"\n")
            with redirect_stdout(StringIO()) as out:
                main(["--probe", "Gambler", "1"])
            self.assertEqual(json.loads(out.getvalue())["different_paper"], 53)

    def test_three_blind_pages_leave_the_receipt_and_its_balance_alone(self):
        with TemporaryDirectory() as folder:
            home = Path(folder)
            ledger = home / ".press/quotations/Pilot/II"
            ledger.mkdir(parents=True)
            receipt = json.dumps({"remaining": 99, "page": Game.open(PAGE).page.record()})
            (ledger/"001.json").write_text(receipt)
            args = ["--receipt", "Pilot", "II", "001", "--print", "Trial"]
            with redirect_stdout(StringIO()) as out:
                main(args, home=home, compositor=str.encode)
            self.assertEqual(len(out.getvalue().splitlines()), 3)
            vault = home / ".press/ring/Trial"
            key = json.loads((vault/"deal.json").read_text())
            self.assertEqual(set(key["covers"].values()), {"play", "hold", "fixed"})
            for cover, name in key["covers"].items():
                game = Game.resume(json.loads((vault/(name+".json")).read_text()))
                printed = home / "output/pdf/Ring/Trial" / (cover+".pdf")
                self.assertEqual(printed.read_text(), game.page.paper()[0])
                self.assertEqual(game.page.beat, 128)
            with self.assertRaises(SystemExit), redirect_stderr(StringIO()):
                main(args, home=home, compositor=str.encode)
            self.assertEqual(list(ledger.iterdir()), [ledger/"001.json"])
            self.assertEqual((ledger/"001.json").read_text(), receipt)
