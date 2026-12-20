"""Give three previous journeys to two fresh readers. No translator is needed."""
import argparse
import json
from pathlib import Path

from experiments.press.edition import check_label, deal
from experiments.press.press import read
from experiments.ring.circulate import JOURNEYS
from experiments.ring.journey import replay as read_journey
from experiments.ring.sitting import shelve
from experiments.ring.stages import Stages
from instruments.stages import alternate, cost, play, replay


def entrance(home, label):
    check_label(label)
    vault = home / ".press" / "letters" / label
    french, books = None, []
    for name, (route, early) in JOURNEYS.items():
        saved = json.loads(read(vault/(name+".json")))
        source = "\n\n".join(item["source"] for item in saved["log"])
        if ((saved["route"], saved["early"]) != (route, early)
                or french is not None and source != french):
            raise ValueError("Use the three journeys from one French manuscript.")
        books.append(read_journey(saved))
        french = source
    return Stages(french, books).record()


def sitting(home, label, record, compositor):
    check_label(label)
    vault = home / ".press" / "stages" / label
    shelf = home / "output" / "pdf" / "Stages" / label
    if vault.exists() or shelf.exists():
        raise FileExistsError("Choose a new label for these readings.")
    for position in replay(record):
        pass
    texts = dict(zip(JOURNEYS, Stages.resume(position).texts()))
    covers = deal("", "\n\n".join(position["source"]), tuple(texts))
    return shelve(vault, shelf, covers, dict(play=record, deal={}), texts, compositor)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("journeys", help="label of the three saved journeys")
    parser.add_argument("--stages", type=int, default=16)
    parser.add_argument("--keep", action="store_true", help="retain the fit after delivery")
    parser.add_argument("--target", type=Path, help="supply an English target at stage four only")
    parser.add_argument("--print", dest="label", help="print three copies and save the game")
    args = parser.parse_args()
    if args.stages < 1 or args.target and args.stages < 4:
        parser.error("Supply enough stages to play the requested game.")
    try:
        home = Path.cwd()
        plan = alternate(args.stages)
        for stage in plan:
            if stage["phase"] == "gang":
                stage["forget"] = not args.keep
        if args.target:
            plan[3]["target"] = read(args.target)
        record = play(entrance(home, args.journeys), plan)
        if args.label:
            from experiments.press.typeset import book
            for path in sitting(home, args.label, record, book):
                print(path)
        else:
            for n, step in enumerate(record["log"], 1):
                print(n, step["supplies"]["phase"], cost(step["events"]))
    except (OSError, ValueError, KeyError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
