"""Let the two readers approach a join from opposite directions."""
from dataclasses import asdict, dataclass, field
from typing import Optional

from experiments.press.anneal import Page
from experiments.press.examine import pieces
from experiments.ring.player import Decision, Player, Readout, SIZE, sign


def window(line, cuts, seat, width, *, before_space=False):
    """Read towards the middle seam, never crossing an outer cut."""
    (_, a), (_, b), (_, c) = cuts
    if seat == 0:
        text = "".join(line[max(a, b-width):b])[-width:]
    else:
        # Turn the characters around before encoding any of them as UTF-8.
        text = "".join(line[b:min(c, b+width)])[:width][::-1]
    if before_space and len(text) > 1 and text.endswith(" "):
        return text[:-1]
    return text


@dataclass(frozen=True)
class Turn:
    result: str
    seat: Optional[int] = None
    proposal: Optional[Decision] = None
    reply: Optional[Decision] = None
    limits: tuple = ()


def restore(data):
    fast, slow = data["fast"], data["slow"]
    fit = Readout(**data["readout"])
    if (type(fast) is not int or not 0 <= fast < 256 or type(slow) is not int
            or slow not in (-1, 1) or type(fit.det) is not int or fit.det < 1
            or len(fit.adj) != SIZE
            or any(len(row) != SIZE or any(type(n) is not int for n in row)
                   for row in [fit.rhs, *fit.adj])):
        raise ValueError("Invalid player position.")
    return Player(fast, slow, fit)


@dataclass
class Game:
    page: Page
    width: int = 16
    players: tuple = field(default_factory=lambda: (Player(), Player()))

    def __post_init__(self):
        if type(self.width) is not int or self.width < 1:
            raise ValueError("Use a positive window width.")
        if len(self.page.lines) != 1:
            raise ValueError("Start with a continuous manuscript.")
        if len(self.players) != 2:
            raise ValueError("A game needs two players.")

    @classmethod
    def open(cls, text, width=16):
        return cls(Page([list(pieces(text))], {}, [-1, -1]), width)

    def record(self):
        return dict(page=self.page.record(), width=self.width,
                    players=[asdict(p) for p in self.players])

    @classmethod
    def resume(cls, record):
        return cls(Page.resume(record["page"]), record["width"],
                   tuple(restore(p) for p in record["players"]))

    def step(self, *, hold=False, learn=True, wait=False, before_space=False):
        """One clock decision. The other reader hears even a decision to stand."""
        at, cuts = self.page.call()
        if at is None:
            return Turn("no cut")
        if not cuts:
            self.page.finish(at, cuts)
            return Turn("release")

        seat = self.page.marks[at]
        a, b = self.players[seat], self.players[1-seat]
        line = self.page.lines[0]
        offer = window(line, cuts, seat, self.width, before_space=before_space)
        proposal = a.listen(offer, proposing=True, wait=wait)
        if not hold:
            b.observe(proposal.yes)
        if not proposal.yes:
            self.page.finish(at, cuts)
            return Turn("stand", seat, proposal, limits=(len(offer),))

        response = window(line, cuts, 1-seat, self.width, before_space=before_space)
        reply = b.listen(response, proposing=False, wait=wait)
        # The forecast and its correction use the state before hearing the reply.
        if learn:
            a.readout.learn(a.features(), sign(reply.yes))
        if not hold:
            a.observe(reply.yes)
        self.page.finish(at, cuts, 1-seat if reply.yes else None)
        return Turn("exchange" if reply.yes else "decline", seat, proposal, reply,
                    (len(offer), len(response)))

    def play(self, beats, *, observe=None, **rules):
        if beats < 0:
            raise ValueError("Use a nonnegative number of beats.")
        for _ in range(beats):
            turn = self.step(**rules)
            if observe:
                observe(turn)
        return self
