"""Three examinations of three impressions. The players see none of the scores."""
from collections import Counter
from math import fsum, log2
from statistics import median

from experiments.press.match import WORD, paragraphs, strip
from experiments.press.partition import lengths, partition


def pieces(text):
    """Each word keeps the punctuation and white space up to the next word."""
    starts = [match.start() for match in WORD.finditer(text)]
    if not starts:
        raise ValueError("An empty page cannot be cut.")
    starts[0] = 0
    return tuple(text[i:j] for i, j in zip(starts, starts[1:]+[len(text)]))


def reader(tapes):
    """One finger on every word in turn, indexed from zero into TABANRNG."""
    n = len(tapes[0])
    if tapes[0] == tapes[1] == tapes[2]:
        return n
    coin = strip()
    spans = []
    for limits in lengths(tapes):
        for center in range(n):
            i, end = center, center+1
            while end-i < n:
                head = coin[(center+end-i-1) % len(coin)] == "H"
                a, b = (i-1, end) if (head and i) or end == n else (i, end+1)
                if limits[a] < b-a:
                    break
                i, end = a, b
            spans.append(end-i)
    return median(spans)


def information(tapes, width=32):
    """Equal weight per impression. A window that doesn't fit has no reading."""
    if width < 1 or len(tapes) != 3:
        raise ValueError("Give three tapes and read at least one word.")
    # The language journeys can change the length of the manuscript.
    # Each impression still contributes one third of the mass.
    if len(set(map(len, tapes))) > 1:
        counts = [len(tape)-width+1 for tape in tapes]
        if min(counts) < 1:
            return None
        mass = Counter()
        parts = []
        for tape, n in zip(tapes, counts):
            windows = Counter(tape[i:i+width] for i in range(n))
            parts.append({w: k/n for w, k in windows.items()})
            mass.update(parts[-1])
        return fsum(p * log2(3*p/mass[w]) for part in parts for w, p in part.items()) / 3
    count = len(tapes[0])-width+1
    if count < 1:
        return None
    frequencies = [Counter(t[i:i+width] for i in range(count)) for t in tapes]
    total = sum(frequencies, Counter())
    return fsum(k * log2(3*k / total[g]) for freq in frequencies
                for g, k in freq.items()) / (3*count)


def examine(pages):
    texts = ["\n\n".join(paragraphs(page)) for page in pages]
    blocks, orders, lower = partition([pieces(text) for text in texts])
    words = [tuple(WORD.findall(text)) for text in texts]
    return dict(strips=["".join(b) for b in blocks], orders=orders,
                lower=lower, median=reader(words), bits32=information(words))
