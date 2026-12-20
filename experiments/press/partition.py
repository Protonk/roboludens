"""Cut three tapes into one multiset of strips. Endpoints are half open."""
from collections import Counter, defaultdict
from itertools import product


def _matches(a, b):
    # Only the next row of the common-substring table is needed.
    places = defaultdict(list)
    for j, word in enumerate(b):
        places[word].append(j)
    row = {}
    lengths = [0] * len(a)
    for i in reversed(range(len(a))):
        row = {j: 1 + row.get(j+1, 0) for j in places[a[i]]}
        lengths[i] = max(row.values(), default=0)
    return lengths


def lengths(tapes):
    """At each start, how far can I read and still occur on all three tapes?"""
    return [list(map(min, _matches(a, tapes[i-1]), _matches(a, tapes[i-2])))
            for i, a in enumerate(tapes)]


def _least(limits):
    # Ignore reuse of the same occurrence for now. Taking the longest
    # possible prefix is optimal here: any overlapping next strip can
    # be shortened from the left. This gives a lower bound on a real cut.
    d = [0] * (len(limits)+1)
    for i in reversed(range(len(limits))):
        d[i] = 1 + d[i+limits[i]]
    return d


def _edges(tape, limits, least, size, spend):
    """Index every possible strip by contents and slot in a size-piece cut."""
    edges = defaultdict(list)
    starts = {0}
    n = len(tape)
    for slot in range(size):
        left = size-slot-1
        following = set()
        for i in sorted(starts):
            end = min(n-left, i+limits[i])
            for j in range(end, i, -1):
                if least[j] > left:
                    break
                spend(j-i)
                edges[tape[i:j]].append((slot, i, j))
                following.add(j)
        starts = following
    return edges


def _cover(indexes, size, spend):
    # A row occupies one slot on each tape. Neighbouring slots have to
    # agree on their cut. Branch first on the slot with fewest choices.
    cells = {(p, s): [] for p in range(3) for s in range(size)}
    for block, occurrences in indexes[0].items():
        for row in product(occurrences, indexes[1].get(block, ()), indexes[2].get(block, ())):
            spend(1)
            for p, (slot, _, _) in enumerate(row):
                cells[p, slot].append(row)

    stack = [(set(cells), {}, [])]
    while stack:
        free, cuts, chosen = stack.pop()
        if not free:
            return chosen
        best = None
        for cell in sorted(free):
            options = []
            spend(len(cells[cell]))
            for row in cells[cell]:
                if all((p, s) in free and cuts.get((p, s), i) == i
                       and cuts.get((p, s+1), j) == j
                       for p, (s, i, j) in enumerate(row)):
                    options.append(row)
            if best is None or len(options) < len(best):
                best = options
            if not best:
                break
        for row in reversed(best):
            spend(len(free))
            rest, fixed = free.copy(), cuts.copy()
            for p, (s, i, j) in enumerate(row):
                rest.remove((p, s))
                fixed[p, s], fixed[p, s+1] = i, j
            stack.append((rest, fixed, chosen+[row]))
    return None


def _by_occurrence(tapes):
    """A feasible cut even when the exact search runs out of room."""
    places = []
    for tape in tapes:
        index = defaultdict(list)
        for i, word in reversed(list(enumerate(tape))):
            index[word].append(i)
        places.append(index)
    rows = []
    for word in tapes[0]:
        starts = [index[word].pop() for index in places]
        if rows and all(rows[-1][p][2] == i for p, i in enumerate(starts)):
            rows[-1] = [(0, a, b+1) for _, a, b in rows[-1]]
        else:
            rows.append([(0, i, i+1) for i in starts])
    return rows


class _Limit(Exception):
    pass


def partition(tapes, *, budget=2_000_000):
    """Return blocks, three orders and a proved lower bound on block count."""
    if len(tapes) != 3 or not all(tapes) or not Counter(tapes[0]) == Counter(tapes[1]) == Counter(tapes[2]):
        raise ValueError("Give three nonempty tapes with the same inventory.")
    # Resolve ties independently of who had which cover.
    labels = sorted(range(3), key=tapes.__getitem__)
    source = [tuple(tapes[i]) for i in labels]
    rows = _by_occurrence(source)
    lower = 1
    if len(rows) > 1:
        limits = lengths(source)
        least = [_least(l) for l in limits]
        lower = max(d[0] for d in least)

        def spend(cost):
            nonlocal budget
            budget -= cost
            if budget < 0:
                raise _Limit

        try:
            while lower < len(rows):
                indexes = [_edges(t, l, d, lower, spend)
                           for t, l, d in zip(source, limits, least)]
                solution = _cover(indexes, lower, spend)
                if solution is not None:
                    rows = solution
                    break
                lower += 1
        except _Limit:
            pass  # Keep the feasible partition. Never report it as a minimum.

    rows.sort(key=lambda row: row[0][1])
    blocks = [source[0][i:j] for (_, i, j), _, _ in rows]
    orders = [None] * 3
    for p, label in enumerate(labels):
        order = sorted(range(len(rows)), key=lambda r: rows[r][p][1])
        if tuple(w for r in order for w in blocks[r]) != source[p]:
            raise AssertionError("The cut did not reproduce an impression.")
        orders[label] = order
    return blocks, orders, lower
