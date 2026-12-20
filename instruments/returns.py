"""Count possible histories. Keep the truth of an answer separate from its delivery."""
from collections import Counter, defaultdict
from dataclasses import dataclass

from experiments.press.match import WORD


def windows(page, width):
    """An unordered record, including repetitions. No positions or elapsed time."""
    if width < 1:
        raise ValueError("Use a positive window width.")
    words = WORD.findall(page.paper()[0])
    return Counter(zip(*(words[i:] for i in range(width))))


def partition(pages, width):
    """Group rows exactly by the change from the first bag. No numerical digest."""
    baseline = windows(pages[0], width)
    groups = defaultdict(list)
    for row, page in enumerate(pages):
        bag = windows(page, width)
        change = (frozenset((bag-baseline).items()), frozenset((baseline-bag).items()))
        groups[change].append(row)
    return list(groups.values())


def common_actions(allowed):
    """An action must work on every remaining row under the same order."""
    if not allowed:
        raise ValueError("The record must be attainable.")
    return set.intersection(*(set(row) for row in allowed))


@dataclass(frozen=True)
class Record:
    # An entry for every legal nomination, including coincident pages.
    rows: tuple

    def __post_init__(self):
        if not self.rows or len(set(self.rows)) != len(self.rows):
            raise ValueError("A record needs distinct, reachable rows.")

    def answers(self, replies):
        return Counter(replies[i] for i in self.rows)

    def receive(self, replies, delivered):
        return Record(tuple(i for i in self.rows if replies[i] == delivered))

    def handoff_bits(self, menus):
        """Minimum fixed length for all late questions on this one public record."""
        signatures = {tuple(replies[i] for replies in menus) for i in self.rows}
        return (len(signatures)-1).bit_length()

    def shift(self, row, steps):
        """Change the private row at a fixed return. A full turn undoes itself."""
        return self.rows[(self.rows.index(row)+steps) % len(self.rows)]
