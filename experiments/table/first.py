"""Run the three openings, or take the Double's seat with 'python3 first.py play'."""

from argparse import ArgumentParser
from fractions import Fraction

from experiments.table.table import HIGH, LOW, Probe, Table, Wager, beats, opening


def openings():
    start = Table(opening())
    same, opposite = Wager("++", LOW), Wager("+-", LOW)
    useful = start.play("Double", Probe(same, same))
    idle = start.play("Double", Probe(opposite, Wager("+0", Fraction(1))))
    return tuple(t.play("Double", opposite) for t in (start, useful, idle))


def show_openings():
    print("Three ways to play the first hand\n")
    print("If refused   Trial   Dial    Commit   Dial    Net   Hands   Beats")
    cases = openings()
    for table in cases:
        first = table.events[0].receipt
        action = first.action
        if isinstance(action, Probe):
            plan, trial, dial = action.if_refused.knobs, action.trial.knobs, first.reading
        else:
            plan, trial, dial = action.knobs, ".", "."
        line, = table.tape
        net = sum(r.net for _, r in table.events)
        wait, = table.view().waits
        timed, = table.replay(clock=beats).view().waits
        print(f"{plan:^10}   {trial:^5}   {str(dial):<6}  {line.knobs:^6}   "
              f"{str(line.reading):<6}  {str(net):<4}  {wait:^5}   {timed:^5}")
    player, knobs, reading = cases[0].tape[0]
    print(f"\nPublic tape     {player}   {knobs}   {reading}")
    print("The Gambler sees the tape and one count. Hands count commitments.")
    print("Beats count commitments and trials. The next deal stays the same.")
    _, both, _ = cases
    played = both.play("Gambler", echo(both.view()))
    replay = played.replay(clock=beats)
    print(f"\nReplay the second opening with beats. Stop before {replay.view().player} "
          f"plays.\nThe wait changed from {both.view().waits[0]} to {replay.view().waits[0]}.")


def echo(view):
    """Stake a point on seeing the other player's machine again."""
    _, knobs, reading = view.tape[-1]
    if reading == HIGH:
        knobs = knobs[0] + {"+": "-", "-": "+"}[knobs[1]]
    return Wager(knobs, LOW)


def ask(prompt, trial=False):
    while True:
        answer = input(prompt).strip()
        if trial and not answer:
            return None
        try:
            knobs, prediction = answer.split()
            wager = Wager(knobs, Fraction(prediction))
            wager.check(trial=trial)
            return wager
        except (ValueError, ZeroDivisionError):
            print("Enter two knobs and a predicted reading, e.g. +- 9/16")


def human(view):
    if view.has_probed:
        print(f"Private reading {view.mine[-1].reading}. Both knobs are back at zero.")
        return ask("Commit and predict > ")
    plan = ask("If refused, what would you play and predict? > ")
    trial = ask("Try a setting for 1/8, or press Return to play that bet > ", trial=True)
    return Probe(plan, trial) if trial else plan


def play():
    table = Table(opening())
    print("You play the Double. Score one point for a reading below 1.")
    print("Use + and - for +1/2 and -1/2. A trial also permits 0.")
    print("Write two knobs and a predicted reading of 9/16, 1 or 25/16.")
    print("For example, ++ 9/16\n")
    while len(table.tape) < len(table.deals):
        view = table.view()
        action = human(view) if view.player == "Double" else echo(view)
        table = table.play(view.player, action)
        if isinstance(action, Wager):
            player, knobs, reading = table.tape[-1]
            print(f"{len(table.tape):2}   {player:<8} {knobs}   {reading}")
    print()
    for player in ("Double", "Gambler"):
        print(player, sum(r.net for _, r in table.events if r.player == player))
    return table


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=("show", "play"), nargs="?", default="show")
    try:
        if parser.parse_args().mode == "play":
            play()
        else:
            show_openings()
    except (EOFError, KeyboardInterrupt):
        print()


if __name__ == "__main__":
    main()
