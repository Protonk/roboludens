"""Call the fifth face. The dealer accepts any four Hs and Ts."""

import argparse
from dataclasses import dataclass
from itertools import product

from experiments.table.first import echo
from experiments.reflection.reflection import Setup
from experiments.table.table import Deal, HIGH, LOW, Line, Table, Wager


# One-based TABANRNG decision numbers. H is 1 (B), T is 0 (A).
START = 46_973
LENGTH = 20


@dataclass(frozen=True)
class Sight:
    lost: bool          # The Double's last result
    reply: Line         # The Gambler's last line


def call(sight):
    left, right = sight.reply.knobs
    heads = left == "-"
    if not sight.lost and not (left != right and sight.reply.reading == HIGH):
        heads = not heads
    return "H" if heads else "T"


def play(four, opposite=True):
    """Play the four named faces in order. Use local ordinals for the dates."""
    if len(four) != 4 or any(c not in "HT" for c in four):
        raise ValueError("Give exactly four faces using H and T.")
    deals = tuple(Deal(i, "B" if c == "H" else "A") for i, c in enumerate(four, 1))
    table = Table(deals).play("Double", Wager("++", LOW))
    for _ in range(3):
        view = table.view()
        mirror = opposite and view.player == "Gambler"
        seat = Setup(read="common", knobs=mirror)
        wager = echo(seat.local(view))
        table = table.play(view.player, seat.translate(wager))
    return table


def sight(table):
    view = table.view()
    return Sight(view.mine[-1].reading == HIGH, view.tape[-1])


def show(four):
    table = play(four)
    for face, line in zip(four, table.tape):
        print(f"  {face}   {line.player:<8}   {line.knobs}   {line.reading}")
    print(f"\n  {four}   I call {call(sight(table))}.")


def wager():
    print(f"TABANRNG   Decisions {START:,} through {START + LENGTH - 1:,}\n")
    print("Four   Same hands   Opposite hands")
    for faces in product("HT", repeat=4):
        four = "".join(faces)
        same = call(sight(play(four, opposite=False)))
        other = call(sight(play(four)))
        print(f"{four}        {same}              {other}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("four", nargs="?", type=str.upper, help="four faces, e.g. THHT")
    args = parser.parse_args()
    if args.four is None:
        wager()
    else:
        try:
            show(args.four)
        except ValueError as error:
            parser.error(str(error))


if __name__ == "__main__":
    main()
