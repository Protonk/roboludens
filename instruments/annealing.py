"""Follow three simultaneous games. Never send a reading back to the players."""
from collections import Counter

from experiments.press.joins import inventory


def follow(pages, beats):
    """Advance the games by a precommitted interval, even after agreement."""
    if beats < 0:
        raise ValueError("Use a nonnegative number of beats.")
    a, b, control = pages
    if len({(p.beat, p.cursor) for p in pages}) != 1:
        raise ValueError("The three clocks must start together.")
    expected = inventory(a.lines)
    if any(inventory(p.lines) != expected for p in (b, control)):
        raise ValueError("The three positions have different inventories.")
    events = [Counter() for _ in pages]
    first = {}

    def compare():
        for pair, other in (("back", b), ("maker", control)):
            if a.lines != other.lines:
                first.setdefault(pair + "_different_paper", a.beat)
            if a == other:
                first.setdefault(pair + "_same_state", a.beat)

    start = a.beat
    compare()
    for _ in range(beats):
        moves = [p.step() for p in pages]
        for counts, move in zip(events, moves):
            counts[move] += 1
        if moves[0] != moves[1]:
            first.setdefault("different_replies", [a.beat, moves[0], moves[1]])
        compare()
    if any(inventory(p.lines) != expected for p in pages):
        raise ValueError("A game lost a join.")
    return dict(start=start, stop=a.beat, first=first, events=events,
                remaining=[len(p.marks) for p in pages])
