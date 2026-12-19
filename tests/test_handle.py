from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess
import sys
import unittest

from experiments.press.handle import CRANK, Handle, copyist
from experiments.press.walk import Walk
from instruments import load
from tests.test_assault import ACCOUNTS, OTHER, PAGE

LUNA = (Path(__file__).resolve().parents[1]/"experiments/press/luna.score").read_text()


class Operation(unittest.TestCase):
    def test_give_the_controls_the_same_page(self):
        self.assertEqual(copyist(PAGE + "\n"), PAGE + "\n")
        for policy in ("original", "wrestler", "names"):
            op = Handle(PAGE, ACCOUNTS[0], policy)
            last = op.perform(CRANK)
            expected = Walk.open(PAGE, ACCOUNTS[0], policy=policy)
            expected.play(65536)
            self.assertEqual(last, expected)
            self.assertEqual(sum(last.visits), 65536)
        luna = Handle(PAGE, ACCOUNTS[0]).perform(LUNA)
        self.assertEqual(luna.visits, last.visits)

    def test_late_introduction_and_return_preserve_momentum(self):
        op = Handle(PAGE, ACCOUNTS[1])
        op.perform("play 1\npull\nintroduce\nplay 1000\npull  # second\n\n")
        self.assertEqual(op.pulls[0].names, [])
        self.assertEqual(op.pulls[1].text(), OTHER)
        current = op.game
        op.step("return 1")
        self.assertEqual(op.game.text(), PAGE)
        self.assertEqual(op.game.names, ["Louise", "Jeanne"])
        self.assertEqual(op.game.at, [0, len(current.words)-1])
        self.assertEqual(op.game.hands, [None, None])
        for field in ("bits", "turn", "midstride", "visits", "policy", "clock"):
            self.assertEqual(getattr(op.game, field), getattr(current, field))
        op.step("play 1")
        self.assertEqual(sum(op.pulls[1].visits), 1001)

    def test_stop_can_interrupt_a_question(self):
        op = Handle(PAGE, ACCOUNTS[1])
        op.step("introduce")
        for _ in range(1000):
            op.step("play 1")
            if op.game.asker is not None:
                break
        self.assertIsNotNone(op.game.asker)
        prior = op.game
        op.step("stop")
        self.assertEqual(op.game.at, prior.at)
        self.assertIsNone(op.game.asker)
        self.assertEqual(op.game.hands, [None, None])
        self.assertEqual(op.game.names, prior.names)

    def test_bad_scores(self):
        for score in ("", "pull\nplay 1", "introduce\nintroduce\npull",
                      "return 1\npull", "pull\nreturn 0\npull", "play -1\npull", "edit\npull"):
            with self.subTest(score=score), self.assertRaises(ValueError):
                Handle(PAGE, ACCOUNTS[1]).perform(score)

    def test_score_on_disk(self):
        with TemporaryDirectory() as folder:
            root = Path(folder)
            paths = [root/name for name in ("en", "fr", "score")]
            for path, text in zip(paths, (PAGE, ACCOUNTS[0], "play 2\npull\nintroduce\nplay 8\npull")):
                path.write_text(text, encoding="utf-8")
            cmd = [sys.executable, "-B", "-m", "experiments.press.handle",
                   *paths, "--save", root/"pulls", "--counts"]
            result = subprocess.run(cmd, check=True, capture_output=True, text=True)
            self.assertTrue(load(root/"pulls/1.json").midstride)
            self.assertEqual(result.stdout.strip(), load(root/"pulls/2.json").text())
            self.assertIn("10 beats", result.stderr)
