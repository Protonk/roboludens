import json
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest

from instruments import branch, dumps, load, loads, save
from match import Match
from walk import Walk

ROOT = Path(__file__).resolve().parents[1]
PLACES = ROOT / "positions"


class Delivery(unittest.TestCase):
    def test_marginal_instruction(self):
        inherited = load(PLACES / "key.json")
        empty = branch(inherited, forget=["hands"])
        self.assertEqual(empty.at, inherited.at)
        self.assertEqual(empty.turn, inherited.turn)
        self.assertEqual(empty.left_to_walk, [0, 0])
        inherited.play_beats(1)
        empty.play_beats(1)
        self.assertNotEqual(inherited.text(), empty.text())
        self.assertEqual(empty.bits, inherited.bits)

    def test_note_and_reset(self):
        original = load(PLACES / "note.json")
        m = Match.open("We left a note on the door. They left a flower on the grave.",
                       "Nous avons laissé un mot sur la porte. Ils ont laissé une fleur sur la tombe.")
        m.play_turns(5)
        check = Walk.from_match(m, clock="circuit")
        check.play_beats(66)
        self.assertEqual(original, check)
        other = branch(original, forget=["bits"])
        for beat in range(67, 272):
            self.assertNotEqual(original.bits, other.bits)
            self.assertEqual(dumps(original, omit=["bits"]), dumps(other, omit=["bits"]))
            original.play_beats(1)
            other.play_beats(1)
        self.assertEqual(original, other)

    def test_question_survives_edit_and_trip(self):
        w = load(PLACES / "bell.json")
        changed = branch(w, text="Listen. " + w.text())
        self.assertEqual(changed.delay, 4)
        self.assertEqual(changed.hands[0][0], w.hands[0][0]+1)
        self.assertEqual(changed.visits, w.visits)
        for _ in range(4):
            changed = loads(dumps(changed))
            changed.play_beats(1)
        self.assertIsNone(changed.asker)
        self.assertEqual(w.delay, 4)

    def test_partial_delivery_contains_only_requested_fields(self):
        w = load(PLACES / "bell.json")
        parcel = dumps(w, omit=["bits","hands","question","time","places","french"])
        self.assertEqual(set(json.loads(parcel)), {"format","rules","clock","words","gaps"})
        self.assertEqual(loads(parcel), Walk.open(w.text()))
        self.assertIsNone(branch(w, forget=["question"]).asker)

    def test_both_engines_and_a_split_stride(self):
        m = Match.open("A song for you and a house for me.")
        m.play_turns(1)
        self.assertEqual(m, loads(dumps(m)))
        self.assertIsNone(branch(m, forget=["hands"]).offer)
        w = Walk.from_match(m)
        w.play_beats(1)
        self.assertTrue(w.midstride)
        other = loads(dumps(w))
        w.play_beats(80)
        other.play_beats(80)
        self.assertEqual(other, w)

    def test_invalid_deliveries_and_overwrite(self):
        w = load(PLACES / "key.json")
        for edit in ({"format": "v2"}, {"bits": [1,0]}, {"hands": [[0,100],None]},
                     {"visits": [-1,2]}, {"machine":"A"}, {"clock":"bad"},
                     {"cues":[]}, {"turn":-1}, {"at":[True,0]}):
            data = json.loads(dumps(w))
            data.update(edit)
            with self.assertRaises(ValueError):
                loads(json.dumps(data))
        with TemporaryDirectory() as d:
            path = Path(d)/"arrival.json"
            save(w, path)
            with self.assertRaises(FileExistsError):
                save(w, path)

    def test_command(self):
        with TemporaryDirectory() as d:
            path = Path(d)/"arrival.json"
            cmd = [sys.executable, "-B", "-m", "instruments", "positions/key.json",
                   "--beats", "1", "--omit", "bits", "-o", str(path)]
            run = subprocess.run(cmd, cwd=ROOT, check=True, capture_output=True, text=True)
            self.assertEqual(run.stdout.strip(), load(path).text())
            self.assertNotIn("bits",json.loads(path.read_text()))
