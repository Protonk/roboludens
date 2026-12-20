"""Eight simultaneous majority votes per byte. One more vote on hearing a move."""
from dataclasses import dataclass, field


def tick(state, byte):
    """Cell i hears old cell i-1 and input bits i and i+1, modulo eight."""
    previous = ((state << 1) | (state >> 7)) & 255
    adjacent = (byte >> 1) | ((byte & 1) << 7)
    return (previous & byte) | (previous & adjacent) | (byte & adjacent)


def hear(state, character):
    for byte in character.encode("utf-8"):
        state = tick(state, byte)
    return state


def trace(text):
    """Count possible fast states after each character, including the start."""
    states = set(range(256))
    yield len(states)
    for character in text:
        states = {hear(s, character) for s in states}
        yield len(states)


def sign(positive):
    return 1 if positive else -1


def bit(state, i):
    return sign(state & (1 << i))


def dot(a, b):
    return sum(x*y for x, y in zip(a, b))


SIZE = 10  # Eight fast signs, the slow sign and a constant.


@dataclass
class Readout:
    """Fit the other player's reply by recursive least squares, exactly.

    For G = I + sum(xx'), store its inverse as adj/det and rhs = sum(xy).
    The ridge term makes G positive definite even before the first reply.
    No previous windows or labels need to be retained.
    """
    adj: list = field(default_factory=lambda: [[int(i == j) for j in range(SIZE)]
                                               for i in range(SIZE)])
    det: int = 1
    rhs: list = field(default_factory=lambda: [0]*SIZE)

    def predict(self, x):
        numerator = sum(v*dot(row, self.rhs) for v, row in zip(x, self.adj))
        return sign(numerator > 0) if numerator else 0

    def learn(self, x, reply):
        self._update(x, reply, 1)

    def forget(self, x, reply):
        """Remove one recorded answer. Its owner keeps the receipt until use."""
        self._update(x, reply, -1)

    def _update(self, x, reply, change):
        # Rank-one inverse update with the new determinant as common denominator.
        u = [dot(row, x) for row in self.adj]
        det = self.det + change*dot(x, u)
        if det < 1:
            raise ValueError("Cannot remove this observation from the fit.")
        self.adj = [[(det*p - change*a*b)//self.det for p, b in zip(row, u)]
                    for row, a in zip(self.adj, u)]
        self.det = det
        self.rhs = [r + change*reply*v for r, v in zip(self.rhs, x)]


@dataclass(frozen=True)
class Decision:
    yes: bool
    heard: int
    forecast: int


@dataclass
class Player:
    fast: int = 0
    slow: int = -1
    readout: Readout = field(default_factory=Readout)

    def features(self):
        return tuple(bit(self.fast, i) for i in range(8)) + (self.slow, 1)

    def listen(self, window, *, proposing, wait=False):
        """Commit at the first raised hand or on reaching the edge."""
        if not window:
            raise ValueError("A window needs at least one character.")
        for n, character in enumerate(window, 1):
            self.fast = hear(self.fast, character)
            if not wait and sum(bit(self.fast, i) for i in (0, 2, 6)) > 0:
                break
        x = self.features()
        forecast = self.readout.predict(x) if proposing else 0
        vote = x[1] + x[3] + x[5] + x[7] + self.slow
        return Decision(vote + 2*forecast > 0, n, forecast)

    def observe(self, yes):
        """Only an action by the other player calls this neuron."""
        self.slow = sign(self.slow + bit(self.fast, 4) + sign(yes) > 0)
