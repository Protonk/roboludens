"""Put the same echo at both ends of the tape."""

from argparse import ArgumentParser
from dataclasses import dataclass, replace
from typing import Optional

from experiments.table.first import echo
from experiments.table.table import LOW, Line, Probe, Receipt, Table, View, Wager, alternate, opening


@dataclass(frozen=True)
class Setup:
    read: str = "chair"
    swap: bool = False
    reverse: bool = False
    knobs: bool = False

    @property
    def left(self):
        return "Gambler" if self.swap else "Double"

    def seat(self, events):
        return alternate(events) if events else self.left

    def backwards(self, player):
        """Does this reader encounter the newest line first?"""
        from_right = {"chair": player != self.left,
                      "player": player == "Gambler",
                      "common": False}[self.read]
        return from_right != self.reverse

    def settings(self, pair):
        return pair[::-1] if self.knobs else pair

    def translate(self, action):
        """The same permutation takes a bet into or out of local coordinates."""
        if isinstance(action, Probe):
            return Probe(self.translate(action.if_refused), self.translate(action.trial))
        return replace(action, knobs=self.settings(action.knobs))

    def local(self, view):
        """Read the public strip from one end. Private books stay chronological."""
        tape = view.tape[::-1] if self.backwards(view.player) else view.tape
        lines = tuple(Line("me" if p == view.player else "other", self.settings(k), r)
                      for p, k, r in tape)
        mine = tuple(replace(r, player="me", action=self.translate(r.action))
                     for r in view.mine)
        return View("me", lines, view.waits, mine)


@dataclass(frozen=True)
class Turn:
    seen: View
    source: Optional[int]   # Dealer's line number, never passed to echo.
    wager: Wager            # Local order.
    receipt: Receipt        # Physical order.


def run(setup=Setup(), deals=None, *, flip_second=False):
    """Play afresh. Optionally intervene once, before the second commitment."""
    table = Table(opening() if deals is None else deals, seat=setup.seat)
    turns = []
    for hand in range(1, len(table.deals) + 1):
        view = table.view()
        seen = setup.local(view)
        if seen.tape:
            wager = echo(seen)
            source = 1 if setup.backwards(view.player) else len(seen.tape)
        else:
            wager = Wager("++", LOW)
            source = None
        if flip_second and hand == 2:
            # Change the actual wager, leaving its forecast and the dealer alone.
            wager = replace(wager, knobs=wager.knobs.translate(str.maketrans("+-", "-+")))
        table = table.play(view.player, setup.translate(wager))
        turns.append(Turn(seen, source, wager, table.events[-1].receipt))
    return tuple(turns)


def differences(original, changed):
    """Compare corresponding opportunities at the table, starting at hand one."""
    if len(original) != len(changed):
        raise ValueError("Compare runs of equal length.")

    def first(field):
        return next((i for i, (a, b) in enumerate(zip(original, changed), 1)
                     if field(a) != field(b)), None)

    return {
        "name": first(lambda t: t.receipt.player),
        "view": first(lambda t: t.seen),
        "line": first(lambda t: t.source),
        "bet": first(lambda t: t.wager),
        "move": first(lambda t: t.receipt.action),
        "net": first(lambda t: t.receipt.net),
    }


def show_comparison():
    base = run()
    print("First difference from the original seating, by hand")
    print("                                              points")
    print("reading        name view line  bet move  net   L   R")
    for label, setup in (
        ("chair", Setup()),
        ("chair + swap", Setup(swap=True)),
        ("player", Setup("player")),
        ("player + swap", Setup("player", swap=True)),
        ("common", Setup("common")),
        ("reverse tape", Setup(reverse=True)),
        ("swap knobs", Setup(knobs=True)),
    ):
        turns = run(setup)
        changes = differences(base, turns)
        marks = "".join(f"{n or '.':>5}" for n in changes.values())
        left, right = (sum(t.receipt.net for t in turns[i::2]) for i in (0, 1))
        print(f"{label:<14}{marks}  {str(left):>2}  {str(right):>2}")
    print("\nA dot means no difference in twelve hands. The left chair opens.")
    print("The bet uses the player's knob order. The move uses the dealer's.")
    print("\nExchange the players. Change only the second bet from +- to -+.")
    print("Reading   Later hands where the commitment changes")
    for read in ("chair", "player", "common"):
        setup = Setup(read, swap=True)
        pair = zip(run(setup), run(setup, flip_second=True))
        later = [str(i) for i, (a, b) in enumerate(pair, 1)
                 if i > 2 and a.receipt.action != b.receipt.action]
        print(f"{read:<10}{', '.join(later) or 'none'}")


def show_trace(setup, flip_second):
    print(f"The {setup.left} opens on the left.")
    print(f"Read by {setup.read}    Tape reversed {setup.reverse}    Knobs exchanged {setup.knobs}")
    if flip_second:
        print("Both signs of the second wager are changed by hand.")
    print("Hand  Player    Line read locally    Bet    Move   Dial    Net")
    for i, turn in enumerate(run(setup, flip_second=flip_second), 1):
        r = turn.receipt
        source = "."
        if turn.source:
            who, pair, value = turn.seen.tape[-1]
            source = f"{turn.source:2} {who:<5} {pair} {value}"
        print(f"{i:>4}  {r.player:<8}  {source:<19}  {turn.wager.knobs}     "
              f"{r.action.knobs}     {str(r.reading):<6}  {r.net}")


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("--trace", action="store_true", help="print all twelve hands")
    parser.add_argument("--read", choices=("chair", "player", "common"),
                        help="what determines the direction of reading")
    parser.add_argument("--swap", action="store_true", help="exchange the players")
    parser.add_argument("--reverse", action="store_true", help="turn the public strip end for end")
    parser.add_argument("--knobs", action="store_true", help="exchange both players' knob order")
    parser.add_argument("--flip-second", action="store_true", help="negate both signs on hand two")
    args = parser.parse_args()
    if any(vars(args).values()):
        show_trace(Setup(args.read or "chair", args.swap, args.reverse, args.knobs),
                   args.flip_second)
    else:
        show_comparison()


if __name__ == "__main__":
    main()
