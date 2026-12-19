"""Two copies of a one-bit recurrent network can decline the next hand."""

from dataclasses import dataclass, replace
from fractions import Fraction
from typing import Optional

from experiments.table.table import HIGH, LOW, Line, Table, Wager, opening


def sign(n):
    # Each neuron sums three signed units. A tie is impossible.
    return 1 if n > 0 else -1


def answer(bit, line, *, hold=False):
    """Read exactly one completed line. Return the new bit and an optional bet."""
    a, b = (1 if k == "+" else -1 for k in line.knobs)
    d = 1 if line.reading == HIGH else -1
    updated = bit if hold else sign(bit - a + d)
    accept = sign(1 - updated + d)
    if accept < 0:
        return updated, None

    first = sign(-updated - a - d)
    # As in echo, bet on the last machine. Its winning sign product is -a*b*d.
    second = first * (-a * b * d)
    pair = "".join("+" if k > 0 else "-" for k in (first, second))
    return updated, Wager(pair, LOW)


@dataclass(frozen=True)
class Turn:
    player: str
    seen: Optional[Line]
    before: int
    after: int
    proposed: Optional[Wager]
    played: Optional[Wager]
    reading: Optional[Fraction]


def run(*, flip=(), hold=()):
    """Interventions use one-based hand numbers. A refusal consumes no deal."""
    table = Table(opening())
    bits = {"Double": -1, "Gambler": -1}
    turns = []
    for hand in range(1, len(table.deals) + 1):
        view = table.view()
        old = bits[view.player]
        line = view.tape[-1] if view.tape else None
        if line is None:
            new, bet = old, Wager("++", LOW)
        else:
            new, bet = answer(old, line, hold=hand in hold)
        bits[view.player] = new
        played, reading = bet, None
        if bet is not None:
            if hand in flip:
                played = replace(bet, knobs=bet.knobs.translate(str.maketrans("+-", "-+")))
            table = table.play(view.player, played)
            reading = table.tape[-1].reading
        turns.append(Turn(view.player, line, old, new, bet, played, reading))
        if bet is None:
            break
    return tuple(turns)


def report(turn):
    update = f"{turn.before:+} → {turn.after:+}"
    if turn.played is None:
        return f"{update}   stop"
    return f"{update}   {turn.played.knobs}    {turn.reading}"


def show():
    histories = run(), run(flip=(2,))
    print("                    First play             Change hand 2")
    print("Hand  Player     Bit      Bet   Dial      Bit      Bet   Dial")
    for i, (a, b) in enumerate(zip(*histories), 1):
        print(f"{i:4}  {a.player:<8}  {report(a):<23}{report(b)}")

    print("\nThe Double's reply on hand 9")
    print("Hand 2   Hand 8   Dial    Update bit   Hold bit")
    for earlier in ((), (2,)):
        for later in ((), (8,)):
            normal = run(flip=earlier + later)
            held = run(flip=earlier + later, hold=(9,))
            a, b = normal[8].played, held[8].played
            print(f"  {normal[1].played.knobs}       {normal[7].played.knobs}     "
                  f"{normal[7].reading}     {a.knobs if a else 'stop':<13}"
                  f"{b.knobs if b else 'stop'}")


if __name__ == "__main__":
    show()
