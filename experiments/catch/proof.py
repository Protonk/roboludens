"""A first English proof. The players can only hear whether a word comes back.

The fragments, pairings, menus and surrounding English are editorial choices.
The two unmodified players from again.py see just the previous settings and
dial. Each reply revises the current pair and opens the next one. A refusal
leaves the pair unset. Read the proof in page order whichever pair goes first.
"""

import argparse
import re
from dataclasses import dataclass, replace
from typing import Optional

from experiments.table.again import answer
from experiments.table.table import LOW, Line, Wager, dial


# Roland Barthes, Le monde où l’on catche, in Mythologies, pp. 13, 21.
# https://web-facstaff.sas.upenn.edu/~cavitch/pdf-library/Barthes_Mythologies.pdf
# The brackets and cuts are mine. Only the marked words go to the dealer.
TITLE = "The World Where We Wrestle"
EPIGRAPH = "… the emphatic truth of gesture on life’s great occasions.    — Baudelaire"
SOURCE = (
    "La [vertu] du catch, c’est d’être un [spectacle] excessif.",
    "… la première [vertu] du [spectacle] …",
    "… son [partenaire] … la pause officielle … l’[adversaire] …",
)
ENGLISH = (
    "Wrestling has the {v0} of being a {s0} that goes too far. "
    "It has the emphasis the theatres of antiquity must have had. "
    "And for that matter wrestling is an open-air spectacle. "
    "The circus and the arena can do without the sky (a romantic luxury "
    "reserved for society fêtes). What matters is the thick sheet of light "
    "falling straight down. Even in the depths of the grimiest halls in Paris, "
    "wrestling belongs with the great spectacles of the sun, Greek theatre "
    "and the bullfight. Here as there, a light without shadows leaves feeling "
    "nowhere to hide.",
    "… the crowd surrenders to the first {v1} of the {s1}, which is to do "
    "away with every motive and every consequence …",
    "… refusing to shake his {h0}’s hand before or after the bout, taking "
    "advantage of the official break to come at his {h1} again from behind …",
)


@dataclass(frozen=True)
class Pair:
    key: str
    french: tuple[str, str]
    english: tuple[str, str]  # + and −, respectively, at either occurrence

    def read(self, knobs):
        machine = "A" if self.french[0] == self.french[1] else "B"
        return dial(machine, knobs)

    def words(self, knobs):
        if knobs is None:
            return ("____", "____")
        return tuple(self.english[k == "-"] for k in knobs)


def cards(source=SOURCE, *, handshake=False):
    (v0, s0), (v1, s1), (h0, h1) = (re.findall(r"\[([^\]]+)\]", s) for s in source)
    v = Pair("v", (v0, v1), ("virtue", "merit"))
    s = Pair("s", (s0, s1), ("spectacle", "show"))
    h = Pair("h", (h0, h1), ("opponent", "partner"))
    return (h, v, s) if handshake else (v, s, h)


@dataclass(frozen=True)
class Exchange:
    pair: Pair
    visible: tuple[str, str]
    offer: Line
    reader: str
    before: int
    after: int
    reply: Optional[Wager]

    @property
    def setting(self):
        return self.reply.knobs if self.reply else None


def play(pairs, opening="++", *, last=None):
    if last is not None and last < 1:
        raise ValueError("Show at least one letter.")
    bits = {"Double": -1, "Gambler": -1}
    writer, reader = "Double", "Gambler"
    bet = Wager(opening, LOW)
    bet.check()
    book = []
    for pair in pairs:
        seen = pair.french if last is None else tuple(w[-last:] for w in pair.french)
        offer = Line(writer, bet.knobs, replace(pair, french=seen).read(bet.knobs))
        old = bits[reader]
        bits[reader], bet = answer(old, offer)
        book.append(Exchange(pair, seen, offer, reader, old, bits[reader], bet))
        if bet is None:
            break
        writer, reader = reader, writer
    return tuple(book)


def proof(book, *, mirror=False, offers=False):
    words = {key + i: "____" for key in "vsh" for i in "01"}
    for x in book:
        pair = x.pair
        if mirror and pair.key == "h":
            pair = replace(pair, english=pair.english[::-1])
        for i, word in enumerate(pair.words(x.offer.knobs if offers else x.setting)):
            words[pair.key + str(i)] = word
    return tuple(line.format(**words) for line in ENGLISH)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--last", type=int, metavar="N", help="compare the last N letters")
    parser.add_argument("--handshake", action="store_true", help="start at the handshake")
    parser.add_argument("--minus", action="store_true", help="open with two minus signs")
    parser.add_argument("--mirror", action="store_true", help="exchange partner and opponent")
    parser.add_argument("--offers", action="store_true", help="print the incoming words")
    parser.add_argument("--trace", action="store_true", help="show the players’ receipts")
    args = parser.parse_args()
    if args.last is not None and args.last < 1:
        parser.error("Show at least one letter.")
    book = play(cards(handshake=args.handshake), "--" if args.minus else "++", last=args.last)
    lines = proof(book, mirror=args.mirror, offers=args.offers)
    print(f"{TITLE}\n{EPIGRAPH}\n")
    for french, english in zip(SOURCE, lines):
        print(f"{french}\n{english}\n")
    if args.trace:
        for x in book:
            print(f"{' / '.join(x.visible):24}  {x.offer.player:7} {x.offer.knobs}  "
                  f"{str(x.offer.reading):5}  {x.reader:7} {x.before:+} → {x.after:+}  "
                  f"{x.setting or 'declines'}")


if __name__ == "__main__":
    main()
