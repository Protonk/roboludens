"""Print three games in progress and keep their resumable positions off the shelf."""
import json

from experiments.press.anneal import Page, open_page
from experiments.press.edition import COVERS, check_label, deal, examination, save_cut, table
from experiments.press.examine import information
from experiments.press.match import WORD
from experiments.press.press import read, write_new
from instruments.annealing import follow

ROLES = ("pass", "back", "maker")


def pull(home, source, label, compositor, *, at=None, beats=None, proof=None):
    check_label(source)
    check_label(label)
    sets = home / ".press" / "sets"
    parent, vault = sets / source, sets / label
    shelf = home / "output" / "pdf" / label
    if shelf.exists() or vault.exists() or table(home, label).exists():
        raise FileExistsError("That set already exists.")
    french = read(parent / "fr.txt")
    if at is None:
        earlier = json.loads(read(parent / "deal.json"))
        if "anneal" not in earlier:
            raise ValueError("Specify the consultation to back with --at.")
        covers = earlier["covers"]
        if set(covers) != set(COVERS) or set(covers.values()) != set(ROLES):
            raise ValueError("The three cover assignments have changed.")
        pages = [Page.resume(json.loads(read(parent / (role + ".json")))) for role in ROLES]
        if any(p.beat != earlier["anneal"]["stop"] for p in pages):
            raise ValueError("The saved positions disagree with the stop.")
        if any("\n\n".join(p.paper()) != read(parent / (role+".txt"))
               for role, p in zip(ROLES, pages)):
            raise ValueError("The handover no longer matches the printed words.")
    else:
        cut = examination(home, source)
        covers = deal("".join(cut["strips"]), french, ROLES)
        pages = [open_page(cut), open_page(cut, back=at), open_page(cut, transfers=False)]
    if beats is None:
        beats = sum(map(len, pages[0].lines))
    report = follow(pages, beats)
    report["at"] = at

    texts, copies = {}, {}
    slips = any(len(p.lines) > 1 for p in pages)
    for role, page in zip(ROLES, pages):
        main, *loose = page.paper()
        texts[role] = "\n\n".join([main] + loose)
        if loose:
            if proof is None:
                from experiments.press.typeset import proof
            copies[role] = proof(main, loose, "")
        else:
            copies[role] = compositor(main)
    if slips:
        # Measure reading order, but never deal a fictitious join across a slip.
        report["bits32"] = information([tuple(WORD.findall(t)) for t in texts.values()])
    else:
        report["bits32"] = save_cut(home, label, [texts[covers[c]] for c in COVERS])["bits32"]
    record = dict(parent=source, covers=covers, anneal=report, slips=slips)
    for role, page in zip(ROLES, pages):
        write_new(vault / (role+".json"), json.dumps(page.record(), ensure_ascii=False).encode())
        write_new(vault / (role+".txt"), texts[role].encode())
    write_new(vault / "fr.txt", french.encode())
    write_new(vault / "deal.json", json.dumps(record, indent=2).encode())
    for cover, role in covers.items():
        write_new(shelf / (cover+".pdf"), copies[role])
    return shelf
