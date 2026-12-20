"""Two letters can travel while a paragraph changes language."""
from collections import Counter
from dataclasses import asdict, dataclass, field
import re
from typing import Optional

from experiments.press.match import strip
from experiments.ring.game import restore
from experiments.ring.player import Player, sign


LETTERS = re.compile(r"[^\W\d_]+")


def render(words, gaps):
    return "".join(g+w for g, w in zip(gaps, words)) + gaps[-1]


def touch(a, b):
    """Exchange the predecessors of matching ends. A second touch undoes it."""
    if min(len(a), len(b)) < 3 or a[-2:] != b[-2:]:
        return a, b
    return a[:-3]+b[-3]+a[-2:], b[:-3]+a[-3]+b[-2:]


@dataclass
class Parcel:
    number: int
    letters: str
    giver: int
    place: int  # The current word. Only a completed give sets this to -1.
    deliveries: int = 0

    def __post_init__(self):
        if (self.number < 1 or len(self.letters) != 2 or not self.letters.isalpha()
                or self.giver not in (0, 1) or self.place < -1 or self.deliveries < 0):
            raise ValueError("Invalid pair of letters.")

    @property
    def gift(self):
        return self.deliveries >= 2

    def give(self, words, place, seat):
        if (seat != self.giver or not 0 <= place < len(words) or place != self.place
                or len(words[place]) < 3 or not words[place].endswith(self.letters)):
            raise ValueError("These letters are not in this player's keeping.")
        words[place] = words[place][:-2]
        self.place = -1

    def receive(self, words, place, seat):
        if self.place != -1 or seat != 1-self.giver or not 0 <= place < len(words):
            raise ValueError("Only the other player can take delivery.")
        words[place] += self.letters
        self.place = place
        self.giver = seat
        self.deliveries += 1


def partner(words, source, direction):
    """At the exposed end, look for the next matching pair in reading order."""
    first = None
    for n in range(1, len(words)):
        i = (source + n*direction) % len(words)
        if len(words[i]) < 3:
            continue
        if first is None:
            first = i
        if words[source][-2:] == words[i][-2:]:
            return i
    return first


@dataclass
class Passage:
    players: tuple = field(default_factory=lambda: (Player(), Player()))
    beat: int = 0
    cursor: int = 0
    issued: int = 0
    parcel: Optional[Parcel] = None
    travelling: bool = False

    def tick(self, tape=None):
        if tape is None:
            tape = strip()
        self.cursor += 1 if tape[self.beat % len(tape)] == "H" else 2
        self.beat += 1

    def event(self, action, seat, place, word, **details):
        p = self.parcel
        return dict(beat=self.beat, action=action, number=p.number, letters=p.letters,
                    seat=seat, place=place, word=word, **details)

    def record(self):
        return dict(beat=self.beat, cursor=self.cursor, issued=self.issued, travelling=self.travelling,
                    players=[asdict(p) for p in self.players],
                    parcel=asdict(self.parcel) if self.parcel else None)

    @classmethod
    def resume(cls, record):
        parcel = record["parcel"]
        state = cls(tuple(restore(p) for p in record["players"]), record["beat"],
                    record["cursor"], record["issued"], Parcel(**parcel) if parcel else None,
                    record["travelling"])
        if (len(state.players) != 2 or min(state.beat, state.cursor, state.issued) < 0
                or state.parcel and (state.parcel.number != state.issued
                                     or (state.parcel.place == -1) != state.travelling)):
            raise ValueError("Invalid handover.")
        return state

    def leave(self, text, seat, *, early=False):
        """One local transfer. The recipient can send the very same pair onward."""
        if self.travelling:
            raise ValueError("Finish the journey first.")
        if seat not in (0, 1):
            raise ValueError("Choose one of the two players.")
        words, gaps = LETTERS.findall(text), LETTERS.split(text)
        sites = [i for i, w in enumerate(words) if len(w) >= 5]
        if self.parcel:
            place = self.parcel.place
            if not 0 <= place < len(words) or not words[place].endswith(self.parcel.letters):
                raise ValueError("The received pair has moved.")
        self.tick()
        self.travelling = True
        events = []
        if not sites or sum(len(w) >= 3 for w in words) < 2:
            # No other word available. All letters stay in the translator's copy.
            self.parcel = None
            self.tick()
            self.tick()
            return text, events
        if self.parcel:
            seat, i = self.parcel.giver, self.parcel.place
        else:
            i = sites[self.cursor % len(sites)]
            self.issued += 1
            self.parcel = Parcel(self.issued, words[i][-2:], seat, i)

        parcel = self.parcel
        a, b = self.players[seat], self.players[1-seat]
        proposal = a.listen(words[i][-3:], proposing=True)
        events.append(self.event("give", seat, i, words[i], signal=asdict(proposal)))
        parcel.give(words, i, seat)
        j = partner(words, i, 1 if seat == 0 else -1)
        if j is None:
            raise ValueError("The paragraph needs another receiving word.")
        self.tick()
        b.observe(proposal.yes)
        before = [words[i], words[j]]
        if proposal.yes and not early:
            words[i], words[j] = touch(*before)
        changed = before != [words[i], words[j]]
        parcel.receive(words, j, 1-seat)
        reply = b.listen(words[j][-3:], proposing=False)
        events.append(self.event("receive", 1-seat, j, words[j], pair=before,
                                 waited=proposal.yes and not early, exchanged=changed,
                                 signal=asdict(reply)))
        a.readout.learn(a.features(), sign(reply.yes))
        a.observe(reply.yes)
        self.tick()
        if reply.yes:
            events.append(self.event("give", 1-seat, j, words[j]))
            parcel.give(words, j, 1-seat)
        else:
            self.parcel = None
        departure = render(words, gaps)
        if Counter(text) != Counter(departure + (parcel.letters if reply.yes else "")):
            raise ValueError("Letters went missing before departure.")
        return departure, events

    def arrive(self, translated):
        """Only the translator may change the inventory between banks."""
        if not self.travelling:
            raise ValueError("Nothing is travelling.")
        parcel = self.parcel
        if parcel is None:
            self.tick()
            self.travelling = False
            return translated, []
        if parcel.place != -1:
            raise ValueError("Already delivered.")
        words, gaps = LETTERS.findall(translated), LETTERS.split(translated)
        sites = [i for i, w in enumerate(words) if len(w) >= 3]
        if not sites:
            raise ValueError("No receiving word. Keep the letters in transit.")
        self.tick()
        i = sites[self.cursor % len(sites)]
        seat = 1-parcel.giver
        parcel.receive(words, i, seat)
        arrival = render(words, gaps)
        if Counter(arrival) != Counter(translated+parcel.letters):
            raise ValueError("Letters went missing at delivery.")
        self.travelling = False
        return arrival, [self.event("receive", seat, i, words[i])]
