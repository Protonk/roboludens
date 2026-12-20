"""Read the remaining inventory after a placement. Players never see this graph."""
from collections import defaultdict

from experiments.press.strips import Game


def can_finish(game):
    """Is there any ordering of the loose strips that closes these two ends?

    Strips go from starts to ends. Joins go from ends to starts. The
    inventory balances all degrees except at the two hands, so an Euler
    trail exists exactly when every edge is in one undirected component.
    """
    if game.status == "complete":
        return True
    graph = defaultdict(set)

    def connect(a, b):
        graph[a].add(b)
        graph[b].add(a)

    for left, right in game.joins.elements():
        connect(("end", left), ("start", right))
    for i in game.loose:
        piece = game.pieces[i]
        connect(("start", piece.start), ("end", piece.end))

    left, right = game.ends()
    pending = [("end", left)]
    seen = set()
    while pending:
        vertex = pending.pop()
        if vertex not in seen:
            seen.add(vertex)
            pending.extend(graph[vertex] - seen)
    return ("start", right) in seen and set(graph) <= seen


def first_break(cut, history):
    """Locate the first impossible remainder on a fresh replay."""
    game = Game(cut["strips"], cut["joins"])
    for n, move in enumerate(history, 1):
        game.step()
        if game.history[-1] != move:
            raise ValueError("The placement does not replay.")
        if not can_finish(game):
            return n
    return None
