"""Receive a position, play it forward and optionally leave a copy."""

import argparse
from pathlib import Path

from experiments.press.match import Match
from experiments.press.press import Press, read
from experiments.press.walk import CLOCKS, Walk
from .observer import observe, possibility, reading, summary
from .position import GROUPS, branch, load, save


def receive(args):
    if args.impression:
        press = Press(Path(__file__).resolve().parents[1])
        game, _ = press.load(press.find(args.source))
    elif args.english:
        game = (Match if args.match else Walk).open(
            read(args.source), read(args.french) if args.french else None)
    else:
        game = load(args.source)
    if args.walk and isinstance(game, Match):
        game = Walk.from_match(game)
    if args.clock:
        if isinstance(game, Match):
            raise ValueError("To choose a walking clock, use --walk.")
        game.set_clock(args.clock)
    if args.forget or args.edit:
        game = branch(game, forget=args.forget, text=read(args.edit) if args.edit else None)
    return game


def main():
    p = argparse.ArgumentParser(prog="python3 -m instruments", description=__doc__)
    p.add_argument("source", type=Path, help="position file, English text or saved impression")
    source = p.add_mutually_exclusive_group()
    source.add_argument("--english", action="store_true", help="start from a plain English file")
    source.add_argument("--impression", action="store_true", help="read an archived PDF position")
    p.add_argument("--french", type=Path, help="parallel text for --english")
    kind = p.add_mutually_exclusive_group()
    kind.add_argument("--match", action="store_true", help="start --english under the first rules")
    kind.add_argument("--walk", action="store_true", help="hand a match over to the walkers")
    p.add_argument("--clock", choices=CLOCKS)
    p.add_argument("--forget", action="append", default=[], choices=GROUPS, help="reset before play")
    p.add_argument("--edit", type=Path, help="substitute an edited English page before play")
    step = p.add_mutually_exclusive_group()
    step.add_argument("--beats", type=int, help="advance a walk by this many word visits")
    step.add_argument("--turns", type=int, help="advance a match by this many turns")
    p.add_argument("--watch", action="store_true", help="read the clocks and both hands")
    p.add_argument("--trace", action="store_true", help="report encounters in this continuation")
    p.add_argument("--possible", action="store_true", help="look for a legal pair on the final page")
    p.add_argument("-o", "--out", type=Path, help="new position file")
    p.add_argument("--omit", action="append", default=[], choices=GROUPS, help="leave out of delivery")
    args = p.parse_args()
    if (args.match or args.french) and not args.english:
        p.error("--match and --french require --english")
    if args.omit and not args.out:
        p.error("--omit needs an outgoing file (-o)")
    try:
        game = receive(args)
        if args.beats is not None and not isinstance(game, Walk):
            p.error("Use --turns for a match or add --walk to start walking.")
        if args.turns is not None and not isinstance(game, Match):
            p.error("Use --beats for a walk.")
        steps = args.beats or args.turns or 0
        if args.trace or args.watch:
            game, counts = observe(game, steps, print if args.trace else None)
            if steps:
                print(summary(counts))
            print(reading(game))
            print()
        else:
            game.play(steps)
        if args.possible:
            print(possibility(game))
        if args.out:
            save(game, args.out, omit=args.omit)
        print(game.text())
    except (ValueError, OSError) as e:
        p.error(str(e))


if __name__ == "__main__":
    main()
