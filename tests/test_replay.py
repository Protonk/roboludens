from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

from replay import EXPERIMENTS, KICKOFF, ROOT, git, material, present


class Replay(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.place = Path(folder.name) / "reading"

    def test_first_table_has_no_later_objects(self):
        place = self.place
        present(place, 2, new=True)
        self.assertEqual(git(place, "remote"), b"")
        self.assertEqual(git(place, "tag", "--sort=refname"), b"record/01\nrecord/02\n")
        self.assertEqual(git(place, "rev-parse", "HEAD:Robo-Ludens.md").strip(), KICKOFF.encode())
        self.assertEqual((place / "first.py").read_bytes(),
                         git(ROOT, "show", EXPERIMENTS + ":first.py"))
        objects = git(place, "cat-file", "--batch-all-objects", "--batch-check")
        for name in ("reflection.py", "again.py", "record/03-kleist.md", "NOTES.md"):
            self.assertFalse((place / Path(name).name).exists())
            raw = material(name) if name.endswith(".py") else (ROOT / name).read_bytes()
            self.assertNotIn(git(ROOT, "hash-object", "--stdin", data=raw).strip(), objects)
        subprocess.run([sys.executable, "-B", "-m", "unittest"], cwd=place,
                       check=True, capture_output=True)

    def test_reveal_leaves_work_and_index_alone(self):
        place = self.place
        present(place, 6, new=True)
        self.assertFalse((place / "07-interruption.md").exists())
        (place / "response").write_text("First thought.\n")
        git(place, "add", "response")
        git(place, "-c", "user.name=Test", "-c", "user.email=test@localhost",
            "commit", "-m", "An independent continuation")
        (place / "response").write_text("Second thought.\n")
        git(place, "add", "response")
        (place / "response").write_text("Third thought.\n")
        head = git(place, "rev-parse", "HEAD")
        present(place, 7)
        self.assertEqual(git(place, "rev-parse", "HEAD"), head)
        self.assertEqual(git(place, "show", ":response"), b"Second thought.\n")
        self.assertEqual((place / "response").read_text(), "Third thought.\n")
        self.assertFalse((place / "07-interruption.md").exists())
        self.assertIn(b"obliviation", git(place, "show", "record/07:07-interruption.md"))
        self.assertNotIn(b"08-answer", git(place, "ls-tree", "--name-only", "record/07"))
        self.assertEqual(git(place, "merge-base", "work", "record/07"),
                         git(place, "rev-parse", "record/06"))

    def test_resume_either_branch(self):
        place = self.place
        present(place, 5, new=True)
        present(place, 12)
        git(place, "switch", "-c", "another", "record/12")
        self.assertTrue((place / "12-bogoras.md").exists())
        subprocess.run([sys.executable, "-B", "-m", "unittest"], cwd=place,
                       check=True, capture_output=True)
        git(place, "switch", "work")
        self.assertTrue((place / "reflection.py").exists())
        self.assertFalse((place / "again.py").exists())

    def test_wager_before_the_strip(self):
        place = self.place
        present(place, 14, new=True)
        self.assertEqual((place / "13-invitation.md").read_bytes(),
                         git(ROOT, "show", "ec338cc:Robo-Ludens.md"))
        objects = git(place, "cat-file", "--batch-all-objects", "--batch-check")
        for name in ("receipt.py", "test_coin.py", "record/15-strip.md"):
            raw = material(name) if name.endswith(".py") else (ROOT / name).read_bytes()
            self.assertNotIn(git(ROOT, "hash-object", "--stdin", data=raw).strip(), objects)
        wager = subprocess.run([sys.executable, "-B", "coin.py", "THHT"], cwd=place,
                               check=True, capture_output=True)
        self.assertIn(b"I call T.", wager.stdout)
        present(place, 15)
        git(place, "switch", "-c", "turn", "record/15")
        subprocess.run([sys.executable, "-B", "-m", "unittest"], cwd=place,
                       check=True, capture_output=True)

    def test_never_overwrite_or_pretend_to_unreveal(self):
        place = self.place
        present(place, 3, new=True)
        with self.assertRaises(FileExistsError):
            present(place, 1, new=True)
        with self.assertRaises(ValueError):
            present(place, 2)
        self.assertTrue((place / "03-kleist.md").exists())
