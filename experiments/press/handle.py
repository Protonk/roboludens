"""Operate the walking press without offering it any words."""
import argparse
from collections import Counter
from pathlib import Path
import sys

from experiments.press.walk import POLICIES, Walk
from instruments import branch, save
from instruments.observer import observe, summary

CRANK = "introduce\nplay 65536\npull\n"


def copyist(english):
    return english


class Handle:
    def __init__(self, english, french, policy="names", clock="intercalary"):
        self.game = Walk.open(english, clock=clock, policy=policy)
        self.french = french
        self.introduced = False
        self.pulls = []
        self.counts = Counter()

    def mount(self, english, french):
        current = self.game
        return Walk.open(english, french,
                         clock=current.clock, policy=current.policy)

    def step(self, command):
        parts = command.split()
        if parts == ["introduce"]:
            if self.introduced or not self.french:
                raise ValueError("Supply the French manuscript once.")
            paired = self.mount(self.game.text(), self.french)
            self.game.cues, self.game.names = paired.cues, paired.names
            self.introduced = True
        elif len(parts) == 2 and parts[0] == "play":
            self.game, counts = observe(self.game, int(parts[1]))
            self.counts.update(counts)
        elif parts == ["stop"]:
            self.game = branch(self.game, forget=("hands", "question"))
        elif parts == ["pull"]:
            self.pulls.append(branch(self.game))
        elif len(parts) == 2 and parts[0] == "return":
            n = int(parts[1])
            if not 1 <= n <= len(self.pulls):
                raise ValueError("Return a previous impression, numbered from 1.")
            # The paper goes back between the players. Their time does not.
            new = self.mount(self.pulls[n-1].text(), self.french if self.introduced else None)
            new.bits, new.visits = self.game.bits.copy(), self.game.visits.copy()
            new.turn, new.midstride = self.game.turn, self.game.midstride
            self.game = new
        else:
            raise ValueError(f"Unknown operation {command!r}.")

    def perform(self, score):
        last = None
        for line in score.splitlines():
            command = line.partition("#")[0].strip()
            if command:
                self.step(command)
                last = command
        if last != "pull":
            raise ValueError("End the score with a pull.")
        return self.pulls[-1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("english", type=Path)
    parser.add_argument("french", type=Path)
    parser.add_argument("score", type=Path, nargs="?")
    parser.add_argument("--policy", choices=(*POLICIES, "copyist"), default="names")
    parser.add_argument("--save", type=Path, help="keep each pull in a new directory")
    parser.add_argument("--counts", action="store_true")
    args = parser.parse_args()
    try:
        english = args.english.read_text(encoding="utf-8")
        if args.policy == "copyist":
            if args.save or args.score or args.counts:
                parser.error("The copyist only transcribes the English.")
            sys.stdout.write(copyist(english))
            return
        op = Handle(english, args.french.read_text(encoding="utf-8"), args.policy)
        last = op.perform(args.score.read_text(encoding="utf-8") if args.score else CRANK)
        if args.save:
            args.save.mkdir(parents=True)
            for i, page in enumerate(op.pulls, 1):
                save(page, args.save / f"{i}.json")
        if args.counts:
            print(sum(last.visits), "beats  ", summary(op.counts), file=sys.stderr)
        print(last.text())
    except (ValueError, OSError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
