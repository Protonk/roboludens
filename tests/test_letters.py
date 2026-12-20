from collections import Counter
from copy import deepcopy
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.press.relay import VIA_GERMAN
from experiments.ring.circulate import example, examine, sitting
from experiments.ring.journey import journey, manuscript, replay
from experiments.ring.letters import Parcel, Passage, touch
from instruments.letters import paths, report


class Hands(unittest.TestCase):
    def test_give_receive_and_pass_on(self):
        words = ["finger", "rang", "catch", "finger"]
        inventory = Counter("".join(words))
        pair = Parcel(1, "er", 0, 0)
        with self.assertRaises(ValueError):
            pair.receive(words, 1, 1)
        pair.give(words, 0, 0)
        self.assertFalse(pair.gift)
        with self.assertRaises(ValueError):
            pair.give(words, 3, 0)
        with self.assertRaises(ValueError):
            pair.receive(words, 1, 0)
        words[:2] = touch(*words[:2])
        self.assertEqual(touch(*words[:2]), ("fing", "rang"))
        self.assertEqual(Counter("".join(words)+pair.letters), inventory)
        pair.receive(words, 1, 1)
        self.assertEqual(words[:2], ["fang", "ringer"])
        self.assertFalse(pair.gift)
        # The other 'er' has the right spelling and the wrong history.
        with self.assertRaises(ValueError):
            pair.give(words, 3, 1)
        pair.give(words, 1, 1)
        self.assertFalse(pair.gift)
        pair.receive(words, 2, 0)
        self.assertTrue(pair.gift)
        self.assertEqual(words[:3], ["fang", "ring", "catcher"])
        self.assertEqual(Counter("".join(words)), inventory)

    def test_change_just_the_slow_signs(self):
        lines = list(example())
        self.assertIn("fing ranger | catch", lines[1])
        self.assertIn("fing ranger | catch", lines[2])
        self.assertIn("fang ringer | catch", lines[3])
        self.assertIn("fang ring | catcher", lines[4])
        self.assertIn("fing ranger | catch", lines[-2])
        self.assertIn("fang ring | catcher", lines[-1])
        a, b = Passage(), Passage()
        a.players[0].slow = b.players[0].slow = 1
        self.assertEqual(a.leave("finger rang", 0)[0], "fang ringer")
        self.assertEqual(b.leave("finger rang", 0, early=True)[0], "fing ranger")
        self.assertEqual((a.beat, a.cursor), (b.beat, b.cursor))

    def test_reopen_between_languages(self):
        game = Passage()
        source = "Glove — stand, panel!"
        page, events = game.leave(source, 0)
        self.assertEqual(page, "Glove — sta, panel!")
        self.assertEqual(events[1]["word"], "panelnd")
        self.assertEqual([e["beat"] for e in events], [1, 2, 3])
        before = game.record()
        copy = Passage.resume(json.loads(json.dumps(before)))
        self.assertFalse(copy.parcel.gift)
        with self.assertRaises(ValueError):
            copy.leave(page, 0)
        with self.assertRaises(ValueError):
            copy.arrive("A.")
        self.assertEqual(copy.record(), before)
        self.assertEqual(copy.arrive("Été."), game.arrive("Été."))
        self.assertTrue(copy.parcel.gift)
        with self.assertRaises(ValueError):
            copy.arrive("Été.")
        self.assertEqual(copy.record(), game.record())

    def test_no_sites_costs_the_same_time(self):
        game = Passage()
        self.assertEqual(game.leave("Un.", 0), ("Un.", []))
        self.assertEqual(game.arrive("Ein."), ("Ein.", []))
        self.assertEqual(game.beat, 4)
        self.assertEqual(game.issued, 0)


class Relay(unittest.TestCase):
    def test_actual_input_and_receipts(self):
        seen = []

        def translate(text, src, dst):
            seen.append((text, src, dst))
            return "Wort."

        result = journey("glove stand panel", "fr-de", translate)
        self.assertEqual(seen, [("glove sta panel", "fr", "de")])
        self.assertEqual(manuscript(result), "Wortnd.")
        self.assertEqual(report(result)["gifts"], 1)
        self.assertEqual(paths(result)[1][-1]["language"], "de")
        self.assertEqual(replay(json.loads(json.dumps(result))), "Wortnd.")
        step = result["log"][0]["steps"][0]
        resumed = Passage.resume(step["hand"])
        self.assertEqual(resumed.arrive(step["translated"])[0], step["arrival"])
        for key in ("translated", "departure", "arrival"):
            changed = deepcopy(result)
            changed["log"][0]["steps"][0][key] += "!"
            with self.assertRaises(ValueError):
                replay(changed)
        step["events"][2]["seat"] = 0
        with self.assertRaises(ValueError):
            paths(result)
        with self.assertRaises(ValueError):
            replay(result)

    def test_a_first_delivery_alone_is_not_a_gift(self):
        result = journey("finger rang", "fr-de", lambda *args: "catch")
        self.assertEqual(report(result)["received"], 1)
        self.assertEqual(report(result)["gifts"], 0)
        self.assertEqual(manuscript(result), "catch")

    def test_repeated_endings_start_separate_histories(self):
        result = journey("finger rang\n\nfinger rang", "fr-de", lambda *args: "catch")
        chains = paths(result)
        self.assertEqual([chain[0]["letters"] for chain in chains.values()], ["er", "er"])
        self.assertEqual(report(result)["sent"], 2)
        self.assertEqual([len(chains[n]) for n in (1, 2)], [2, 4])
        self.assertEqual(report(result)["gifts"], 1)
        self.assertEqual(manuscript(result), "catch\n\ncatcher")
        empty = journey("Un.", "fr-de", lambda *args: "Ein.")
        self.assertEqual(report(empty)["gifts"], 0)

    def test_follow_the_same_pair_across_a_border_and_into_the_next_word(self):
        result = journey("glove stand panel", VIA_GERMAN, lambda *args: "Some other words.")
        visits = paths(result)[1]
        self.assertGreaterEqual(len(visits), 6)
        self.assertEqual(visits[3]["word"], visits[4]["word"])
        self.assertEqual(visits[3]["language"], visits[4]["language"])
        self.assertEqual(visits[3]["place"], visits[4]["place"])
        self.assertEqual(visits[3]["seat"], visits[4]["seat"])
        self.assertEqual([e["letters"] for e in visits], ["nd"]*len(visits))

    def test_print_three_and_replay_offline(self):
        with TemporaryDirectory() as directory:
            home = Path(directory)
            text = "glove stand panel\n\nfinger rang"
            files = sitting(home, "First", text, lambda *args: "Some other words.", str.encode)
            self.assertEqual(len(files), 3)
            for f in files:
                self.assertEqual(len(f.read_text().splitlines()), 3)
                self.assertGreater(examine(home, "First", f.stem)["gifts"], 0)
                self.assertEqual(examine(home, "First", f.stem, 1)[0]["seat"], 0)
            with self.assertRaises(FileExistsError):
                sitting(home, "First", text, None, None)
