"""Replay whole stages. Take readings along a book or across three books."""
from collections import Counter
from copy import deepcopy

from experiments.press.examine import information
from experiments.press.match import WORD
from experiments.ring.stages import Stages


def alternate(count):
    return [dict(phase="gang" if i % 2 else "split") for i in range(count)]


def play(start, plan):
    """Keep instructions outside the position. A later target cannot be heard early."""
    game = Stages.resume(start)
    log = []
    for supplies in plan:
        events = game.advance(**supplies)
        log.append(dict(supplies=deepcopy(supplies), events=events))
    return dict(start=deepcopy(start), log=log, end=game.record())


def replay(record):
    """Yield independent positions, including the entrance, checking every move."""
    game = Stages.resume(record["start"])
    yield game.record()
    for step in record["log"]:
        if game.advance(**step["supplies"]) != step["events"]:
            raise ValueError(f"Disagreement at stage {game.number}.")
        yield game.record()
    if game.record() != record["end"]:
        raise ValueError("The exit position disagrees with the play.")


def probe(start, plan, insert):
    """Borrow the release time from the game with the two added letters."""
    if not plan or any(p.get("insert") or p.get("hold") for p in plan):
        raise ValueError("Give the three copies a common, uninterrupted continuation.")
    finger = play(start, [dict(plan[0], insert=insert), *plan[1:]])
    until = next((e["move"]["released"]["beat"] for step in finger["log"]
                  for e in step["events"] if "released" in e.get("move", {})), None)
    hold = [insert["seat"], until]
    return dict(alone=play(start, plan), finger=finger,
                held=play(start, [dict(plan[0], hold=hold), *plan[1:]]))


def cost(events):
    counts = Counter()
    for event in events:
        counts[event["action"]] += 1
        counts["beats"] += event["beat"]-event.get("start", event["beat"])
        counts["letters"] += event.get("exposed") is not None
        counts["forgotten"] += event.get("forgotten", False)
    return dict(counts)


def impressions(record):
    return {p["number"]: ["\n\n".join(b) for b in p["books"]] for p in replay(record)}


def working(position):
    """Compare the French, both players and their obligations, ignoring serial numbers."""
    loans = deepcopy(position["loans"])
    hand = deepcopy(position["hand"])
    for item in [*loans, hand]:
        if item and item["pair"]:
            del item["pair"]["number"]
    if hand and hand["until"] is not None:
        hand["until"] -= position["clock"]["beat"]
    result = dict(french=position["french"], players=position["clock"]["players"],
                  appointments=position["next"], loans=loans, hand=hand)
    if "bookmarks" in position:
        result["bookmarks"] = position["bookmarks"]
    return result


def bits(texts, width=32):
    return information([tuple(WORD.findall(t)) for t in texts], width)


def across_time(readings, m, k, width=32):
    if k < 1:
        raise ValueError("Use a positive distance between impressions.")
    return [bits([readings[i][b] for i in (m, m+k, m+2*k)], width) for b in range(3)]
