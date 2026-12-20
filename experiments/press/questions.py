"""Make questions from a public impression, before choosing a private row."""
from bisect import bisect_right
from collections import defaultdict
from itertools import combinations, product

from experiments.press.examine import pieces
from experiments.press.joins import join
from experiments.press.match import WORD
from experiments.press.partition import _matches
from experiments.press.quotations import occurrences


def nominations(page, quotations):
    """Use joins inside both readers' excerpts, retaining spaces and punctuation."""
    if len(page.lines) != 1:
        raise ValueError("Start with a continuous manuscript.")
    line, = page.lines
    text = page.paper()[0]
    keys = [None] + [join(a, b) for a, b in zip(line, line[1:])]
    shared = []
    for excerpt in quotations:
        shared.append({key for start, stop in occurrences(text, excerpt)
                       for key in keys[start+1:stop]})
    cuts = [cuts for key in set.intersection(*shared)
            for cuts in combinations((i for i, v in enumerate(keys) if v == key), 3)]
    if not cuts:
        raise ValueError("No shared join occurs in three places.")
    return sorted(cuts)


def questions(text, reader, count=3):
    """A hand reaches as far as the same words run in the returning English.

    In order of decreasing reach, then reading order, pair each free hand
    with the first disjoint hand admitting an intervening cut. The returned
    English determines the reach. The punctuation comes from the table.
    """
    line = pieces(text)
    reaches = _matches(WORD.findall(text), WORD.findall(reader))
    runs = sorted(((i, i+n) for i, n in enumerate(reaches)
                   if n and (not i or reaches[i-1] <= n)),
                  key=lambda run: (run[0]-run[1], run[0]))
    groups = defaultdict(list)
    edges = [None]
    for i in range(1, len(line)):
        edges.append(join(line[i-1], line[i]))
        for side, key in enumerate(edges[i]):
            groups[side, key].append(i)

    def fits(left, right):
        if left[1]+1 >= right[0]:
            return False
        for a, c in product(left, right):
            if not a or c == len(line):
                continue
            for side, key in enumerate(edges[a]):
                if edges[c][side] == key:
                    sites = groups[side, key]
                    j = bisect_right(sites, left[1])
                    if j < len(sites) and sites[j] < right[0]:
                        return True
        return False

    def excerpt(run):
        return "".join(line[slice(*run)]).strip()

    used, menu = set(), []
    for i, x in enumerate(runs):
        if x in used:
            continue
        for y in runs[i+1:]:
            if y in used:
                continue
            left, right = sorted((x, y))
            if fits(left, right):
                pair = excerpt(left), excerpt(right)
                if pair in menu:
                    continue
                menu.append(pair)
                used.update((x, y))
                break
        if len(menu) == count:
            break
    return menu
