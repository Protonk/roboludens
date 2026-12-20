"""Three independent continuations of the same meeting."""
import json

from experiments.press.edition import check_label, deal
from experiments.press.examine import information
from experiments.press.match import WORD
from experiments.press.press import write_new
from experiments.ring.game import Game
from instruments.ring import run


RULES = {"play": {}, "hold": {"hold": True}, "fixed": {"learn": False}}


def sitting(home, label, game, beats, compositor):
    check_label(label)
    vault = home / ".press" / "ring" / label
    shelf = home / "output" / "pdf" / "Ring" / label
    if vault.exists() or shelf.exists():
        raise FileExistsError("Choose a new label for these readings.")
    initial = game.record()
    covers = deal(game.page.paper()[0], "", tuple(RULES))
    records, texts, reports = {"start": initial}, {}, {}
    for name, rules in RULES.items():
        copy = Game.resume(initial)
        reports[name] = run(copy, beats, **rules)
        texts[name] = copy.page.paper()[0]
        records[name] = copy.record()
    records["deal"] = dict(reports=reports)
    return shelve(vault, shelf, covers, records, texts, compositor)


def shelve(vault, shelf, covers, records, texts, compositor):
    """Keep the three positions privately. Only the manuscripts reach the printer."""
    tapes = [tuple(WORD.findall(t)) for t in texts.values()]
    records["deal"].update(covers=covers, bits32=information(tapes))
    copies = {shelf/(cover+".pdf"): compositor(texts[name]) for cover, name in covers.items()}

    # Each directory belongs to this sitting. A failed print can be tried again.
    made, saved = [], []
    try:
        for directory in (vault, shelf):
            directory.mkdir(parents=True)
            made.append(directory)
        for name, record in records.items():
            data = json.dumps(record, ensure_ascii=False).encode()
            saved.append(write_new(vault/(name+".json"), data))
        for path, data in copies.items():
            saved.append(write_new(path, data))
    except OSError:
        for path in reversed(saved):
            path.unlink()
        for directory in reversed(made):
            directory.rmdir()
        raise
    return list(copies)
