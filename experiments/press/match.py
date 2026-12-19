"""The Double and the Gambler play on a continuous English text."""

import re
from dataclasses import dataclass
from difflib import SequenceMatcher
from functools import lru_cache
from typing import Optional

from experiments.table.again import answer
from experiments.coin.receipt import tosses
from experiments.table.table import Line, dial

WORD = re.compile(r"[^\W_]+(?:[’'-][^\W_]+)*")
LEAF = 256


def paragraphs(text):
    return [" ".join(p.split()) for p in re.split(r"\n\s*\n", text.strip()) if p.strip()]


@lru_cache(maxsize=1)
def strip():
    return "".join(tosses(65_536))


def align(source, count):
    """Divide one paragraph by position. A cue is a stretch of sound, not a gloss."""
    n = len(source)
    for i in range(count):
        a, b = i * n // count, (i + 1) * n // count
        yield " ".join(source[a:max(a+1, b)])


@dataclass
class Tape:
    words: list[str]
    gaps: list[str]
    cues: list[str]
    at: list[int]
    bits: list[int]
    turn: int = 0

    @classmethod
    def open(cls, english, french=None):
        en = paragraphs(english)
        text = "\n\n".join(en)
        words = WORD.findall(text)
        if len(words) < 2:
            raise ValueError("Give the players at least two words.")
        cues = [""] * len(words)
        if french is not None:
            fr = paragraphs(french)
            if len(fr) != len(en):
                raise ValueError("Pair the French and English paragraphs in order.")
            cues = [c for f, e in zip(fr, en)
                    for c in align(WORD.findall(f), len(WORD.findall(e)))]
        return cls(words, WORD.split(text), cues, [0, len(words)-1], [-1, -1])

    def text(self):
        return "".join(g+w for g, w in zip(self.gaps, self.words)) + self.gaps[-1]

    def revise(self, text):
        """Keep the two memories and carry the cursors through an editorial cut."""
        new = type(self).open(text)
        new.bits, new.turn = self.bits.copy(), self.turn
        positions = {}
        for how, a, b, c, d in SequenceMatcher(
                None, self.words, new.words, autojunk=False).get_opcodes():
            if how == "equal":
                new.cues[c:d] = self.cues[a:b]
            elif how == "replace":
                new.cues[c:d] = align(" ".join(self.cues[a:b]).split(), d-c)
            for i in range(a, b):
                positions[i] = c + (i-a)*(d-c)//(b-a)
        new.at = [min(positions[i], len(new.words)-1) for i in self.at]
        def carry(piece):
            if piece is None:
                return None
            first, end = piece
            start = positions[first]
            if (positions[end-1] == start+end-first-1
                    and new.words[start:start+end-first] == self.words[first:end]
                    and "\n" not in "".join(new.gaps[start+1:start+end-first])):
                return [start, start+end-first]
            return None

        self.carry_into(new, carry)
        return new

    def left(self, i):
        return (self.words[i-1] if i else "", self.gaps[i], self.words[i][0].isupper())

    def right(self, end):
        return self.gaps[end], self.words[end] if end < len(self.words) else ""

    def reach(self, start):
        # Successive pairs of turns carry up to 1, 2, 1, 3, 1, 2, 1, 4, ... words.
        hand = self.turn // 2 + 1
        limit = min(len(self.words), start + (hand & -hand).bit_length())
        for i in range(start+1, limit):
            if "\n" in self.gaps[i]:
                return i
        return limit

    def fits(self, offer, reply):
        a, b = offer
        i, j = reply
        return ((j < a or b < i) and self.left(a) == self.left(i)
                and self.right(b) == self.right(j) and self.words[i:j] != self.words[a:b])

    def here(self, offer, i):
        """Try only the current place. Every join must survive the exchange."""
        a, b = offer
        if a-1 <= i <= b or self.left(i) != self.left(a):
            return None
        for j in range(i+1, self.reach(i)+1):
            if self.fits(offer, (i, j)):
                return i, j
        return None

    def hear(self, piece, ask):
        a, b = piece
        sound = " ".join(self.cues[a:b]).split() if ask else []
        words = sound or self.words[a:b]
        return ("+" if len(words) == 1 else "-", words[-1][-1].lower())

    def decide(self, seat, offer, reply, french=False, machine=None):
        a, x = self.hear(offer, french)
        b, y = self.hear(reply, french)
        machine = machine or ("A" if x == y else "B")
        line = Line("other", a+b, dial(machine, a+b))
        self.bits[seat], wager = answer(self.bits[seat], line)
        if wager is None or wager.knobs == "--":
            return "pass"
        return "ask" if wager.knobs == "+-" else "take"

    def swap(self, offer, reply):
        a, b = offer
        c, d = reply
        # Keep both outside joins in place. Only interior punctuation travels.
        for tape, skip in ((self.words, 0), (self.cues, 0), (self.gaps, 1)):
            i, j, k, l = (a, b, c, d) if a < c else (c, d, a, b)
            first, last = tape[i+skip:j], tape[k+skip:l]
            tape[k+skip:l] = first
            tape[i+skip:j] = last
        # What was displaced is offered back at the original site.
        start = a if a < c else a+(b-a)-(d-c)
        return [start, start+(d-c)]


@dataclass
class Match(Tape):
    """The first press. Its archived positions keep their original clock."""

    offer: Optional[list[int]] = None

    def carry_into(self, new, carry):
        new.offer = carry(self.offer)

    def reply(self, start, step):
        n = len(self.words)
        for offset in range(min(n, LEAF)):
            reply = self.here(self.offer, (start + offset * step) % n)
            if reply:
                return reply
        return None

    def take(self, seat, reply):
        move = self.decide(seat, self.offer, reply)
        if move == "ask":
            move = self.decide(seat, self.offer, reply, french=True)
        return move == "take"

    def exchange(self, reply):
        self.offer = self.swap(self.offer, reply)

    def play_turns(self, turns):
        """One turn completes an offer or the search for a reply."""
        if turns < 0:
            raise ValueError("Give a nonnegative number of turns.")
        coin = strip()
        for _ in range(turns):
            seat = self.turn % 2
            start, step = self.at[seat], (1, -1)[seat]
            if self.offer is None:
                self.offer = [start, self.reach(start)]
            else:
                reply = self.reply(start, step)
                if reply and self.take(seat, reply):
                    self.exchange(reply)
                else:
                    self.offer = None
            stride = 1 if coin[self.turn % len(coin)] == "H" else 2
            self.at[seat] = (start + step*stride) % len(self.words)
            self.turn += 1

    play = play_turns
