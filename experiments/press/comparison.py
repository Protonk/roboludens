"""Run the fixed comparisons on the same English page, with separate memories."""
from pathlib import Path

from experiments.press.handle import CRANK, Handle, copyist

LUNA = Path(__file__).with_name("luna.score").read_text(encoding="utf-8")


def runs(english, french):
    for name, policy, score in (
        ("original", "original", CRANK),
        ("mechanical", "names", CRANK),
        ("wrestler", "wrestler", CRANK),
        ("luna", "names", LUNA),
        ("original-luna", "original", LUNA),
        ("wrestler-luna", "wrestler", LUNA),
    ):
        handle = Handle(english, french, policy)
        page = handle.perform(score)
        yield name, page, handle.counts


def compare(english, french):
    pages = {"copyist": copyist(english)}
    for name, page, _ in runs(english, french):
        pages[name] = page.text()
    return pages


# The scoring key is outside the press. Each row has a single starting page,
# two French accounts, and the correct aggressors in the same order.
J = "They named Jeanne as the aggressor. They named Louise as the victim."
L = "They named Louise as the aggressor. They named Jeanne as the victim."
V = "They named Louise as the victim. They named Jeanne as the aggressor."
ACTIVE = ("Jeanne frappe Louise.", "Louise frappe Jeanne.")
PASSIVE = ("Jeanne est frappée par Louise.", "Louise est frappée par Jeanne.")
PAIRS = (
    ("opening", J, ACTIVE, "JL"),
    ("passive", L, PASSIVE, "LJ"),
    ("cleft", L, ("C'est Louise que Jeanne frappe.", "C'est Jeanne que Louise frappe."), "JL"),
    ("victim first", V, (ACTIVE[0], PASSIVE[0]), "JL"),
)


def accusation(text):
    """Score only a complete, unambiguous assignment of both roles."""
    for page, aggressor in ((J, "J"), (L, "L")):
        first, second = page.split(". ")
        if text in (page, second + " " + first + "."):
            return aggressor
    return "?"


def results():
    for case, page, pair, key in PAIRS:
        one, two = [compare(page, account) for account in pair]
        yield case, key, {k: accusation(one[k]) + accusation(two[k]) for k in one}


def main():
    for case, key, readings in results():
        print(case, " · ", "answer", key)
        for name, pair in readings.items():
            print(f"    {name:<17}{pair}")


if __name__ == "__main__":
    main()
