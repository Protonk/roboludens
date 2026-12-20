"""A wager can change who answers for a join while leaving the type alone."""
from collections import Counter, defaultdict
from dataclasses import dataclass

from experiments.press.examine import pieces
from experiments.press.joins import inventory, join, splice
from experiments.press.match import WORD, strip
from experiments.press.strips import Game
from experiments.table.again import answer
from experiments.table.table import Line, LOW, Wager, dial


class Opening(Game):
    """Deal as before. A refusal against the surviving choice offers its join."""

    def __init__(self, strips, joins, *, back=None, transfers=True):
        super().__init__(strips, joins)
        self.back, self.transfers = back, transfers
        self.calls = 0
        self.refusals = []
        self.owners = {}
        self.refused = False

    def compare(self, seat, incumbent, other):
        wager = super().compare(seat, incumbent, other)
        self.calls += 1
        if wager is None:
            self.refusals.append(self.calls)
        if self.calls == self.back:
            if wager is not None:
                raise ValueError("Only a refusal can be replaced with backing.")
            # Intervene on the action AFTER the same update to private memory.
            wager = Wager("--", LOW)
        if wager is None:
            self.refused = True
        elif wager.knobs[0] == "+":
            self.refused = False
        return wager

    def choose(self, seat, candidates):
        self.refused = False
        i = super().choose(seat, candidates)
        hand = self.hands[seat]
        if hand:
            edge = (hand[-1], i) if seat == 0 else (i, hand[-1])
            self.owners[edge] = 1-seat if self.refused and self.transfers else seat
        return i


def lay_out(opening, strips):
    """Spend unused joins in order. A disconnected circuit stays on a slip.

    Closing the inventory requires no search for a finished order. Each
    unused end and start is spent once, even if its spelling repeats.
    """
    left, right = opening.hands
    nxt = {}
    prior = [None] + left
    following = right[::-1] + [None]
    for run in (prior, following):
        nxt.update(zip(run, run[1:]))
    tails, heads = defaultdict(list), defaultdict(list)
    for i in [prior[-1]] + opening.loose:
        tails[opening.pieces[i].end if i is not None else ""].append(i)
    for i in [following[0]] + opening.loose:
        heads[opening.pieces[i].start if i is not None else ""].append(i)
    if opening.status == "complete":
        nxt[prior[-1]] = following[0]
    else:
        for a, b in sorted(opening.joins.elements()):
            nxt[tails[a].pop()] = heads[b].pop()

    lines, marks = [], {}
    for start in [None] + opening.loose:
        if start not in nxt:
            continue
        here = start
        line = []
        while here in nxt:
            if here is not None:
                line.extend(pieces(strips[here]))
            there = nxt.pop(here)
            if here is not None and there is not None:
                key = (len(lines), 0 if there == start else len(line))
                marks[key] = opening.owners.get((here, there), len(marks) % 2)
            here = there
        if here != start:
            raise ValueError("A strip was spent twice.")
        lines.append(line)
    if nxt or not lines[0]:
        raise ValueError("A strip was left out.")
    return lines, marks


def open_page(cut, *, back=None, transfers=True):
    strips = cut["strips"]
    opening = Opening(strips, cut["joins"], back=back, transfers=transfers).play()
    if back is not None and not 1 <= back <= opening.calls:
        raise ValueError("No such consultation in the opening.")
    lines, marks = lay_out(opening, strips)
    # The dealer alone has the three books. Audit without reading their order.
    expected = Counter(map(tuple, cut["joins"]))
    for text in strips:
        part = pieces(text)
        expected.update(join(a, b) for a, b in zip(part, part[1:]))
    if inventory(lines) != expected:
        raise ValueError("The opening changed the inventory.")
    return Page(lines, marks, opening.bits.copy())


def families(lines, addresses):
    """Group by equal left word with its punctuation, or equal right word."""
    groups = defaultdict(list)
    for r, i in addresses:
        line = lines[r]
        for side, key in enumerate(join(line[i-1], line[i])):
            groups[side, key].append((r, i))
    return list(groups.values())


def fresh(lines, date):
    """A new encounter can expose a cut using the present text alone."""
    all_cuts = ((r, i) for r, line in enumerate(lines)
                for i in range(1 if r == 0 else 0, len(line)))
    groups = families(lines, all_cuts)
    bridges = [g for g in groups if len({r for r, i in g}) > 1]
    choices = bridges or [g for g in groups if len(g) >= 3]
    if not choices:
        return {}
    return {p: (date+i) % 2 for i, p in enumerate(choices[date % len(choices)])}


def proposal(lines, marks, at, reverse):
    """Take the next two compatible cuts, or meet one on another circuit."""
    choices = families(lines, sorted(marks, reverse=reverse))
    groups = [g for g in choices if at in g]
    if reverse:
        groups.reverse()
    for group in groups:
        for p in group:
            if p[0] != at[0]:
                return sorted((at, p))
    for group in groups:
        if len(group) >= 3:
            i = group.index(at)
            return sorted((group+group)[i:i+3])
    return []


def question(lines, marks, cuts, seat):
    """Hear two passages from opposite ends. A passage is single if uncut."""
    if len(cuts) == 3:
        (r, a), (_, b), (_, c) = cuts
        parts = [(r, a, b), (r, b, c)]
    else:
        (r, a), (s, b) = cuts
        parts = [(r, a, len(lines[r])), (s, b, b+len(lines[s]))]

    knobs, sounds = "", []
    for r, a, b in parts:
        line = lines[r]
        inside = any(t == r and 0 < (i-a) % len(line) < b-a for t, i in marks)
        knobs += "-" if inside else "+"
        word = line[(b-1) % len(line)] if seat == 0 else line[a]
        sounds.append(WORD.search(word)[0][-1].lower())
    machine = "A" if sounds[0] == sounds[1] else "B"
    return Line("other", knobs, dial(machine, knobs))


@dataclass
class Page:
    # No strip labels, opening order, former holders or play history.
    lines: list
    marks: dict
    bits: list
    beat: int = 0
    cursor: int = 0

    def paper(self):
        return ["".join(line) for line in self.lines]

    def record(self):
        return dict(lines=[line.copy() for line in self.lines],
                    marks=[[r, i, v] for (r, i), v in sorted(self.marks.items())],
                    bits=self.bits.copy(), beat=self.beat, cursor=self.cursor)

    @classmethod
    def resume(cls, data):
        lines = [line.copy() for line in data["lines"]]
        marks = {(r, i): v for r, i, v in data["marks"]}
        if (not lines or not all(lines) or len(marks) != len(data["marks"])
                or any(type(n) is not int for n in [data["beat"], data["cursor"], *data["bits"]])
                or any(type(n) is not int for mark in data["marks"] for n in mark)
                or any(v not in (0, 1) or not 0 <= r < len(lines)
                       or not (1 if r == 0 else 0) <= i < len(lines[r])
                       for (r, i), v in marks.items())
                or len(data["bits"]) != 2 or set(data["bits"]) - {-1, 1}
                or min(data["beat"], data["cursor"]) < 0):
            raise ValueError("Invalid handover.")
        if any(tuple(line) != pieces("".join(line)) for line in lines):
            raise ValueError("The handover splits a word or its punctuation.")
        return cls(lines, marks, data["bits"].copy(), data["beat"], data["cursor"])

    def advance(self):
        """Read one decision and move the cursor, before any consultation."""
        tape = strip()
        face = tape[self.beat % len(tape)]
        self.beat += 1
        self.cursor += 2 if face == "T" else 1
        return face

    def due(self):
        return sorted(self.marks)[self.cursor % len(self.marks)]

    def call(self):
        """Advance the tape and find a legal meeting before consulting any player."""
        reverse = self.advance() == "T"
        if not self.marks:
            self.marks = fresh(self.lines, self.cursor)
            if not self.marks:
                return None, []
        at = self.due()
        return at, proposal(self.lines, self.marks, at, reverse)

    def step(self, *, withhold_cover=False):
        """Withhold only the partner's wager for this beat, after both updates."""
        at, cuts = self.call()
        if at is None:
            return "no cut"
        return self.consult(at, cuts, withhold_cover=withhold_cover)

    def finish(self, at, cuts, winner=None):
        """Release the called mark. On an exchange the winner holds the others."""
        if winner is not None:
            self.lines, addresses = splice(self.lines, cuts, pinned=at)
            self.marks = {addresses[p]: winner if p in cuts else v
                          for p, v in self.marks.items()}
            at = addresses[at]
        del self.marks[at]

    def consult(self, at, cuts, *, withhold_cover=False):
        """Settle a proposal and release its called mark, even on a refusal."""
        seat = self.marks[at]
        result = "release"
        winner = None
        if cuts:
            for player in (seat, 1-seat):
                line = question(self.lines, self.marks, cuts, player)
                self.bits[player], wager = answer(self.bits[player], line)
                if wager is None or (player != seat and withhold_cover):
                    continue
                if wager.knobs[0] == "+":
                    winner = player
                    result = "splice" if len(cuts) == 2 else "exchange"
                else:
                    result = "stand"
                if player != seat:
                    result = "cover " + result
                break
        self.finish(at, cuts, winner)
        return result

    def play(self, beats):
        if beats < 0:
            raise ValueError("Use a nonnegative number of beats.")
        for _ in range(beats):
            self.step()
        return self
