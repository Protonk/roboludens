"""A reader can bring two places back to the players for one wager."""
from collections import defaultdict
from itertools import product
import json

from experiments.press.anneal import Page
from experiments.press.edition import COVERS, check_label
from experiments.press.examine import information
from experiments.press.joins import inventory, join
from experiments.press.match import WORD
from experiments.press.press import read, write_new

CREDITS = 100


class MissingQuotation(ValueError):
    """The requested pair cannot be taken from this setting."""


def occurrences(text, quotation):
    """Find a literal excerpt, including its punctuation, at whole words."""
    words = list(WORD.finditer(quotation))
    if not words:
        raise ValueError("Each quotation needs a word.")
    starts, ends = {}, {}
    for i, word in enumerate(WORD.finditer(text)):
        starts[word.start()] = i
        ends[word.end()] = i+1
    found = []
    at = text.find(quotation)
    while at >= 0:
        a = starts.get(at + words[0].start())
        b = ends.get(at + words[-1].end())
        if a is not None and b is not None:
            found.append((a, b))
        at = text.find(quotation, at+1)
    if not found:
        raise MissingQuotation("A quotation is absent from the current impression.")
    return found


def offers(line, first, second):
    """Try either edge of each excerpt. Keep both quotations intact."""
    text = "".join(line)
    sites = occurrences(text, first), occurrences(text, second)
    groups = defaultdict(list)
    for i in range(1, len(line)):
        for side, key in enumerate(join(line[i-1], line[i])):
            groups[side, key].append(i)
    choices = set()
    distinct = False
    for x, y in product(*sites):
        left, right = sorted((x, y))
        if left[1] > right[0]:
            continue
        distinct = True
        for a, c in product(left, right):
            if a == 0 or c == len(line) or a == c:
                continue
            end = join(line[c-1], line[c])
            for side, key in enumerate(join(line[a-1], line[a])):
                if end[side] == key:
                    choices.update((a, b, c) for b in groups[side, key]
                                   if left[1] < b < right[0])
    if not distinct:
        raise MissingQuotation("Quote two separate passages.")
    return sorted(choices)


def hear(page, first, second):
    """Spend the next tape decisions on one nomination. No second draw."""
    if len(page.lines) != 1:
        raise ValueError("A quotation needs a continuous manuscript.")
    choices = offers(page.lines[0], first, second)
    return settle(page, choices, draw(page, len(choices)))


def draw(page, count):
    """Advance the one clock before the dealer hands over a nomination."""
    width = max(1, (count-1).bit_length())
    faces = "".join(page.advance() for _ in range(width))
    number = int(faces.translate(str.maketrans("HT", "10")), 2)
    return faces, number * count // (1 << width)


def settle(page, choices, nomination):
    faces, index = nomination
    receipt = dict(choices=len(choices), faces=faces, result="no cut")
    if choices:
        cuts = [(0, i) for i in choices[index]]
        seat = page.marks[page.due()] if page.marks else page.cursor % 2
        for i, p in enumerate(cuts):
            page.marks.setdefault(p, (seat+i) % 2)
        at = cuts[0]
        receipt.update(rank=index+1, cuts=choices[index], seat=page.marks[at])
        receipt["result"] = page.consult(at, cuts)
    return receipt


def current(home, label, cover, *, after=None):
    """Read the latest position by default. Zero names the unspent impression."""
    check_label(label)
    if cover not in COVERS:
        raise ValueError("Choose a cover from I, II and III.")
    folder = home / ".press" / "quotations" / label / cover
    saved = sorted(folder.glob("*.json"))
    if after is None:
        after = len(saved)
    if not 0 <= after <= len(saved):
        raise ValueError("No such quotation receipt.")
    if after:
        path = saved[after-1]
        data = json.loads(read(path))
        if data["remaining"] != CREDITS-after or path.stem != f"{after:03d}":
            raise ValueError("The quotation receipts disagree with the balance.")
        return Page.resume(data["page"]), data["remaining"]

    vault = home / ".press" / "sets" / label
    earlier = json.loads(read(vault / "deal.json"))
    if "anneal" not in earlier:
        raise ValueError("Start with an annealed impression.")
    role = earlier["covers"][cover]
    check_label(role)
    page = Page.resume(json.loads(read(vault / (role+".json"))))
    if (page.beat != earlier["anneal"]["stop"]
            or "\n\n".join(page.paper()) != read(vault / (role+".txt"))):
        raise ValueError("The saved position disagrees with the impression.")
    return page, CREDITS


def record_turn(before, page, balance, quotations, receipt):
    ordinary = Page.resume(before.record()).play(page.beat-before.beat)
    expected = inventory(before.lines)
    if any(inventory(p.lines) != expected for p in (ordinary, page)):
        raise ValueError("A move changed the inventory.")
    # Only the paid game goes to the printer. The other two stay with the reader.
    tapes = [tuple(WORD.findall(p.paper()[0])) for p in (before, ordinary, page)]
    return dict(remaining=balance-1, quotations=quotations, receipt=receipt,
                start=before.beat, bits32=information(tapes), page=page.record())


def publish(home, label, cover, turns, compositor):
    """Prepare the complete set before charging. Never replace an earlier turn."""
    before, balance = current(home, label, cover)
    if len(turns) > balance:
        raise ValueError("No credit left.")
    pending = []
    for data in turns:
        balance -= 1
        if data["remaining"] != balance or data["start"] != before.beat:
            raise ValueError("The game moved before this handover.")
        name = f"{CREDITS-balance:03d}"
        record = home / ".press" / "quotations" / label / cover / (name+".json")
        path = home / "output" / "pdf" / "Quotations" / label / cover / (name+".pdf")
        before = Page.resume(data["page"])
        pending.append((record, json.dumps(data, ensure_ascii=False).encode()))
        pending.append((path, compositor(before.paper()[0])))
    written = []
    try:
        for path, copy in pending:
            written.append(write_new(path, copy))
    except OSError:
        for path in reversed(written):
            path.unlink()
        raise
    return written[1::2]


def quote(home, label, cover, first, second, compositor):
    page, balance = current(home, label, cover)
    if balance <= 0:
        raise ValueError("No credit left.")
    before = Page.resume(page.record())
    receipt = hear(page, first, second)
    data = record_turn(before, page, balance, [first, second], receipt)
    return publish(home, label, cover, [data], compositor)[0]
