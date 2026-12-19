"""Put three readings on the shelf, keeping the deal with the manuscripts."""
import argparse
import json
from pathlib import Path

from experiments.press.comparison import CRANK, LUNA, runs
from experiments.press.handle import Handle, copyist
from experiments.press.match import strip
from experiments.press.press import read, write_new
from instruments import save

COVERS = ("I", "II", "III")
READERS = ("copyist", "mechanical", "luna")


def deal(english, french):
    """Rank three successive windows before play. A tie keeps the input order."""
    tape = strip()
    start = (len(english) + len(french)) % len(tape)
    windows = (tape + tape)[start:start+48]
    keys = [windows[i:i+16] for i in range(0, 48, 16)]
    ordered = sorted(READERS, key=dict(zip(READERS, keys)).get)
    return dict(zip(COVERS, ordered))


def edition(home, label, compositor):
    if not label or label in (".", "..") or Path(label).name != label:
        raise ValueError("Use one new directory name.")
    source = home / ".press"
    vault = source / "sets" / label
    shelf = home / "output" / "pdf" / label
    if shelf.exists() or vault.exists():
        raise FileExistsError("That set already exists.")
    english, french = read(source / "en.txt"), read(source / "fr.txt")
    covers = deal(english, french)
    pages = {"copyist": copyist(english)}
    counts = {}
    positions = {}
    for role, position, events in runs(english, french):
        pages[role] = position.text()
        positions[role] = position
        counts[role] = dict(events)

    # Separate checks. These never vote on what goes into the edition.
    for role, score in (("mechanical", CRANK), ("luna", LUNA)):
        silent = Handle(english, None)
        pages[role + "-without-french"] = silent.perform(score.replace("introduce", "")).text()

    copies = {cover: compositor(pages[role]) for cover, role in covers.items()}
    vault.mkdir(parents=True)
    for role, page in pages.items():
        write_new(vault / (role + ".txt"), page.encode("utf-8"))
    write_new(vault / "fr.txt", french.encode("utf-8"))
    for role, position in positions.items():
        save(position, vault / (role + ".json"))
    record = dict(covers=covers, mechanical=CRANK, luna=LUNA, events=counts)
    write_new(vault / "deal.json", json.dumps(record, indent=2).encode("utf-8"))

    shelf.mkdir(parents=True)
    for cover, data in copies.items():
        write_new(shelf / (cover + ".pdf"), data)
    return shelf


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("label", help="new directory name below output/pdf and .press/sets")
    args = parser.parse_args()
    from experiments.press.typeset import book
    try:
        print(edition(Path.cwd(), args.label, book))
    except (ValueError, OSError) as e:
        parser.error(str(e))


if __name__ == "__main__":
    main()
