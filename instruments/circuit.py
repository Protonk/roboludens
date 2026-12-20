"""Reopen a paid circuit on copies. No model, printer or credits required."""
import argparse
import json
from pathlib import Path

from experiments.press.anneal import Page
from experiments.press.circuit import Return, copy_page, deliver, opening, play
from experiments.press.press import read
from experiments.press.questions import questions
from experiments.press.quotations import MissingQuotation, current
from experiments.press.relay import ROUTES, VIA_ENGLISH, VIA_GERMAN, load_relay
from instruments.returns import Record


def held(corner, live, turns):
    """Ask each paid question independently at the first return, on fresh copies."""
    columns = corner.table([t["quotations"] for t in turns[1:]])

    def listen(project):
        left = corner.record
        counts = []
        for column in columns:
            replies = {i: None if a is None else project(a) for i, a in column.items()}
            left = left.receive(replies, replies[live])
            counts.append(len(left.rows))
        return counts

    return dict(motion=listen(lambda a: a[1]), choices=listen(lambda a: a[0]),
                both=listen(lambda a: a))


def controls(before, first, live, relay, second_route):
    """Keep the two waits. At each return let any of the four readers speak."""
    menus = {r: questions(before.paper()[0], relay[r]) for r in ROUTES}
    result = {}
    for r, menu in menus.items():
        try:
            pair, column, _ = deliver(first, menu)
        except MissingQuotation:
            result[r] = None
            continue
        left = first.record.receive(column, column[live])
        pages = {i: first.ask(i, pair)[1] for i in left.rows}
        second = Return.carry(pages, left, second_route, relay)
        counts = {}
        for s, other in menus.items():
            try:
                _, reply, _ = deliver(second, other)
                counts[s] = len(left.receive(reply, reply[live]).rows)
            except MissingQuotation:
                counts[s] = None
        result[r] = dict(moved=column[live][1], remaining=len(left.rows), after=counts)
    return result


def continue_play(first, last, beats):
    """Skip the intervening consultations on one copy. Resume on the same beat."""
    if beats < 0 or first.beat > last.beat:
        raise ValueError("Use a nonnegative interval and give the earlier impression first.")
    a, b = Page.resume(first.record()), Page.resume(last.record())
    while a.beat < b.beat:
        a.advance()
    if a.cursor != b.cursor:
        raise ValueError("The clocks disagree.")
    result = dict(reply=None, paper=0 if a.lines != b.lines else None,
                  same_state=0 if a == b else None)
    for beat in range(1, beats+1):
        if result["same_state"] is not None:
            break
        actions = a.step(), b.step()
        if result["reply"] is None and actions[0] != actions[1]:
            result["reply"] = (beat, *actions)
        if result["paper"] is None and a.lines != b.lines:
            result["paper"] = beat
        if a == b:
            result["same_state"] = beat
    return result


def replay(home, label, cover, number, *, reverse=False, beats=12, compare=False):
    before, balance = current(home, label, cover, after=number-1)
    folder = home / ".press" / "quotations" / label / cover
    saved = [json.loads(read(folder / f"{n:03d}.json")) for n in range(number, number+3)]
    if "rows" not in saved[0].get("circuit", {}):
        raise ValueError("Give the number of the opening receipt of a circuit.")
    relay = load_relay(home, label)
    route = saved[1]["circuit"]["route"]
    if route not in (VIA_ENGLISH, VIA_GERMAN):
        raise ValueError("Unknown route.")
    quotes = saved[0]["quotations"]
    turns = play(before, balance, quotes, relay, reverse=route == VIA_ENGLISH)
    if json.loads(json.dumps(turns)) != saved:
        raise ValueError("The replay disagrees with the saved receipts.")
    if reverse:
        turns = play(before, balance, quotes, relay, reverse=route != VIA_ENGLISH)
    pages, _, live = opening(before, quotes)
    record = Record(tuple(turns[0]["circuit"]["surviving"]))
    corner = Return.carry(pages, record, turns[1]["circuit"]["route"], relay)
    first, last = pages[live], Page.resume(turns[2]["page"])
    restored = copy_page(last)
    restored.bits = first.bits.copy()
    result = dict(order="reversed" if reverse else "as played",
                  surviving=[len(t["circuit"]["surviving"]) for t in turns],
                  replies=[t["circuit"]["answer"] for t in turns[1:]],
                  held=held(corner, live, turns), beats=beats,
                  skip_consultations=continue_play(first, last, beats),
                  restore_bits=continue_play(restored, last, beats))
    if compare:
        result["controls"] = controls(before, corner, live, relay, turns[2]["circuit"]["route"])
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("label")
    parser.add_argument("cover")
    parser.add_argument("number", type=int, help="first of three receipt numbers")
    parser.add_argument("--reverse", action="store_true", help="swap the two laps after checking play")
    parser.add_argument("--beats", type=int, default=12)
    parser.add_argument("--controls", dest="compare", action="store_true",
                        help="substitute all sixteen ordered pairs of readers")
    args = parser.parse_args()
    try:
        data = replay(Path.cwd(), **vars(args))
    except (OSError, ValueError, KeyError) as e:
        parser.error(str(e))
    for key, value in data.items():
        print(key, json.dumps(value))


if __name__ == "__main__":
    main()
