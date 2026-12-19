"""The walking press. A beat buys a visit to one place on the tape."""

from dataclasses import dataclass, field
from typing import Optional

from experiments.press.match import LEAF, Tape, strip

CLOCKS = ("intercalary", "circuit")


@dataclass
class Walk(Tape):
    # 'turn' still indexes TABANRNG. A long stride spans two separate beats.
    midstride: bool = False
    hands: list[Optional[list[int]]] = field(default_factory=lambda: [None, None])
    left_to_walk: list[int] = field(default_factory=lambda: [0, 0])
    asker: Optional[int] = None
    delay: int = 0
    machine: Optional[str] = None
    clock: str = "intercalary"
    visits: list[int] = field(default_factory=lambda: [0, 0])

    def set_clock(self, clock):
        if clock not in CLOCKS:
            raise ValueError(f"Unknown walking clock {clock!r}.")
        self.clock = clock

    @classmethod
    def open(cls, english, french=None, *, clock="intercalary"):
        w = super().open(english, french)
        w.set_clock(clock)
        return w

    @classmethod
    def from_match(cls, m, *, clock="intercalary"):
        """Take over at an old impression, including a possible return offer."""
        w = cls(m.words.copy(), m.gaps.copy(), m.cues.copy(),
                m.at.copy(), m.bits.copy(), m.turn)
        w.set_clock(clock)
        if m.offer is not None:
            w.hold(1-m.turn % 2, m.offer)
        return w

    def carry_into(self, new, carry):
        new.clock, new.visits = self.clock, self.visits.copy()
        new.midstride = self.midstride
        new.asker, new.delay, new.machine = self.asker, self.delay, self.machine
        for seat, hand in enumerate(self.hands):
            new.hands[seat] = carry(hand)
            if new.hands[seat] is not None:
                new.left_to_walk[seat] = self.left_to_walk[seat]

    def hold(self, seat, piece):
        self.hands[seat] = list(piece) if piece else None
        self.left_to_walk[seat] = min(LEAF, len(self.words)) if piece else 0

    def ask(self, seat):
        # The old endings settle the machine. The two lengths will be read
        # from the hands at delivery. The messenger carries no English text.
        sounds = [self.hear(hand, True)[1] for hand in self.hands]
        self.machine = "A" if sounds[0] == sounds[1] else "B"
        self.asker = seat
        self.delay = sum(len(" ".join(self.cues[a:b]).split()) or b-a
                         for a, b in self.hands)

    def settle(self, seat, returning=False):
        offer, reply = self.hands[1-seat], self.hands[seat]
        move = self.decide(seat, offer, reply, french=returning, machine=self.machine)
        if move == "ask" and not returning:
            self.ask(seat)
            return
        # A late answer gets a hearing even if the two pieces no longer fit.
        displaced = None
        if move == "take" and self.fits(offer, reply):
            displaced = self.swap(offer, reply)
        self.hold(1-seat, None)
        self.hold(seat, displaced)
        self.asker = self.machine = None
        self.delay = 0

    def visit(self, seat):
        self.visits[seat] += 1
        i = self.at[seat]
        self.at[seat] = (i + (1, -1)[seat]) % len(self.words)
        # Each hand can keep one offer over a leaf of its own journey.
        # Finding an answer to the other player lets it go early.
        other = self.hands[1-seat]
        reply = self.here(other, i) if other else None
        if reply:
            self.hold(seat, reply)
        elif (self.clock == "intercalary" and self.asker is None
              and self.left_to_walk[seat] == 1 and self.hands[seat]
              and i == self.hands[seat][0]):
            # Back at the pickup on the very beat the offer expires.
            # Walk past empty-handed. The other player still gets their turn.
            self.hold(seat, None)
        elif self.left_to_walk[seat] <= 1:
            self.hold(seat, (i, self.reach(i)))
        else:
            self.left_to_walk[seat] -= 1

        if self.asker is not None:
            self.delay = max(0, self.delay-1)
            # An edit can empty a hand. An answer already delivered waits
            # for the next actual visit by that player.
            if not self.delay and all(self.hands):
                self.settle(self.asker, returning=True)
        elif reply:
            self.settle(seat)

    def play_beats(self, beats):
        """One beat visits one starting place, even halfway through a stride."""
        if beats < 0:
            raise ValueError("Give a nonnegative number of visits.")
        coin = strip()
        for _ in range(beats):
            self.visit(self.turn % 2)
            if self.midstride or coin[self.turn % len(coin)] == "H":
                self.turn += 1
                self.midstride = False
            else:
                self.midstride = True

    play = play_beats
