"""Eight fast neurons and one slow one. With no source, play on four sentences."""
import argparse
import json
from pathlib import Path
import sys

from experiments.press.press import read, write_new
from experiments.press.quotations import current
from experiments.ring.game import Game
from instruments.ring import probe, run


DEMO = "I take the key. I take the train. I take the ring. I take the fall."
SEATS = ("Double", "Gambler")


def main(argv=None, *, home=None, compositor=None):
    home = home or Path.cwd()
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group()
    source.add_argument("--text", type=Path, help="a UTF-8 manuscript")
    source.add_argument("--resume", type=Path, help="a saved game")
    source.add_argument("--receipt", nargs=3, metavar=("SET", "COVER", "NUMBER"),
                        help="borrow the page, clock and marks without charging the cover")
    parser.add_argument("--width", type=int, help="characters per window, initially 16")
    parser.add_argument("--beats", type=int, default=128)
    parser.add_argument("--hold", action="store_true", help="hold both slow signs")
    parser.add_argument("--freeze", action="store_true", help="stop fitting the readouts")
    parser.add_argument("--wait", action="store_true", help="always read the entire window")
    parser.add_argument("--before-space", action="store_true", help="stop one character short of a final space")
    parser.add_argument("--watch", action="store_true", help="send the counts to stderr")
    parser.add_argument("--skip-fit", type=int, help="with --probe, omit training on this one beat")
    output = parser.add_mutually_exclusive_group()
    output.add_argument("--save", type=Path, help="also save the position to a new file")
    output.add_argument("--probe", nargs=2, metavar=("PLAYER", "CHANGE"),
                        help="restore a single slow sign after this change and follow both copies")
    output.add_argument("--print", dest="label", help="print three anonymous continuations under a new label")
    args = parser.parse_args(argv)
    if args.skip_fit is not None and not args.probe:
        parser.error("--skip-fit needs a probe.")
    try:
        if args.resume:
            game = Game.resume(json.loads(read(args.resume)))
        elif args.receipt:
            label, cover, number = args.receipt
            game = Game(current(home, label, cover, after=int(number))[0])
        else:
            game = Game.open(read(args.text) if args.text else DEMO)
        if args.width is not None:
            game = Game(game.page, args.width, game.players)
        rules = dict(hold=args.hold, learn=not args.freeze, wait=args.wait,
                     before_space=args.before_space)
        if args.label is not None:
            if args.hold or args.freeze or args.wait or args.before_space or args.watch:
                parser.error("Printing plays the three standard games. Counts stay with the deal.")
            from experiments.ring.sitting import sitting
            if compositor is None:
                from experiments.press.typeset import book as compositor
            for path in sitting(home, args.label, game, args.beats, compositor):
                print(path)
        elif args.probe:
            name, change = args.probe
            if name not in SEATS:
                parser.error("Choose Double or Gambler.")
            if args.watch:
                parser.error("The probe already reports its observations.")
            result = probe(game, SEATS.index(name), int(change), args.beats,
                           skip_fit=args.skip_fit, **rules)
            print(json.dumps(result))
        else:
            counts = run(game, args.beats, **rules)
            if args.save:
                write_new(args.save, json.dumps(game.record(), ensure_ascii=False).encode())
            if args.watch:
                print(json.dumps(counts), file=sys.stderr)
            print(game.page.paper()[0])
    except (OSError, KeyError, TypeError, ValueError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
