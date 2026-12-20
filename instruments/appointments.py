"""Change one opener, or one hearing. Count appointments actually kept."""
from copy import deepcopy

from instruments.stages import play


def openings(position, paragraph, plan):
    """Play twice from the same address, once with each player opening it."""
    if paragraph not in range(len(position["next"])) or not position["next"][paragraph]:
        raise ValueError("Choose an existing appointment.")
    if not plan or plan[0]["phase"] != "split":
        raise ValueError("Begin with the appointed split.")
    runs = []
    for seat in (0, 1):
        start = deepcopy(position)
        start["next"][paragraph][1] = seat
        run = play(start, plan)
        opening = next(e for e in run["log"][0]["events"] if e.get("paragraph") == paragraph)
        if (opening["action"] != "lend" or opening["seat"] != seat
                or opening["loan"]["origin"] != start["next"][paragraph][0]):
            raise ValueError("The player did not open at the appointed word.")
        runs.append(run)
    return runs


def rehear(record, stage, paragraph, change):
    """Repeat the same game, changing one delivery on an absolute stage number."""
    plan = [deepcopy(step["supplies"]) for step in record["log"]]
    index = stage - record["start"]["number"]
    if index not in range(len(plan)):
        raise ValueError("Choose a stage in this game.")
    events = record["log"][index]["events"]
    if not any(e.get("paragraph") == paragraph and len(e.get("arrivals", [])) > 1 for e in events):
        raise ValueError("No letter came back here.")
    step = plan[index]
    step["alter_echo"] = [*step.get("alter_echo", ()), [paragraph, change]]
    return play(record["start"], plan)


def kept(record):
    """A return and its next loan must agree on the word, its address and the seat."""
    pending, result = {}, {}
    for stage, step in enumerate(record["log"], record["start"]["number"]):
        for event in step["events"]:
            n = event.get("paragraph")
            if event["action"] == "return":
                place, seat = event["appointment"]
                pending[n] = stage, place, event["word"], seat
            elif event["action"] == "lend" and n in pending:
                given, place, word, seat = pending.pop(n)
                if (event["loan"]["origin"], event["word"], event["seat"]) == (place, word, seat):
                    result[given, stage, n, place, word] = seat
    return result
