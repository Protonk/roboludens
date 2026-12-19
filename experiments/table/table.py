"""Two knobs. The dealer keeps the dates. Players receive only their own View."""

from dataclasses import dataclass, replace
from fractions import Fraction
from pathlib import Path
from typing import Callable, NamedTuple, Union


LOW, HIGH = Fraction(9, 16), Fraction(25, 16)
FEE = Fraction(1, 8)
KNOBS = {"-": Fraction(-1, 2), "0": Fraction(0), "+": Fraction(1, 2)}


class Deal(NamedTuple):
    date: int
    machine: str


def opening():
    """Twelve (date, decision) pairs exported from TABANRNG."""
    rows = Path(__file__).with_name("opening.txt").read_text().splitlines()
    return tuple(Deal(int(date), {"0": "A", "1": "B"}[bit])
                 for date, bit in (row.split() for row in rows))


def check_knobs(knobs):
    if not isinstance(knobs, str) or len(knobs) != 2 or any(k not in KNOBS for k in knobs):
        raise ValueError("Use two settings from +, - and 0.")


def dial(machine, knobs):
    check_knobs(knobs)
    a, b = map(KNOBS.get, knobs)
    sign = {"A": -1, "B": 1}[machine]
    return (1 + sign * a * b) ** 2


@dataclass(frozen=True)
class Wager:
    knobs: str
    expected: Fraction

    def check(self, trial=False):
        check_knobs(self.knobs)
        if not trial and "0" in self.knobs:
            raise ValueError("Commit with both knobs turned.")
        if self.expected not in (LOW, 1, HIGH):
            raise ValueError("Predict 9/16, 1 or 25/16.")


@dataclass(frozen=True)
class Probe:
    if_refused: Wager
    trial: Wager


@dataclass(frozen=True)
class Receipt:
    player: str
    action: Union[Wager, Probe]
    reading: Fraction
    cost: Fraction

    @property
    def net(self):
        earns = isinstance(self.action, Wager) and self.reading < 1
        return int(earns) - self.cost


class Line(NamedTuple):
    player: str
    knobs: str
    reading: Fraction


@dataclass(frozen=True)
class View:
    player: str
    tape: tuple[Line, ...]
    waits: tuple[int, ...]    # One elapsed time per completed opposing hand.
    mine: tuple[Receipt, ...]

    @property
    def has_probed(self):
        return bool(self.mine) and isinstance(self.mine[-1].action, Probe)


class Event(NamedTuple):
    before: View
    receipt: Receipt


def alternate(events):
    """Hold the seat until its commitment is on the tape."""
    if not events:
        return "Double"
    last = events[-1].receipt
    if isinstance(last.action, Probe):
        return last.player
    return "Gambler" if last.player == "Double" else "Double"


def hands(receipt):
    return int(isinstance(receipt.action, Wager))


def beats(receipt):
    return 1


@dataclass(frozen=True)
class Table:
    deals: tuple[Deal, ...]
    clock: Callable[[Receipt], int] = hands
    seat: Callable[[tuple[Event, ...]], str] = alternate
    events: tuple[Event, ...] = ()

    @property
    def tape(self):
        return tuple(Line(r.player, r.action.knobs, r.reading)
                     for _, r in self.events if isinstance(r.action, Wager))

    def view(self):
        """Offer the next choice. Only the waiting player sees elapsed time."""
        player = self.seat(self.events)
        mine, waits = [], []
        elapsed = 0
        for _, receipt in self.events:
            if receipt.player == player:
                mine.append(receipt)
            else:
                elapsed += self.clock(receipt)
                if isinstance(receipt.action, Wager):
                    waits.append(elapsed)
                    elapsed = 0
        return View(player, self.tape, tuple(waits), tuple(mine))

    def play(self, player, action):
        before = self.view()
        index = len(before.tape)
        if index == len(self.deals):
            raise ValueError("Out of deals.")
        if player != before.player:
            raise ValueError(f"Wait for {before.player} to commit.")
        if isinstance(action, Probe):
            if before.has_probed:
                raise ValueError("Only one probe per hand.")
            action.if_refused.check()
            action.trial.check(trial=True)
            wager, cost = action.trial, FEE
        elif isinstance(action, Wager):
            action.check()
            wager, cost = action, Fraction(0)
        else:
            raise TypeError("Submit a wager or a probe.")

        # Each setting is applied from zero. Only a commitment advances the deal.
        reading = dial(self.deals[index].machine, wager.knobs)
        event = Event(before, Receipt(player, action, reading, cost))
        return replace(self, events=self.events + (event,))

    def replay(self, **changes):
        """Stop before borrowing a choice made from a different observation."""
        fresh = replace(self, events=(), **changes)
        for before, receipt in self.events:
            if fresh.view() != before:
                break
            fresh = fresh.play(receipt.player, receipt.action)
        return fresh
