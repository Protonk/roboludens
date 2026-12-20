"""Carry pairs of letters through the English, French and German manuscripts."""
import argparse
import json
from pathlib import Path

from experiments.press.edition import check_label, deal
from experiments.press.press import read
from experiments.press.relay import LocalTranslator, VIA_ENGLISH, VIA_GERMAN
from experiments.ring.journey import journey, replay
from experiments.ring.letters import Passage
from experiments.ring.sitting import shelve
from instruments.letters import paths, report


JOURNEYS = {"german": (VIA_GERMAN, False), "english": (VIA_ENGLISH, False),
            "early": (VIA_GERMAN, True)}


def example():
    """Supply both banks. Try every initial pair of slow signs on the same clock."""
    yield "finger rang   |   catch"
    for left in (-1, 1):
        for right in (-1, 1):
            game = Passage()
            game.players[0].slow, game.players[1].slow = left, right
            departure, local = game.leave("finger rang", 0)
            arrival, _ = game.arrive("catch")
            first = local[1]["word"]
            status = "gift" if game.parcel and game.parcel.gift else "received once"
            yield f"{left:+d} {right:+d}   {first}   {departure} | {arrival}   {status}"
    yield "Two readings without a reset"
    game = Passage()
    for seat in (0, 1):
        departure, events = game.leave("finger rang", seat)
        arrival, _ = game.arrive("catch")
        yield f"{seat+1}   {events[1]['word']}   {departure} | {arrival}"


def sitting(home, label, french, translate, compositor, *, details=None):
    check_label(label)
    vault = home / ".press" / "letters" / label
    shelf = home / "output" / "pdf" / "Letters" / label
    if vault.exists() or shelf.exists():
        raise FileExistsError("Choose a new label for these readings.")
    covers = deal("", french, tuple(JOURNEYS))
    records, texts, reports = {}, {}, {}
    cache = {}

    def carry(text, src, dst):
        key = text, src, dst
        if key not in cache:
            cache[key] = translate(*key)
        return cache[key]

    for name, (route, early) in JOURNEYS.items():
        records[name] = journey(french, route, carry, early=early)
        texts[name] = replay(records[name])
        reports[name] = report(records[name])
    records["deal"] = dict(reports=reports, translator=details)
    return shelve(vault, shelf, covers, records, texts, compositor)


def examine(home, label, cover, number=None):
    check_label(label)
    vault = home / ".press" / "letters" / label
    key = json.loads(read(vault/"deal.json"))
    name = key["covers"][cover]
    if name not in JOURNEYS:
        raise ValueError("Unknown game.")
    record = json.loads(read(vault/(name+".json")))
    replay(record)
    if (record["route"], record["early"]) != JOURNEYS[name] or report(record) != key["reports"][name]:
        raise ValueError("The receipt disagrees with the game.")
    if number is None:
        return report(record)
    return paths(record)[number]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command")
    play = commands.add_parser("print", help="work from a French text in paragraphs")
    play.add_argument("french", type=Path)
    play.add_argument("label")
    play.add_argument("model", type=Path)
    watch = commands.add_parser("replay", help="check a saved game offline")
    watch.add_argument("label")
    watch.add_argument("cover", choices=("I", "II", "III"))
    watch.add_argument("--follow", type=int, help="follow a particular pair by number")
    args = parser.parse_args()
    try:
        if args.command == "print":
            from experiments.press.typeset import book
            translator = LocalTranslator(args.model)
            files = sitting(Path.cwd(), args.label, read(args.french), translator, book,
                            details=translator.details)
            print("\n".join(map(str, files)))
        elif args.command == "replay":
            result = examine(Path.cwd(), args.label, args.cover, args.follow)
            print(json.dumps(result, ensure_ascii=False, indent=2))
        else:
            print("\n".join(example()))
    except (KeyError, ValueError, OSError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
