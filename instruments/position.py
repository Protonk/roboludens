"""A portable position contains only data. No file or Git history is needed."""

from collections import Counter
from dataclasses import asdict
import json
from pathlib import Path

from experiments.press.match import LEAF, WORD, Match
from experiments.press.walk import CLOCKS, POLICIES, Walk

FORMAT = "robo-ludens/1"
RULES = {"match": Match, "walk": Walk}
GROUPS = {
    "bits": ("bits",),
    "hands": ("offer", "hands", "left_to_walk"),
    "places": ("at",),
    "question": ("asker", "machine", "delay"),
    "french": ("cues", "names"),
    "time": ("turn", "midstride", "visits"),
}


def dumps(game, *, omit=()):
    """Omitted fields are absent from the delivery, including coupled counters."""
    data = asdict(game)
    if data.get("policy") == "original":
        data.pop("policy")
    if not data.get("names"):
        data.pop("names", None)
    for group in omit:
        if group not in GROUPS:
            raise ValueError(f"Unknown omission {group!r}.")
        for field in GROUPS[group]:
            data.pop(field, None)
    # One line per field keeps a small position readable in a diff.
    header = dict(format=FORMAT, rules="walk" if isinstance(game, Walk) else "match")
    lines = [f'  "{k}": {json.dumps(v, ensure_ascii=False)}' for k, v in {**header, **data}.items()]
    return "{\n" + ",\n".join(lines) + "\n}\n"


def _integer(x, low=0):
    return type(x) is int and x >= low


def _pair(values, check):
    return isinstance(values, list) and len(values) == 2 and all(map(check, values))


def _require(condition, field):
    if not condition:
        raise ValueError(f"Invalid position field {field!r}.")


def loads(text):
    data = json.loads(text)
    _require(isinstance(data, dict) and data.pop("format", None) == FORMAT, "format")
    kind = data.pop("rules", None)
    _require(kind in ("walk", "match"), "rules")
    cls = RULES[kind]
    _require(data.keys() <= cls.__dataclass_fields__.keys(), "field names")
    words = data.get("words")
    _require(isinstance(words, list) and len(words) >= 2 and
             all(isinstance(w, str) and WORD.fullmatch(w) for w in words), "words")
    n = len(words)
    gaps = data.get("gaps")
    _require(isinstance(gaps, list) and len(gaps) == n+1 and
             all(isinstance(g, str) and not WORD.search(g) for g in gaps), "gaps")
    data.setdefault("at", [0, n-1])
    data.setdefault("bits", [-1, -1])
    data.setdefault("cues", [""]*n)
    game = cls(**data)
    _require(isinstance(game.cues, list) and len(game.cues) == n and
             all(isinstance(c, str) for c in game.cues), "cues")
    _require(_pair(game.at, lambda i: _integer(i) and i < n), "at")
    _require(_pair(game.bits, lambda b: type(b) is int and b in (-1, 1)), "bits")
    _require(_integer(game.turn), "turn")

    def piece(span):
        return span is None or (_pair(span, _integer) and span[0] < span[1] <= n
                                and all("\n" not in g for g in gaps[span[0]+1:span[1]]))

    if kind == "match":
        _require(piece(game.offer), "offer")
        return game
    _require(game.clock in CLOCKS, "clock")
    _require(game.policy in POLICIES, "policy")
    counts = Counter(words)
    _require(isinstance(game.names, list) and
             (game.policy == "names" or not game.names) and
             all(isinstance(w, str) and counts[w] == 1 and w[0].isupper()
                 for w in game.names) and len(set(game.names)) == len(game.names), "names")
    _require(type(game.midstride) is bool, "midstride")
    _require(_pair(game.visits, _integer), "visits")
    _require(_pair(game.hands, piece), "hands")
    _require(_pair(game.left_to_walk, _integer) and
             all((life == 0 if hand is None else 0 < life <= LEAF)
                 for hand, life in zip(game.hands, game.left_to_walk)), "left_to_walk")
    _require(_integer(game.delay), "delay")
    if game.asker is None:
        _require(game.machine is None and game.delay == 0, "question")
    else:
        _require(_integer(game.asker) and game.asker < 2 and game.machine in ("A", "B"), "question")
    return game


def load(path):
    return loads(Path(path).read_text(encoding="utf-8"))


def save(game, path, *, omit=()):
    data = dumps(game, omit=omit)
    loads(data)  # Check the delivery before creating its file.
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("x", encoding="utf-8") as f:
        f.write(data)


def branch(game, *, forget=(), text=None):
    """A separate continuation. Retained French travels with surviving words."""
    new = loads(dumps(game, omit=forget))
    return new if text is None else new.revise(text)
