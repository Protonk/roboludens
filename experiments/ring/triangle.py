"""A third word can answer for one turn or lend the two letters itself."""
from collections import Counter
from dataclasses import asdict

from experiments.press.match import WORD, paragraphs
from experiments.ring.exchange import destination
from experiments.ring.letters import LETTERS, Parcel, render


def project(text, index, size, pattern, avoid=None):
    """Start at the same fraction of the paragraph and walk to a usable word."""
    words = pattern.findall(text)
    start = index*len(words)//size
    for step in range(len(words)):
        i = (start+step) % len(words)
        if i != avoid and len(words[i]) >= 3 and words[i].isalpha():
            return [i, words[i]]
    return None


def tables(before, after, returned, oldest, middle, *, book=0):
    """Take two working slips at the addresses of a finished return.

    The third page will be live. Only the words and addresses on the slips
    cross the entrance, never the features or the answer from the old loan.
    """
    returned = paragraphs(returned)
    size = len(after["source"])
    if (book not in range(3) or len(returned) != size
            or any(p["source"] != after["source"] for p in (before, oldest, middle))
            or after["number"] != before["number"]+1
            or not oldest["number"] < middle["number"] < after["number"]):
        raise ValueError("Use one history, an adjacent return and two earlier dates.")
    a, b = (book+1) % 3, (book+2) % 3
    current = after["books"][book]
    # Each sheet supplies one word per paragraph. Two copies can share a text.
    layouts = {
        "journey": (after["source"], returned, LETTERS),
        "return": (before["french"], after["french"], LETTERS),
        "books": (after["books"][a], after["books"][b], WORD),
        "dates": (oldest["books"][book], middle["books"][book], WORD),
        "copies": (current, current, WORD),
    }
    result = {}
    for name, (left, right, pattern) in layouts.items():
        rows = []
        for n, loan in enumerate(before["loans"]):
            if not loan or after["loans"][n]:
                rows.append(None)
                continue
            i, j = loan["origin"], loan["pair"]["place"]
            count = len(LETTERS.findall(after["source"][n]))
            if after["next"][n] != [j, loan["pair"]["giver"]]:
                raise ValueError("The appointment did not come from this return.")
            if name == "return":
                # Reopen a copy of the actual before/after change.
                old, new = LETTERS.findall(left[n]), LETTERS.findall(right[n])
                pair = loan["pair"]["letters"]
                if old[i]+pair != new[i] or old[j] != new[j]+pair:
                    raise ValueError("The two impressions disagree with the loan.")
                donor, holder = [i, old[i]+pair], [j, new[j]]
            else:
                donor = project(left[n], i, count, pattern)
                avoid = donor[0] if name == "copies" and donor else None
                holder = project(right[n], j, count, pattern, avoid)
            rows.append(dict(donor=donor, holder=holder, appointment=after["next"][n].copy())
                        if donor and holder else None)
        result[name] = dict(name=name, stage=after["number"], book=book, rows=rows)
    result["dates"]["dates"] = [p["number"] for p in (oldest, middle, after)]
    return result


def prepare(game, table, mode, only):
    """Locate witnesses before the split. All five arrangements use the same search."""
    if (mode not in ("speak", "lend") or table["book"] not in range(3)
            or table["stage"] != game.number or len(table["rows"]) != len(game.source)):
        raise ValueError("Choose a table for this entrance and a way to use it.")
    selected = range(len(game.source)) if only is None else only
    if any(n not in range(len(game.source)) for n in selected):
        raise ValueError("Choose existing paragraphs.")
    visits = [None]*len(game.source)
    for n in selected:
        row = table["rows"][n]
        if row is None:
            continue
        if row["appointment"] != game.next[n]:
            raise ValueError("The appointment moved.")
        donor, holder = row["donor"][1], row["holder"][1]
        if any(len(w) < 3 or not w.isalpha() for w in (donor, holder)):
            raise ValueError("The slips need unbroken words of at least three letters.")
        visits[n] = Visit(game.books, table["book"], n, donor, holder, mode)
    return visits


class Visit:
    """The two slips leave with the log. The third word stays in the live book."""

    def __init__(self, books, index, n, donor, holder, mode):
        self.book, self.index, self.n = books[index], index, n
        self.slips = [donor, holder]
        self.mode = mode
        words = WORD.findall(self.book[n])
        self.place = next((k for k, w in enumerate(words) if w.isalpha() and len(w) >= 3
                           and w.endswith(donor[-2:])), None)
        self.event = dict(question=donor[-2:], place=self.place)
        if self.place is None:
            return
        self.offer = holder[-3:]
        self.event.update(word=words[self.place], offer=self.offer)
        if mode == "speak":
            k = (self.place+1) % len(words)
            self.answer = words[k][:3]
            self.event.update(following=words[k], answer=self.answer)

    def open(self, game, seat):
        """Leave the witness short for the entire ordinary offer and exchange."""
        if self.mode == "speak":
            return
        text = self.book[self.n]
        words = WORD.findall(text)
        self.inventory = Counter("".join(b[self.n] for b in game.books))
        k = self.place
        steps = [[*self.slips, words[k]]]
        # Newly numbered pairs on copies. Neither spends the old receipt again.
        original = Parcel(game.clock.issued+1, self.slips[0][-2:], 1-seat, 0)
        other = Parcel(game.clock.issued+2, words[k][-2:], seat, k)
        game.clock.issued += 2
        original.give(self.slips, 0, 1-seat)
        original.receive(self.slips, 1, seat)
        steps.append([*self.slips, words[k]])
        other.give(words, k, seat)
        other.receive(self.slips, 0, 1-seat)
        steps.append([*self.slips, words[k]])
        self.book[self.n] = render(words, WORD.split(text))
        self.answer = words[k][-3:]
        self.original = original
        self.event.update(steps=steps, answer=self.answer, first=asdict(original),
                          borrowed=asdict(other), opened=game.clock.beat)

    def finish(self, game, move):
        """Repay the address, even when the exchange has carried its word away."""
        if self.place is None or self.mode == "speak":
            return self.event
        k, book = self.place, self.index
        text = self.book[self.n]
        words = WORD.findall(text)
        self.event["destination"] = list(destination(move, book, k))
        self.event["at_return"] = words[k]
        pair = self.original
        pair.give(self.slips, 1, pair.giver)
        pair.receive(words, k, 1-pair.giver)
        self.book[self.n] = render(words, WORD.split(text))
        self.event["steps"].append([*self.slips, words[k]])
        self.event.update(repaid=asdict(pair), closed=game.clock.beat)
        if (self.slips != self.event["steps"][0][:2]
                or self.inventory != Counter("".join(b[self.n] for b in game.books))):
            raise ValueError("The three pages cannot account for the type.")
        return self.event
