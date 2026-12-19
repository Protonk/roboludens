"""Read the dealer's book independently of the clock presented to a player."""

from experiments.table.first import openings
from experiments.table.table import Probe


def reading(table):
    trials = sum(isinstance(r.action, Probe) for _, r in table.events)
    commitments = len(table.tape)
    return (f"commitments {commitments}   trials {trials}   "
            f"deals consumed {commitments}   beats {len(table.events)}")


def main():
    for label, game in zip(("Direct", "Joint trial", "Single trial"), openings()):
        print(f"{label:<14} {reading(game)}")


if __name__ == "__main__":
    main()
