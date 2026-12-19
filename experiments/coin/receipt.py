"""Turn over the strip and settle the calls in coin.py."""

import argparse
from collections import Counter, defaultdict
from fractions import Fraction

from experiments.coin.coin import LENGTH, START, call, play, sight
from experiments.table.table import FEE


def bounds(n, bits):
    """Enclose 2**bits times atanh(1/n) by summing odd powers."""
    power = (1 << bits) // n
    low, k = 0, 1
    while power:
        low += power // k
        k += 2
        power //= n * n
    # Each included term loses less than one. The omitted tail is under two.
    return low, low + k // 2 + 2


def tosses(count=65_536, bits=16_384):
    """TABANRNG decisions from launch, using two fixed precision bounds."""
    # log2(3/2) = atanh(1/5) / atanh(1/3), enclosed by a/d and b/c.
    a, b = bounds(5, bits)
    c, d = bounds(3, bits)
    x, y = a, d - a
    u, v = b, c - b
    for _ in range(count):
        # Follow a cut only when both bounds take the same branch.
        if x >= y:
            x -= y
            u -= v
            yield "H"
        elif u < v:
            y -= x
            v -= u
            yield "T"
        else:
            raise ArithmeticError("Bounds straddle a decision. Increase bits.")


def windows(strip):
    """Sixteen overlapping openings, each with its real successor."""
    return [(strip[i:i+4], strip[i+4]) for i in range(16)]


def candidates(tape):
    for i in range(len(tape) - LENGTH + 1):
        if tape[i:i+4] != tape[i+16:i+20]:
            continue
        deals = windows(tape[i:i+LENGTH])
        if len(dict(deals)) == 16:
            yield i + 1, sum(four[0] != fifth for four, fifth in deals)


def ceiling(rows):
    """Best possible number correct for a fixed answer per distinct sight."""
    groups = defaultdict(Counter)
    for observation, actual in rows:
        groups[observation][actual] += 1
    return sum(max(counts.values()) for counts in groups.values())


def settle(tape, chosen=None):
    strip = tape[START-1:START-1+LENGTH]
    deals = windows(strip)
    if chosen is not None:
        i, = (i for i, (four, _) in enumerate(deals) if four == chosen)
        print(f"Decision {START + i:,}    {chosen}    Fifth face {deals[i][1]}")
        print(" " * i + "^^^^*")
        print(strip)
        return

    print("All qualifying starts in the first 65,536 decisions")
    print("Start     Wins from betting against the oldest face")
    for start, wins in candidates(tape):
        print(f"{start:,}    {wins:2} / 16")

    print(f"\n{START:,}    {strip}    {START + LENGTH - 1:,}")
    print("\nStart     Four   Same   Opposite   Fifth")
    scores = [0, 0]
    for i, (four, fifth) in enumerate(deals):
        same, opposite = (call(sight(play(four, mirror))) for mirror in (False, True))
        print(f"{START+i:,}    {four}     {same}        {opposite}        {fifth}")
        scores[0] += same == fifth
        scores[1] += opposite == fifth

    recent = ceiling((four[1:], fifth) for four, fifth in deals)
    line = ceiling((sight(play(four)).reply, fifth) for four, fifth in deals)
    print(f"\nBest with the last three faces       {recent:2} / 16")
    print(f"Best with the last opposite line     {line:2} / 16")
    print(f"Calls with the same handedness       {scores[0]:2} / 16")
    print(f"Calls with opposite handedness       {scores[1]:2} / 16")
    oldest = sum(four[0] != fifth for four, fifth in deals)
    print(f"\nBet against the oldest face          {Fraction(oldest, 16)} per hand")
    print(f"Buy the joint trial every time       {1 - FEE} per hand")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("four", nargs="?", type=str.upper)
    args = parser.parse_args()
    if args.four is not None and (len(args.four) != 4 or set(args.four) - set("HT")):
        parser.error("Give exactly four faces using H and T.")
    settle("".join(tosses()), args.four)


if __name__ == "__main__":
    main()
