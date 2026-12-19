"""An observer can follow a copy. The players never receive the observations."""

from collections import Counter
from dataclasses import asdict

from experiments.press.match import Match
from experiments.press.walk import Walk

NAMES = ("Double", "Gambler")


def piece(game, span):
    """Render the original punctuation inside a half-open interval."""
    if span is None:
        return "empty"
    a, b = span
    text = game.words[a] + "".join(game.gaps[i]+game.words[i] for i in range(a+1, b))
    return f"“{text}”"


def reading(game):
    """Count completed strides separately from a decision already in progress."""
    walking = isinstance(game, Walk)
    halfway = walking and game.midstride
    lines = [
        f"Clock   {game.clock if walking else 'match'}",
        f"TABANRNG decisions used   {game.turn + int(halfway)}",
        f"Completed strides        {game.turn}",
        f"Next   {NAMES[game.turn % 2]}" + ("   second beat of this stride" if halfway else ""),
    ]
    if walking:
        lines.append(f"Visits since handover   {sum(game.visits)}")
    for seat, name in enumerate(NAMES):
        line = f"{name:<8}  next word {game.at[seat]+1}   bit {game.bits[seat]:+}"
        if walking:
            hand = game.hands[seat]
            line += f"   visits {game.visits[seat]}   hand {piece(game, hand)}"
            if hand:
                line += f"   renewal in {game.left_to_walk[seat]} own visits"
        lines.append(line)
    if walking and game.asker is not None:
        wait = f"{game.delay} beats left" if game.delay else "waiting for two occupied hands"
        lines.append(f"French requested by {NAMES[game.asker]}   {wait}")
    elif not walking and game.offer:
        lines.append(f"Offered by {NAMES[1-game.turn % 2]}   {piece(game, game.offer)}")
    return "\n".join(lines)


def possible(game):
    """Find one legal pair anywhere, independent of reach and the clock.

    Visit spans in order of ending. For a pair of joins we need the first
    span and the earliest one with different words. At least one of those
    two will differ from any later candidate.
    """
    left = [game.left(i) for i in range(len(game.words))]
    counts = Counter(left)
    seen = {}
    first = 0
    for end in range(1, len(game.words)+1):
        if "\n" in game.gaps[end-1]:
            first = end-1
        right = game.right(end)
        for start in range(end-1, first-1, -1):
            if counts[left[start]] < 2:
                continue
            prior = seen.setdefault((left[start], right), [])
            for span in prior:
                if game.fits(span, (start, end)):
                    return span, (start, end)
            if not prior or (len(prior) == 1 and
                             game.words[slice(*prior[0])] != game.words[start:end]):
                prior.append((start, end))
    return None


def possibility(game):
    pair = possible(game)
    if pair is None:
        return "No pair on this page preserves both joins, even with unlimited reach."
    first, second = pair
    return (f"Fits, ignoring time and reach   {piece(game, first)} at word {first[0]+1}"
            f"   ↔   {piece(game, second)} at word {second[0]+1}")


class _Witness:
    """Listen on the way in and out of the same methods used during play."""

    def here(self, offer, i):
        reply = super().here(offer, i)
        if reply:
            self.counts["encounters"] += 1
            if self.report:
                self.report(f"{self.now}   {piece(self, offer)}   ↔   {piece(self, reply)}")
        return reply

    def decide(self, seat, offer, reply, french=False, machine=None):
        old = self.bits[seat]
        ordered = self.in_order(offer, reply) if getattr(self, "names", []) else None
        if ordered is not None:
            self.counts["comparisons" if french else "name_requests"] += 1
            if french and ordered:
                self.counts["vetoes"] += 1
        move = super().decide(seat, offer, reply, french, machine)
        self.counts["decisions"] += 1
        if french:
            self.counts["returns"] += 1
        elif move == "ask":
            self.counts["questions"] += 1
        if self.bits[seat] != old:
            self.counts["changes"] += 1
        if self.report:
            action = move
            if french and move == "ask":
                action = "ask again (pass)"
            elif move == "take" and not self.fits(offer, reply):
                action = "take (no longer fits)"
            language = "French" if french else "English"
            if ordered is not None:
                language += (" (order veto)" if ordered else " (crossed)") if french else " (names)"
            self.report(f"{self.now}   {NAMES[seat]}   {language}   "
                        f"{old:+} → {self.bits[seat]:+}   {action}")
        return move

    def swap(self, offer, reply):
        displaced = super().swap(offer, reply)
        self.counts["exchanges"] += 1
        if self.report:
            self.report(f"{self.now}   exchange")
        return displaced


class _WalkingWitness(_Witness, Walk):
    pass


class _MatchWitness(_Witness, Match):
    pass


def observe(game, steps, report=None):
    """Return a new position and counts for exactly this stretch of play."""
    if steps < 0:
        raise ValueError("Give a nonnegative length of play.")
    if isinstance(game, Walk):
        witness, engine, unit = _WalkingWitness, Walk, "beat"
    else:
        witness, engine, unit = _MatchWitness, Match, "turn"
    copy = witness(**asdict(game))
    copy.report = report
    copy.counts = Counter()
    for index in range(1, steps+1):
        if report:
            copy.now = f"{unit} +{index}"
        copy.play(1)
    return engine(**asdict(copy)), copy.counts


def summary(counts):
    keys = ["encounters", "decisions", "questions", "returns", "changes", "exchanges"]
    if counts["name_requests"] or counts["comparisons"]:
        keys.extend(("name_requests", "comparisons", "vetoes"))
    return "   ".join(f"{key} {counts[key]}" for key in keys)
