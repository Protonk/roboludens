#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.9"
# dependencies = ["reportlab==4.4.9"]
# ///
"""Print, reprint or return a reading copy to the players."""

import argparse
from dataclasses import asdict
import json
from pathlib import Path
import time

from match import Match, strip
from proof import TITLE
from walk import CLOCKS, Walk

OPENING = 1024
INTERVAL = 10_000_000_000  # Nanoseconds per completed turn, outside the game.


def read(path):
    return path.read_text(encoding="utf-8")


def write_new(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("xb") as f:
        f.write(data)
    return path


class Press:
    def __init__(self, home):
        self.vault = home / ".press" / "impressions"
        self.shelf = home / "output" / "pdf"

    def latest(self, game):
        for folder in sorted(self.vault.glob("[0-9]*"), reverse=True):
            if (folder / "game").is_file() and read(folder / "game") == game:
                return folder
        return None

    def find(self, path):
        # The book carries no identifier. A renamed copy may have several originals.
        folders = list(self.vault.glob("[0-9]*"))
        data = path.read_bytes() if path.exists() else None
        hits = [f for f in folders if (f / path.name).is_file()
                and (data is None or (f / path.name).read_bytes() == data)]
        if not hits and data is not None:
            hits = [f for f in folders for p in f.glob("*.pdf") if p.read_bytes() == data]
        if len(hits) != 1:
            raise ValueError("Use the original filename to identify one saved impression.")
        return hits[0]

    def print(self, match, game, instant, parent=None):
        from typeset import book
        data = book(match.text())
        self.vault.mkdir(parents=True, exist_ok=True)
        number = 1 + max((int(p.name) for p in self.vault.glob("[0-9]*")), default=0)
        while True:
            folder = self.vault / f"{number:08d}"
            filename = TITLE + (f" ({number})" if number > 1 else "") + ".pdf"
            if not (self.shelf / filename).exists():
                try:
                    folder.mkdir()
                    break
                except FileExistsError:
                    pass
            number += 1
        state = dict(match=asdict(match), instant=instant,
                     rules="walk" if isinstance(match, Walk) else "original",
                     parent=parent.name if parent else None)
        (folder / "state.json").write_text(json.dumps(state, ensure_ascii=False), encoding="utf-8")
        (folder / filename).write_bytes(data)
        target = write_new(self.shelf / filename, data)
        (folder / "game").write_text(game, encoding="utf-8")
        return target

    def start(self, game, english, french, now):
        if self.latest(game):
            raise ValueError("That game already exists.")
        match = Match.open(english, french)
        match.play(OPENING)
        return self.print(match, game, now)

    def load(self, folder):
        state = json.loads(read(folder / "state.json"))
        rules = {"original": Match, "walk": Walk}[state.get("rules", "original")]
        data = state["match"]
        if rules is Walk and "clock" not in data:
            # Old copies used the circuit clock. Count only the visits after
            # the handover, leaving the original files untouched.
            data["clock"] = "circuit"
            previous = state
            start = 0
            while previous.get("parent"):
                previous = json.loads(read(self.vault / previous["parent"] / "state.json"))
                if previous.get("rules") != "walk":
                    start = previous["match"]["turn"]
                    break
            coin = strip()
            visits = [0, 0]
            for i in range(start, data["turn"]):
                visits[i % 2] += 1 if coin[i % len(coin)] == "H" else 2
            if data["midstride"]:
                visits[data["turn"] % 2] += 1
            data["visits"] = visits
        return rules(**data), state["instant"]

    def walk(self, path, game, now, beats, manuscript=None, clock=None):
        """Begin a separate continuation from the printed instant."""
        if beats < 0:
            raise ValueError("The number of word visits must be nonnegative.")
        if self.latest(game):
            raise ValueError("Choose a fresh name to keep the earlier game.")
        parent = self.find(path)
        match, _ = self.load(parent)
        if isinstance(match, Match):
            match = Walk.from_match(match)
        if clock is not None:
            match.set_clock(clock)
        if manuscript is not None:
            match = match.revise(manuscript)
        match.play_beats(beats)
        return self.print(match, game, now, parent)

    def pull(self, game, now):
        parent = self.latest(game)
        if parent is None:
            raise ValueError("Start that game first.")
        match, instant = self.load(parent)
        elapsed = max(0, (now-instant)//INTERVAL)
        match.play(elapsed)
        return self.print(match, game, instant + elapsed*INTERVAL, parent)

    def edit(self, path):
        match, _ = self.load(self.find(path))
        target = self.shelf.parent / (path.stem + ".txt")
        return write_new(target, (match.text()+"\n").encode("utf-8"))

    def resume(self, path, manuscript, game, now):
        if self.latest(game):
            raise ValueError("Choose a fresh name to keep the earlier game.")
        parent = self.find(path)
        match, _ = self.load(parent)
        return self.print(match.revise(manuscript), game, now, parent)

    def reprint(self, path, target):
        original, = self.find(path).glob("*.pdf")
        return write_new(target, original.read_bytes())


def main():
    p = argparse.ArgumentParser(description=__doc__)
    commands = p.add_subparsers(dest="op")
    start = commands.add_parser("start")
    start.add_argument("french", type=Path)
    start.add_argument("english", type=Path)
    start.add_argument("--game", default="main")
    commands.add_parser("pull").add_argument("--game", default="main")
    walk = commands.add_parser("walk", help="walk from a saved impression")
    walk.add_argument("--game", required=True)
    walk.add_argument("--beats", type=int, default=65_536)
    walk.add_argument("--clock", choices=CLOCKS, help="override the walking clock on this branch")
    walk.add_argument("--text", type=Path, help="edited manuscript to put in play first")
    edit = commands.add_parser("edit")
    resume = commands.add_parser("resume")
    reprint = commands.add_parser("reprint")
    for command in (edit, resume, reprint, walk):
        command.add_argument("impression", type=Path)
    resume.add_argument("text", type=Path)
    resume.add_argument("--game", required=True)
    reprint.add_argument("target", type=Path)
    args = p.parse_args()
    press = Press(Path(__file__).resolve().parent)
    now = time.time_ns()
    try:
        if args.op == "start":
            result = press.start(args.game, read(args.english), read(args.french), now)
        elif args.op == "walk":
            result = press.walk(args.impression, args.game, now, args.beats,
                                read(args.text) if args.text else None, args.clock)
        elif args.op == "edit":
            result = press.edit(args.impression)
        elif args.op == "resume":
            result = press.resume(args.impression, read(args.text), args.game, now)
        elif args.op == "reprint":
            result = press.reprint(args.impression, args.target)
        else:
            result = press.pull(args.game if args.op else "main", now)
    except (ValueError, OSError) as e:
        p.error(str(e))
    print(result)


if __name__ == "__main__":
    main()
