"""Exercise the public paths without a manuscript archive or a PDF engine."""

from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

from instruments import load
from match import Match
from walk import Walk

ROOT = Path(__file__).resolve().parents[1]


def run(*args):
    return subprocess.run([sys.executable, "-B", *args], cwd=ROOT, check=True,
                          capture_output=True, text=True).stdout


class Entrances(unittest.TestCase):
    def test_controls(self):
        self.assertIn("I call", run("coin.py", "HHHT"))
        self.assertIn("Fifth face", run("receipt.py", "HHHT"))
        self.assertIn("Gambler", run("again.py"))
        self.assertIn("commitments 1", run("-m", "instruments.table"))

    def test_earlier_delivery(self):
        m = Match.open("He put the key in his pocket. She put the house in his name.",
                       "Il a mis la clef dans sa poche. Elle a mis la maison à son nom.")
        m.play_turns(5)
        self.assertEqual(Walk.from_match(m, clock="circuit"), load(ROOT/"positions/key.json"))

    def test_resistant_sentence_and_edit(self):
        src = "positions/door.json"
        page = run("-m", "instruments", src, "--beats", "60")
        self.assertEqual(page.strip(), "She left the door open. He kept the window shut.")
        self.assertIn("No pair", run("-m", "instruments", src, "--possible"))
        with TemporaryDirectory() as directory:
            edit = Path(directory)/"changed.txt"
            edit.write_text(page.replace("shut", "open"))
            other = run("-m", "instruments", src, "--edit", edit, "--beats", "16")
            self.assertIn("She left the window open.", other)

    def test_receive_in_a_second_process(self):
        with TemporaryDirectory() as directory:
            out = Path(directory)/"next.json"
            run("-m", "instruments", "positions/note.json", "--beats", "1", "-o", out)
            received = run("-m", "instruments", out, "--beats", "204", "--trace")
            direct = run("-m", "instruments", "positions/note.json", "--beats", "205")
            self.assertTrue(received.endswith(direct))
            self.assertIn("Visits since handover   271", received)

    def test_returned_positions(self):
        note = load(ROOT / "positions/note.json")
        note.play_beats(205)
        self.assertEqual(note, load(ROOT / "positions/note-271.json"))
        door = load(ROOT / "positions/door.json")
        changed = door.revise(door.text().replace("shut", "open"))
        changed.play_beats(31)
        self.assertEqual(changed, load(ROOT / "positions/door-31.json"))
        page = changed.text()
        changed.play_beats(1)
        self.assertNotEqual(page, changed.text())
