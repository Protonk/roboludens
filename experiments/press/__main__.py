"""Sit, read, examine, deal, return, anneal, quote, circuit."""
import argparse
import json
from pathlib import Path

from experiments.press.circuit import circuit
from experiments.press.edition import COVERS, check_label, edition, examination, table
from experiments.press.press import read, write_new
from experiments.press.pulls import pull
from experiments.press.quotations import quote
from experiments.press.relay import readings
from experiments.press.strips import Game
from instruments.joins import first_break


def describe(cut):
    size = len(cut["strips"])
    lower = cut["lower"]
    bounds = str(size) if lower == size else f"between {lower} and {size} (using {size})"
    bits = cut["bits32"]
    result = "page too short" if bits is None else f"{bits:.6f} bits"
    return f"Common strips   {bounds}\nMedian passage   {cut['median']:g} words\n32 words   {result}"


def load_game(home, label):
    cut = examination(home, label)
    folder = table(home, label) / "moves"
    saved = sorted(folder.glob("*.json"))
    if saved:
        game = Game.resume(cut["strips"], cut["joins"], json.loads(read(saved[-1])))
    else:
        game = Game(cut["strips"], cut["joins"])
    return cut, game, folder, len(saved)


def manuscript(cut, game):
    return "".join(cut["strips"][i] for i in game.order())


def play(home, label, beats=None):
    cut, game, folder, count = load_game(home, label)
    if game.status == "playing":
        game.play(beats)
        state = json.dumps(game.record(), indent=2, ensure_ascii=False)
        write_new(folder / f"{count+1:08d}.json", state.encode())
    if game.status != "complete":
        return f"{game.status}   {len(game.history)} placed   {len(game.loose)} loose"
    previous = {"".join(cut["strips"][i] for i in order) for order in cut["orders"]}
    kind = "repeat" if manuscript(cut, game) in previous else "new"
    return f"complete   {len(game.history)} placed   {kind}"


def returned(home, label):
    cut, game, _, _ = load_game(home, label)
    english = manuscript(cut, game)
    french = read(home / ".press" / "sets" / label / "fr.txt")
    return english, french


def reading(home, label, fourth, compositor):
    check_label(label)
    shelf = home / "output" / "pdf" / label
    if fourth:
        path = home / "output" / "pdf" / "Returns" / (label + ".pdf")
        english, _ = returned(home, label)
        if not path.exists():
            write_new(path, compositor(english))
        return str(path)
    copies = [shelf / (c+".pdf") for c in COVERS]
    if not all(path.is_file() for path in copies):
        raise ValueError("This sitting does not have three reading copies.")
    return "\n".join(map(str, copies))


def unfinished(home, label):
    cut, game, _, _ = load_game(home, label)
    if game.status != "stuck":
        raise ValueError("A loose proof needs a stranded game.")
    path = home / "output" / "pdf" / "Unfinished" / (label + ".pdf")
    if not path.exists():
        from experiments.press.typeset import proof
        strips = cut["strips"]
        left = "".join(strips[i] for i in game.hands[0])
        right = "".join(strips[i] for i in reversed(game.hands[1]))
        write_new(path, proof(left, [strips[i] for i in game.loose], right))
    return str(path)


def typeset(english):
    from experiments.press.typeset import book
    return book(english)


def main(argv=None, *, home=None, compositor=typeset):
    home = home or Path.cwd()
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    for name in ("sit", "read", "examine", "deal", "return", "anneal", "quote", "circuit"):
        sub = commands.add_parser(name)
        sub.add_argument("label")
        if name in ("quote", "circuit"):
            sub.add_argument("cover", choices=COVERS)
            sub.add_argument("first", help="first verbatim quotation")
            sub.add_argument("second", help="second verbatim quotation")
        if name == "circuit":
            sub.add_argument("--reverse", action="store_true", help="let the English-first circuit speak first")
        if name in ("return", "anneal"):
            sub.add_argument("destination")
        if name == "anneal":
            sub.add_argument("--at", type=int, help="back one opening refusal, counting from one. Omit to resume")
            sub.add_argument("--beats", type=int, help="further beats before printing (default one per word)")
        if name in ("sit", "return"):
            sub.add_argument("--score", type=Path, help="visitor's score, fixed before play")
            sub.add_argument("--seats", nargs=3, help="three different seats for this sitting")
        if name == "read":
            choice = sub.add_mutually_exclusive_group()
            choice.add_argument("--relay", action="store_true", help="print the three English circuit readings")
            choice.add_argument("--fourth", action="store_true", help="print the completed reconstruction")
            choice.add_argument("--proof", action="store_true", help="print a stranded game with loose strips")
        if name == "deal":
            sub.add_argument("--beats", type=int, help="interrupt after this many more placements")
    args = parser.parse_args(argv)
    try:
        label = args.label
        if args.action == "read" and args.relay:
            print("\n".join(map(str, readings(home, label, compositor))))
        elif args.action == "read":
            print(unfinished(home, label) if args.proof else reading(home, label, args.fourth, compositor))
        elif args.action == "examine":
            cut, game, _, _ = load_game(home, label)
            print(describe(cut))
            if game.status == "stuck":
                lost = first_break(cut, game.history)
                print(f"First impossible remainder   {lost}\nLast placement   {len(game.history)}")
        elif args.action == "deal":
            print(play(home, label, args.beats))
        elif args.action == "anneal":
            print(pull(home, label, args.destination, compositor, at=args.at, beats=args.beats))
        elif args.action == "quote":
            print(quote(home, label, args.cover, args.first, args.second, compositor))
        elif args.action == "circuit":
            paths = circuit(home, label, args.cover, args.first, args.second, compositor, reverse=args.reverse)
            print("\n".join(map(str, paths)))
        else:
            score = read(args.score) if args.score else None
            parent = label if args.action == "return" else None
            pair = returned(home, parent) if parent else None
            print(edition(home, args.destination if parent else label, compositor,
                          parent=parent, manuscript=pair, score=score, readers=args.seats))
    except (OSError, ValueError, KeyError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
