"""Two players build inwards. The three prior arrangements stay with the dealer."""
from collections import Counter
from dataclasses import dataclass

from experiments.press.match import WORD, strip
from experiments.table.again import answer
from experiments.table.table import Line, dial


@dataclass(frozen=True)
class Piece:
    start: str
    end: str
    sign: str
    sounds: tuple

    @classmethod
    def read(cls, text):
        words = list(WORD.finditer(text))
        if not words:
            raise ValueError("A strip needs a word.")
        # At a cut, the gap goes with the word on the left. Keep any
        # opening punctuation with the first word of the manuscript.
        return cls(text[:words[0].end()], text[words[-1].start():],
                   "+" if len(words) == 1 else "-",
                   (words[-1][0][-1].lower(), words[0][0][-1].lower()))


def inventory(strips, orders):
    """Recover loose joins, including the two boundaries, with multiplicity."""
    pieces = [Piece.read(text) for text in strips]
    if not pieces or len(orders) != 3:
        raise ValueError("Give three orders of one nonempty cut.")
    expected = None
    for order in orders:
        if sorted(order) != list(range(len(pieces))):
            raise ValueError("Every order must use each strip once.")
        ends = [""] + [pieces[i].end for i in order]
        starts = [pieces[i].start for i in order] + [""]
        joins = Counter(zip(ends, starts))
        if expected is not None and expected != joins:
            raise ValueError("The three impressions disagree on the loose joins.")
        expected = joins
    return sorted(expected.elements())


class Game:
    def __init__(self, strips, joins):
        self.pieces = [Piece.read(text) for text in strips]
        self.joins = Counter((a, b) for a, b in joins)
        if (not strips or Counter(a for a, _ in joins) != Counter([""]+[p.end for p in self.pieces])
                or Counter(b for _, b in joins) != Counter([""]+[p.start for p in self.pieces])):
            raise ValueError("Loose joins must account for every end.")
        self.loose = sorted(range(len(strips)), key=strips.__getitem__)
        self.hands = [[], []]
        self.bits = [-1, -1]
        self.turn = 0
        self.midstride = False
        self.history = []
        self.status = "playing"

    def ends(self):
        left, right = self.hands
        return (self.pieces[left[-1]].end if left else "",
                self.pieces[right[-1]].start if right else "")

    def fits(self, seat, i):
        a, b = self.ends()
        piece = self.pieces[i]
        join = (a, piece.start) if seat == 0 else (piece.end, b)
        if not self.joins[join]:
            return False
        # Look one strip ahead at the new end. Even a locally good move
        # can leave a closed circuit of loose strips elsewhere.
        if seat == 0:
            following = ((piece.end, self.pieces[j].start) for j in self.loose if i != j)
            last = (piece.end, b)
        else:
            following = ((self.pieces[j].end, piece.start) for j in self.loose if i != j)
            last = (a, piece.start)
        choices = [last] if len(self.loose) == 1 else following
        return any(self.joins[key] > int(key == join) for key in choices)

    def compare(self, seat, incumbent, other):
        a, b = self.pieces[incumbent], self.pieces[other]
        knobs = a.sign + b.sign
        machine = "A" if a.sounds[seat] == b.sounds[seat] else "B"
        line = Line("other", knobs, dial(machine, knobs))
        self.bits[seat], wager = answer(self.bits[seat], line)
        return wager

    def choose(self, seat, candidates):
        # The loose strips are in lexical order, viewed from opposite ends.
        # Each challenger stakes the first knob of the player's wager.
        incumbent = candidates[0]
        for other in candidates[1:]:
            wager = self.compare(seat, incumbent, other)
            if wager and wager.knobs[0] == "+":
                incumbent = other
        return incumbent

    def step(self):
        if self.status != "playing":
            return
        seat = self.turn % 2
        pool = self.loose if seat == 0 else reversed(self.loose)
        candidates = [i for i in pool if self.fits(seat, i)]
        if not candidates:
            self.status = "stuck"
            return
        i = self.choose(seat, candidates)
        a, b = self.ends()
        piece = self.pieces[i]
        join = (a, piece.start) if seat == 0 else (piece.end, b)
        self.joins[join] -= 1
        self.hands[seat].append(i)
        self.loose.remove(i)
        self.history.append(dict(seat=seat, options=candidates, placed=i, bits=self.bits.copy()))

        # A stride lasts one or two placements, as on the walking press.
        coin = strip()
        if self.midstride or coin[self.turn % len(coin)] == "H":
            self.turn += 1
            self.midstride = False
        else:
            self.midstride = True
        if not self.loose:
            self.joins[self.ends()] -= 1
            if any(self.joins.values()):
                raise AssertionError("The last join did not close the page.")
            self.status = "complete"

    def play(self, beats=None):
        if beats is not None and beats < 0:
            raise ValueError("Give a nonnegative number of placements.")
        for _ in range(len(self.loose) if beats is None else beats):
            if self.status != "playing":
                break
            self.step()
        return self

    def order(self):
        if self.status != "complete":
            raise ValueError("The manuscript still has loose strips.")
        return self.hands[0] + self.hands[1][::-1]

    def record(self):
        return dict(status=self.status, hands=[hand.copy() for hand in self.hands],
                    loose=self.loose.copy(), joins=[list(j) for j in sorted(self.joins.elements())],
                    bits=self.bits.copy(), turn=self.turn, midstride=self.midstride,
                    history=self.history.copy())

    @classmethod
    def resume(cls, strips, joins, record):
        """Replay to verify every saved placement, including a failed attempt."""
        game = cls(strips, joins).play(len(record["history"]))
        if record["status"] == "stuck":
            game.step()
        if game.record() != record:
            raise ValueError("The recorded game does not replay.")
        return game
