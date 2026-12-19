"""Build a portable reading table. Run python3 catch.py, then open catch.html."""

from itertools import product
import json
from pathlib import Path

from again import answer
from receipt import tosses
from table import Line, dial


HERE = Path(__file__).resolve().parent
PARTS = HERE / "catch"


def responses():
    """The entire response table of again.answer, including refusals."""
    result = {}
    for bit, a, b, machine in product((-1, 1), "+-", "+-", "AB"):
        knobs = a + b
        reading = dial(machine, knobs)
        updated, bet = answer(bit, Line("other", knobs, reading))
        result[f"{bit}{knobs}{machine}"] = [updated, bet.knobs if bet else None]
    return result


def load(name):
    return (PARTS / name).read_text(encoding="utf-8")


def deal():
    return dict(page=load("page.txt").strip(), net=responses(), coin="".join(tosses(2048)))


def build():
    return (load("table.html")
            .replace("/*STYLE*/", load("style.css"))
            .replace("/*PLAY*/", load("play.js"))
            .replace("/*DESK*/", load("desk.js"))
            .replace("/*DEAL*/", json.dumps(deal(), ensure_ascii=False).replace("<", r"\u003c")))


if __name__ == "__main__":
    target = HERE / "catch.html"
    target.write_text(build(), encoding="utf-8")
    print(target)
