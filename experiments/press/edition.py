"""Put three readings on the shelf, keeping the deal with the manuscripts."""
import argparse
import json
from pathlib import Path

from experiments.press.comparison import CRANK, LUNA, runs
from experiments.press.examine import examine
from experiments.press.handle import Handle, copyist
from experiments.press.match import paragraphs, strip
from experiments.press.press import read, write_new
from experiments.press.strips import inventory
from instruments import save

COVERS = ("I", "II", "III")
READERS = ("copyist", "mechanical", "luna")


def deal(english, french, readers=READERS):
    """Rank three successive windows before play. A tie keeps the input order."""
    tape = strip()
    start = (len(english) + len(french)) % len(tape)
    windows = (tape + tape)[start:start+48]
    keys = [windows[i:i+16] for i in range(0, 48, 16)]
    if len(readers) != 3 or len(set(readers)) != 3:
        raise ValueError("Choose three different seats.")
    ordered = sorted(readers, key=dict(zip(readers, keys)).get)
    return dict(zip(COVERS, ordered))


def check_label(label):
    if not label or label in (".", "..") or Path(label).name != label:
        raise ValueError("Use one directory name.")


def table(home, label):
    check_label(label)
    return home / ".press" / "tables" / label


def save_cut(home, label, pages):
    result = examine(pages)
    result["joins"] = [list(j) for j in inventory(result["strips"], result["orders"])]
    write_new(table(home, label) / "cut.json", json.dumps(result, ensure_ascii=False).encode())
    return result


def examination(home, label):
    """Earlier editions can be examined without writing into their archives."""
    path = table(home, label) / "cut.json"
    vault = home / ".press" / "sets" / label
    record = json.loads(read(vault / "deal.json"))
    if record.get("slips"):
        raise ValueError("Loose slips remain. Continue with anneal before dealing a new cut.")
    covers = record["covers"]
    pages = []
    for cover in COVERS:
        role = covers[cover]
        check_label(role)
        pages.append(read(vault / (role + ".txt")))
    if not path.exists():
        return save_cut(home, label, pages)
    result = json.loads(read(path))
    strips, orders = result["strips"], result["orders"]
    if [list(j) for j in inventory(strips, orders)] != result["joins"]:
        raise ValueError("The saved joins disagree with the cut.")
    for order, page in zip(orders, pages):
        if "".join(strips[i] for i in order) != "\n\n".join(paragraphs(page)):
            raise ValueError("The saved cut no longer reproduces the three pages.")
    return result


def edition(home, label, compositor, *, manuscript=None, parent=None, score=None, readers=None):
    check_label(label)
    source = home / ".press"
    vault = source / "sets" / label
    shelf = home / "output" / "pdf" / label
    if shelf.exists() or vault.exists() or table(home, label).exists():
        raise FileExistsError("That set already exists.")
    if manuscript is None:
        manuscript = read(source / "en.txt"), read(source / "fr.txt")
    english, french = manuscript
    if readers is None:
        readers = READERS if score is None else ("copyist", "mechanical", "visitor")
    covers = deal(english, french, readers)
    pages = {"copyist": copyist(english)}
    counts = {}
    positions = {}
    for role, position, events in runs(english, french):
        pages[role] = position.text()
        positions[role] = position
        counts[role] = dict(events)
    if score is not None:
        if "visitor" not in readers:
            raise ValueError("Include the visitor among the three seats for this score.")
        guest = Handle(english, french)
        positions["visitor"] = guest.perform(score)
        pages["visitor"] = positions["visitor"].text()
        counts["visitor"] = dict(guest.counts)
    if not set(readers) <= pages.keys():
        raise ValueError("Unknown seat or missing visitor score.")

    # Separate checks. These never vote on what goes into the edition.
    for role, timing in (("mechanical", CRANK), ("luna", LUNA), ("visitor", score)):
        if timing is None:
            continue
        silent = Handle(english, None)
        pages[role + "-without-french"] = silent.perform(timing.replace("introduce", "")).text()

    copies = {cover: compositor(pages[role]) for cover, role in covers.items()}
    save_cut(home, label, [pages[role] for role in covers.values()])
    vault.mkdir(parents=True)
    for role, page in pages.items():
        write_new(vault / (role + ".txt"), page.encode("utf-8"))
    write_new(vault / "fr.txt", french.encode("utf-8"))
    for role, position in positions.items():
        save(position, vault / (role + ".json"))
    record = dict(covers=covers, mechanical=CRANK, luna=LUNA, events=counts)
    if score is not None:
        record["visitor"] = score
    if parent is not None:
        record["parent"] = parent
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
