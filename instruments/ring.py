"""Watch a game, or put a single slow sign back after a completed beat."""
from collections import Counter

from experiments.press.joins import inventory
from experiments.ring.game import Game


def run(game, beats, **rules):
    """Play in place. Score the two forecasts on exactly the same delivered offers."""
    initial = inventory(game.page.lines)
    events = Counter()
    slow = [p.slow for p in game.players]
    changes = [0, 0]
    decisions = early = scored = right = always_yes = 0

    def count(turn):
        nonlocal decisions, early, scored, right, always_yes
        events[turn.result] += 1
        for i, player in enumerate(game.players):
            changes[i] += player.slow != slow[i]
            slow[i] = player.slow
        for choice, limit in zip((turn.proposal, turn.reply), turn.limits):
            decisions += 1
            early += choice.heard < limit
        if turn.reply is not None and turn.proposal.forecast:
            scored += 1
            right += (turn.proposal.forecast > 0) == turn.reply.yes
            always_yes += turn.reply.yes

    start = game.page.beat
    game.play(beats, observe=count, **rules)
    if inventory(game.page.lines) != initial:
        raise ValueError("A join went missing.")
    return dict(start=start, stop=game.page.beat, events=dict(events), slow_changes=changes,
                decisions=decisions, early=early, scored=scored, right=right, always_yes=always_yes)


def probe(game, seat, change, beats, *, skip_fit=None, **rules):
    """Branch after the nth change. Give back just the earlier sign, then play on."""
    if seat not in (0, 1) or change < 1 or beats < 0:
        raise ValueError("Choose a seat, a change counting from one, and nonnegative beats.")
    if skip_fit is not None and not 1 <= skip_fit <= beats:
        raise ValueError("Skip a fit within the observation, counting beats from one.")
    a = Game.resume(game.record())
    b = None
    first = {}
    for n in range(1, beats+1):
        prior = a.players[seat].slow
        # Both still get to hear the answer. Suppress just its weight update.
        options = dict(rules, learn=False) if n == skip_fit else rules
        live = a.step(**options)
        if b is None:
            if prior != a.players[seat].slow:
                change -= 1
            if not change:
                b = Game.resume(a.record())
                b.players[seat].slow = prior
                first["restored"] = n
            continue

        other = b.step(**options)
        if live.result != other.result:
            first.setdefault("different_action", (n, live.result, other.result))
        if a.page.lines != b.page.lines:
            first.setdefault("different_paper", n)
        if all((p.fast, p.slow) == (q.fast, q.slow) for p, q in zip(a.players, b.players)):
            first.setdefault("same_neurons", n)
            if a.page == b.page:
                if a.players == b.players:
                    first["same_state"] = n
                    break
                first.setdefault("only_readouts_differ", n)
    return first
