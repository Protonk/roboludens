from collections import Counter
from copy import deepcopy
import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from experiments.ring.circulate import sitting as circulate
from experiments.ring.player import Player, Readout
from experiments.ring.rehearse import entrance, sitting
from experiments.ring.stages import Stages
from instruments.stages import across_time, alternate, bits, cost, impressions, play, probe, replay, working


LINE = "La vertu du catch, c'est d'être un spectacle excessif."
BOOKS = ["The cat fell into the ring.", "The cat went into the match.", "A cat fell on its back."]
INSERT = dict(seat=0, book=0, paragraph=0, place=1, letters="ch")


def start(*extra, **kw):
    french = "\n\n".join([LINE, *extra])
    books = ["\n\n".join([b]*(1+len(extra))) for b in BOOKS]
    return Stages(french, books, **kw)


def saved(data):
    return json.loads(json.dumps(data))


class Forgetting(unittest.TestCase):
    def test_remove_in_any_order_against_refitting_including_identical_answers(self):
        rows = [(Player(i*17 % 256, (-1)**i).features(), 1 if i % 3 else -1) for i in range(27)]
        rows.extend([rows[2], rows[2], (rows[2][0], -1)])
        fit = Readout()
        for x, y in rows:
            fit.learn(x, y)
        while rows:
            fit.forget(*rows.pop(13 % len(rows)))
            fresh = Readout()
            for x, y in rows:
                fresh.learn(x, y)
            self.assertEqual(fit, fresh)
        with self.assertRaises(ValueError):
            fit.forget(x, y)
        self.assertEqual(fit, Readout())

    def test_restitution_appoints_the_word_that_just_gave(self):
        g = start()
        first, = g.advance("split")
        self.assertEqual((first["word"], first["received"]), ("catch", "estch"))
        self.assertEqual(g.french, [LINE.replace("catch, c'est", "cat, c'estch")])
        self.assertNotEqual(g.clock.players[0].readout, Readout())
        position = g.record()
        retained = Stages.resume(saved(position))
        retained.advance("gang", forget=False)
        before = [(p.fast, p.slow) for p in g.clock.players]
        delivery, = g.advance("gang")
        self.assertEqual((delivery["hits"], delivery["pair"]["deliveries"]), ([0], 2))
        self.assertEqual(delivery["pair"]["number"], first["loan"]["pair"]["number"])
        self.assertEqual(g.french, [LINE])
        self.assertEqual(g.books, position["books"])
        self.assertEqual(g.next, [[5, 1]])
        self.assertEqual(before, [(p.fast, p.slow) for p in g.clock.players])
        self.assertEqual(g.clock.players[0].readout, Readout())
        self.assertEqual(retained.clock.record()["players"], position["clock"]["players"])
        self.assertEqual(retained.clock.beat, g.clock.beat)
        self.assertEqual(g.advance("gang")[0]["action"], "clear")
        other = Stages.resume(g.record())
        self.assertEqual(g.advance("split")[0]["word"], "est")
        self.assertNotEqual(other.advance("split", skip_appointment=[0])[0]["word"], "est")

    def test_one_letter_is_insufficient_and_a_later_return_is_paid_once(self):
        g = start()
        g.advance("split")
        fit = deepcopy(g.clock.players[0].readout)
        event, = g.advance("gang", witnesses=[1, 1, 1])
        self.assertEqual((event["action"], event["exposed"]), ("wait", "c"))
        self.assertEqual(g.clock.players[0].readout, fit)
        other = Stages.resume(saved(g.record()))
        self.assertEqual(other.advance("split")[0]["action"], "outstanding")
        event, = other.advance("gang", witnesses=[])
        self.assertEqual((event["action"], event["exposed"]), ("return", "h"))
        self.assertEqual(other.clock.players[0].readout, Readout())
        self.assertEqual(other.french, [LINE])
        self.assertEqual(g.advance("gang")[0]["exposed"], None)

    def test_books_can_keep_an_answer_that_neither_reader_keeps(self):
        origin = start("Un.", "somme rue.").record()
        plan = alternate(2)
        learned = play(origin, plan)
        plan[0]["skip_fit"] = [0]
        withheld = play(origin, plan)
        a, b = learned["end"], withheld["end"]
        self.assertEqual([k for k in a if a[k] != b[k]], ["books"])
        self.assertEqual(working(a), working(b))
        changed = deepcopy(a)
        changed["loans"][2]["pair"]["number"] += 1
        self.assertEqual(working(a), working(changed))
        changed["loans"][2]["exposed"] -= 1
        self.assertNotEqual(working(a), working(changed))
        self.assertNotEqual(learned["log"][0]["events"][2]["move"],
                            withheld["log"][0]["events"][2]["move"])
        self.assertIsNone(a["loans"][0])
        self.assertIsNotNone(a["loans"][2])
        self.assertEqual(cost(learned["log"][1]["events"])["forgotten"], 1)
        self.assertEqual(cost(withheld["log"][1]["events"])["forgotten"], 0)


class Continuations(unittest.TestCase):
    def test_an_english_question_only_at_one_entrance(self):
        here = start().record()
        regular = play(here, alternate(3))
        plan = alternate(3)
        plan[1]["target"] = "No."
        once = play(here, plan)
        self.assertEqual(regular["log"][0], once["log"][0])
        self.assertEqual(once["log"][1]["events"][0]["question"], "No")
        self.assertEqual(regular["log"][1]["events"][0]["question"], "ch")
        self.assertEqual(once["log"][2]["events"][0]["action"], "outstanding")
        self.assertEqual(regular["log"][2]["events"][0]["action"], "lend")
        self.assertNotIn("No.", json.dumps(once["end"]))
        self.assertEqual(Stages.resume(once["end"]).advance("gang")[0]["question"], "ch")

    def test_same_hand_same_time_with_and_without_the_letters(self):
        g = start("somme rue.")
        here = g.record()
        games = probe(here, alternate(6), INSERT)
        self.assertEqual(here, g.record())
        self.assertEqual(games["held"]["log"][0]["supplies"]["hold"], [0, 4])
        initial = Counter("".join(g.texts()))
        for name, record in games.items():
            states = list(replay(saved(record)))
            first = record["log"][0]["events"]
            self.assertEqual(cost(first).get("occupied", 0), int(name != "alone"))
            self.assertIsNone(states[1]["hand"])
            for p in states[1:]:
                extra = Counter("ch" if name == "finger" else "")
                self.assertEqual(Counter("".join(Stages.resume(p).texts())), initial + extra)
        events = games["finger"]["log"][0]["events"]
        self.assertEqual(events[0]["word"], "catch")
        receipt = events[-1]["move"]["released"]
        self.assertEqual(receipt["beat"], 4)
        self.assertEqual(receipt["pair"]["deliveries"], 2)
        self.assertEqual(receipt["pair"]["number"], events[0]["hand"]["pair"]["number"])

    def test_an_unreleased_hand_stays_occupied_on_both_copies(self):
        games = probe(start().record(), alternate(4), INSERT)
        for name in ("finger", "held"):
            g = Stages.resume(saved(games[name]["end"]))
            self.assertEqual(g.hand.seat, 0)
            self.assertEqual(g.advance("split")[0]["action"], "occupied")
            with self.assertRaises(ValueError):
                g.advance("split", insert=INSERT)
        self.assertEqual(games["held"]["log"][0]["supplies"]["hold"], [0, None])

    def test_the_word_can_change_books_before_the_recipient_passes_it_on(self):
        g = start()
        events = g.advance("split", insert=dict(INSERT, seat=1, place=2))
        self.assertEqual(events[0]["hand"]["book"], 0)
        self.assertFalse(events[1]["proposal"]["yes"])
        self.assertEqual(g.hand.book, 2)
        self.assertEqual(g.hand.pair.deliveries, 1)
        self.assertEqual(Stages.resume(saved(g.record())).record(), g.record())
        missing = g.record()
        missing["books"][2][0] = BOOKS[2]
        with self.assertRaises(ValueError):
            Stages.resume(missing)

    def test_replay_at_every_entrance_and_inventory_on_a_different_clock(self):
        g = start("Une autre chose.", "Un.", "Ouvre la porte.", tape="TTHH")
        start_at = g.record()
        record = saved(play(start_at, alternate(13)))
        for n, p in enumerate(replay(record)):
            self.assertEqual(p["number"], n)
            self.assertEqual(p, Stages.resume(saved(p)).record())
            # With forgetting enabled only the outstanding loans can contribute.
            refit = [Readout(), Readout()]
            for loan in p["loans"]:
                if loan:
                    seat = 1-loan["pair"]["giver"]
                    refit[seat].learn(loan["features"], loan["reply"])
            self.assertEqual(refit, [player.readout for player in Stages.resume(p).clock.players])
            for i in range(len(p["french"])):
                self.assertEqual(Counter(p["french"][i]), Counter(p["source"][i]))
                self.assertEqual(Counter("".join(b[i] for b in p["books"])),
                                 Counter("".join(b[i] for b in start_at["books"])))
            if n < len(record["log"]):
                self.assertEqual(Stages.resume(p).advance(**record["log"][n]["supplies"]),
                                 record["log"][n]["events"])
        texts = impressions(record)
        self.assertEqual(across_time(texts, 1, 2, 2)[0], bits([texts[i][0] for i in (1, 3, 5)], 2))
        self.assertEqual(across_time(texts, 1, 2), [None]*3)
        repeated = {i: texts[1] for i in (1, 2, 3)}
        self.assertEqual(across_time(repeated, 1, 1, 1), [0]*3)
        record["log"][0]["events"][0]["word"] = "altered"
        with self.assertRaises(ValueError):
            list(replay(record))

    def test_reject_a_missing_pair_and_bad_receipts(self):
        g = start()
        g.advance("split")
        for key, value in [("french", [LINE]), ("next", [[5, 1]]), ("loans", [None])]:
            with self.assertRaises(ValueError):
                Stages.resume(dict(g.record(), **{key: value}))
        with self.assertRaises(ValueError):
            g.advance("gang", target="Too.\n\nMany.")
        with self.assertRaises(ValueError):
            g.advance("gang", witnesses=[3])

    def test_start_from_saved_journeys_and_keep_the_deal_separate(self):
        with TemporaryDirectory() as folder:
            home = Path(folder)
            circulate(home, "One", LINE, lambda *args: BOOKS[1], str.encode)
            record = play(entrance(home, "One"), alternate(4))
            files = sitting(home, "Two", record, str.encode)
            self.assertEqual(len(files), 3)
            self.assertEqual([p.read_text() for p in files], [BOOKS[1]]*3)
            vault = home/".press"/"stages"/"Two"
            self.assertEqual(json.loads((vault/"play.json").read_text()), record)
            self.assertIsNone(json.loads((vault/"deal.json").read_text())["bits32"])
            with self.assertRaises(FileExistsError):
                sitting(home, "Two", record, str.encode)
