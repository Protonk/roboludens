"""Count distinct plays available at the same player state and clock."""
from collections import defaultdict
from itertools import product
import json

from experiments.ring.exchange import exchange
from instruments.stages import alternate, replay, working


PAIRS = (("the", "cat"), ("left", "early"), ("in", "case"), ("any", "one"),
         ("should", "come"), ("back", "for"), ("the", "second"), ("time", "around"))


def small(pairs=PAIRS, seats=(0, 1)):
    """Exhaust the two-sign game. Count the changes of order alone."""
    if not pairs or any(len(p) != 2 for p in pairs) or not seats or set(seats)-{0, 1}:
        raise ValueError("Give word pairs and a repeating schedule of seats.")
    choices = [set((tuple(p), tuple(reversed(p)))) for p in pairs]
    plays = defaultdict(set)
    states = set()
    for signs in product((-1, 1), repeat=2):
        for page in product(*choices):
            states.add((signs, page))
    starts = states.copy()
    traces = {s: (s[0], ()) for s in states}
    for n in range(len(pairs)):
        seat = seats[n % len(seats)]
        following = {}
        for hands, page in states:
            start, trace = traces[hands, page]
            pair = list(page[n])
            new = list(hands)
            new[seat], moved = exchange(pair, 0, 1, hands[seat])
            key = tuple(new), page[:n]+(tuple(pair),)+page[n+1:]
            following[key] = start, trace+(moved,)
        if following.keys() != starts:
            raise ValueError("The exchange lost a position.")
        traces = following
    for start, trace in traces.values():
        plays[start].add(trace)
    return dict(positions=len(states), hands=len(plays), minimum=min(map(len, plays.values())),
                maximum=max(map(len, plays.values())))


def schedule(count, *, carry=False, order=None, echo=False):
    """Start with a split. A return can exchange signs or pass the next offer too."""
    plan = alternate(count)
    for step in plan:
        if step["phase"] == "split":
            step["carry"] = carry
            if echo:
                step["echo"] = True
        else:
            step["order"] = order
    return plan


def matched(positions):
    """Only the books may differ. Ignore serial numbers that cannot affect a move."""
    groups = defaultdict(list)
    for name, p in positions.items():
        clock = p["clock"]
        key = [p["source"], p["tape"], p["number"], clock["beat"], clock["cursor"], working(p)]
        groups[json.dumps(key, sort_keys=True)].append(name)
    return list(groups.values())


def performance(events):
    """What the two players did on one split, without reading the resulting pages."""
    votes, heard, french, moves = [], [], [], []
    for e in events:
        if e["action"] != "lend":
            continue
        n, seat = e["paragraph"], e["seat"]
        a, b, move = e["proposal"], e["reply"], e["move"]
        votes.append((n, seat, a["yes"], b["yes"]))
        heard.append((n, a["heard"], b["heard"]))
        french.append((n, e["loan"]["origin"], e["loan"]["pair"]["place"]))
        turned = tuple(r["book"] for r in move.get("carried", ()) if r["reversed"] and r["distinct"])
        moves.append((n, tuple(move["starts"]), move["width"], move["direction"], turned))
    return dict(votes=tuple(votes), heard=tuple(heard), french=tuple(french), moves=tuple(moves))


def counts(records, horizon):
    """A lower bound within each family of observed openings at this horizon."""
    if not records or horizon < 1 or any(len(r["log"]) < horizon for r in records.values()):
        raise ValueError("Choose a positive interval covered by all the games.")
    plans = [tuple(s["supplies"] for s in r["log"][:horizon]) for r in records.values()]
    if not all(plan == plans[0] for plan in plans):
        raise ValueError("Apply the same schedule to all copies.")
    starts = {name: r["start"] for name, r in records.items()}
    result = []
    for names in matched(starts):
        paths = [[performance(s["events"]) for s in records[name]["log"][:horizon]
                  if s["supplies"]["phase"] != "gang"] for name in names]
        variants = {}
        for field in performance([]):
            variants[field] = len({tuple(step[field] for step in path) for path in paths})
        books = {tuple(tuple(b) for b in starts[name]["books"]) for name in names}
        result.append(dict(names=names, books=len(books), **variants))
    return result


def rolling(records, horizon):
    """Regroup at every stage exit. Do not discard singletons or identical books."""
    lengths = {len(r["log"]) for r in records.values()}
    if len(lengths) != 1 or horizon < 1 or horizon > min(lengths):
        raise ValueError("Use equal runs and a window that fits.")
    positions = {name: replay(r) for name, r in records.items()}
    for offset in range(min(lengths)+1):
        starts = {name: next(history) for name, history in positions.items()}
        if offset+horizon <= min(lengths):
            cut = {name: dict(start=starts[name], log=r["log"][offset:offset+horizon])
                   for name, r in records.items()}
            yield counts(cut, horizon)
    # Verify the exit positions as well as the events.
    for history in positions.values():
        next(history, None)


if __name__ == "__main__":
    print(small())
