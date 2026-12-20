"""Compare one visit to an ordinary split, then let all three games continue."""
from itertools import zip_longest

from instruments.stages import alternate, bits, play, replay, working


def visit(start, table, mode, stages, *, only=None):
    if stages < 1:
        raise ValueError("Allow at least one split.")
    plan = alternate(stages)
    plan[0] = dict(phase="triangle", mode=mode, table=table, only=only)
    return play(start, plan)


def changes(a, b):
    return [sum(x != y for x, y in zip(s, t)) for s, t in zip(a["books"], b["books"])]


def compare(ordinary, trial):
    """Report all observed differences by stage. Serial numbers stay in the replays."""
    if (ordinary["start"] != trial["start"] or not trial["log"]
            or trial["log"][0]["supplies"]["phase"] != "triangle"
            or len(ordinary["log"]) != len(trial["log"])):
        raise ValueError("Give both games the same entrance and duration.")
    book = trial["log"][0]["supplies"]["table"]["book"]
    hearings, missed, moved = [], [], []
    for event in trial["log"][0]["events"]:
        if "witness" not in event:
            continue
        n = event["paragraph"]
        witness = event["witness"]
        if witness["place"] is None:
            missed.append(n)
        else:
            hearings.append(n)
            if "destination" in witness and witness["destination"][0] != book:
                moved.append(n)
    dates = dict(players=[], french=[], working=[], clock=[])
    pages = {}
    # Run both generators through their final position checks.
    for a, b in zip_longest(replay(ordinary), replay(trial)):
        stage = a["number"]
        if a["clock"]["players"] != b["clock"]["players"]:
            dates["players"].append(stage)
        if a["french"] != b["french"]:
            dates["french"].append(stage)
        if working(a) != working(b):
            dates["working"].append(stage)
        if any(a["clock"][k] != b["clock"][k] for k in ("beat", "cursor")):
            dates["clock"].append(stage)
        pages[str(stage)] = changes(a, b)
    return dict(heard=hearings, missed=missed, moved=moved, different=dates, paragraphs=pages)


def three(ordinary, spoken, lent, width=32):
    """One reading for each book across the three continuations at the exit."""
    return [bits(["\n\n".join(game["end"]["books"][i]) for game in (ordinary, spoken, lent)],
                 width) for i in range(3)]
