"""Open two or three joins and solve for one incoming edge per exposed head."""
from collections import Counter
from fractions import Fraction
from functools import lru_cache

from experiments.press.match import WORD


@lru_cache(maxsize=16384)
def ends(text):
    """A word carries the following punctuation. Keep any opening quote too."""
    word = WORD.search(text)
    if word is None or WORD.search(text, word.end()):
        raise ValueError("Expected one word per piece of type.")
    return text[:word.end()], text[word.start():]


def join(left, right):
    return ends(left)[1] if left else "", ends(right)[0] if right else ""


def inventory(lines):
    """The first line has two page boundaries. Each other line closes on itself."""
    main, *rings = lines
    result = Counter(join(a, b) for a, b in zip([""] + main, main + [""]))
    for ring in rings:
        result.update(join(a, b) for a, b in zip(ring, ring[1:] + ring[:1]))
    return result


def newton(n):
    """Fix switch 0 at one. Each other switch starts at its old attachment.

    x_i=1 sends tail i to head i+1, x_i=0 keeps head i. At head i the
    multilinear extension of 'twice or missing' is a+b-2ab where a=x_(i-1)
    and b=x_i. Solve J dx = -F by forward substitution, omitting the
    equation at the pinned switch. Check that last head on the actual page.
    """
    if n not in (2, 3):
        raise ValueError("Use two cuts for a splice or three for an exchange.")
    x = (Fraction(1),) + (Fraction(0),) * (n - 1)
    yield x
    for _ in range(n - 1):
        delta = [0]
        for a, b in zip(x, x[1:]):
            residual = a + b - 2*a*b
            delta.append((-residual - (1-2*b)*delta[-1]) / (1-2*a))
        x = tuple(v+d for v, d in zip(x, delta))
        yield x
        if all(v in (0, 1) for v in x) and x == x[1:] + x[:1]:
            return
    raise ArithmeticError("The switches did not settle.")


def splice(lines, cuts, *, pinned=None):
    """Return the new lines and the fate of each old word address.

    Addresses name the word following a cut. Open three seams in a line
    or one seam in each of two lines. The first line is the main page.
    """
    cuts = sorted(cuts)
    if len(cuts) not in (2, 3) or len(set(cuts)) != len(cuts):
        raise ValueError("Use distinct cuts.")
    if len({r for r, i in cuts}) != (2 if len(cuts) == 2 else 1):
        raise ValueError("An exchange stays on one line. A splice joins two.")
    if any(not 0 <= r < len(lines) or not (1 if r == 0 else 0) <= i < len(lines[r]) for r, i in cuts):
        raise ValueError("A cut must be inside the page or on a ring.")
    start = 0 if pinned is None else cuts.index(pinned)
    around = cuts[start:] + cuts[:start]
    switches = tuple(newton(len(cuts)))[-1]
    targets = [around[(k+int(x)) % len(cuts)] for k, x in enumerate(switches)]

    def boundary(tails, heads):
        return Counter(join(lines[r][i-1], lines[s][j])
                       for (r, i), (s, j) in zip(tails, heads))

    if sorted(targets) != cuts or boundary(around, targets) != boundary(cuts, cuts):
        raise ValueError("The proposed wiring spends a different inventory.")

    # Walk the resulting paths. Re-address only the marks still in play.
    links = dict(zip(around, targets))
    roots = [(r, 0) for r in range(len(lines))]
    if len(cuts) == 2:
        roots.pop(cuts[1][0])
    out, address = [], {}
    for start in roots:
        line = []
        here = start
        while here not in address:
            r, i = here
            address[here] = (len(out), len(line))
            line.append(lines[r][i])
            if r == 0 and i+1 == len(lines[r]):
                break
            nxt = (r, (i+1) % len(lines[r]))
            here = links.get(nxt, nxt)
        out.append(line)
    if len(address) != sum(map(len, lines)):
        raise ValueError("The wiring left an unaccounted passage.")
    return out, address
