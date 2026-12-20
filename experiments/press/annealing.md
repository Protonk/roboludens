# Annealing

Start with a [sitting](sitting.md). Pick one consultation at which
a player declined. To see the numbers for a sitting called `First`,
run this in Python from the repository root.

```python
from pathlib import Path
from experiments.press.edition import examination
from experiments.press.anneal import Opening

cut = examination(Path.cwd(), "First")
opening = Opening(cut["strips"], cut["joins"]).play()
print(opening.refusals)
```

If 41 is among them, you can use the following commands.
Consultations count from one. Several can go into a single placement.

```sh
python3 -m experiments.press anneal First Second --at 41
python3 -m experiments.press read Second
python3 -m experiments.press anneal Second Third --beats 100
```

The first command replays the opening from its cut, leaving any saved
game alone. The last continues all three printed positions for another
100 beats. By default the press waits one beat per word, including words
on loose slips. Use `--beats 0` to print the handover itself. The covers
stay with their games. The press keeps identical copies.

## Three openings

* **Pass.** The maker answers for a join. If a refusal helped the chosen
  strip keep its place, the other player takes that responsibility.
* **Back.** On the selected consultation, the player explicitly backs the
  standing choice after the usual memory update. The placement stays
  the same. A later challenge can still erase the difference.
* **Maker.** Each maker keeps every join they made in the opening.

After the last placement, pair the remaining ends using the unspent
joins in sorted order. This can leave closed circuits of type off the
page. Each gets its own slip. Assign any unclaimed joins by alternating
seats according to their position among all strip boundaries. Keep the
text, the marked joins and their holders, and the two memory bits.
The opening history stays with the dealer.

## One beat

Start at the beginning of the TABANRNG strip on handover. H advances a
cursor by one and T by two. Count round the marked joins in reading
order. Seek other marks with the same left word and punctuation or the
same right word. A meeting across circuits takes precedence. Otherwise
three such marks can exchange the two intervening passages.

The holder hears each passage as one if there are no marks inside it.
The two players hear the far ends from opposite directions. They use
the [same networks](../table/README.md) as in the opening. A refusal
gives the other player a turn. A wager beginning with + makes the move.
The answering player then takes the surviving marks involved in it.

The called mark goes away even if the page stands. The words on either
side now travel together. When the last mark goes, the next beat looks
for a family of matching cuts anywhere in the present text. If none
exists the clock can still advance.

For a move, [Newton's method](joins.py) solves a small wiring problem.
Pin one switch. Each exposed head needs exactly one incoming tail.
For three cuts the switches go from (1, 0, 0) through (1, 1, −1) to
(1, 1, 1). Only the last wiring reaches the page. The proposal already
fixes the passages and the direction. There is only one legal completion
of this rotation. The press checks the inventory including punctuation.

## Watching a copy

The private `.press/sets/Second/deal.json` records the first differences
from Pass, any full agreements, event counts and the reading in bits.
On a proof the reading follows print order, slips last. The press waits
for a continuous manuscript before dealing another cut.

```python
from experiments.press.anneal import Page, open_page

a = open_page(cut).play(18)
b = Page.resume(a.record())
print(a.step(), b.step(withhold_cover=True))
print(a.paper() == b.paper(), a == b)
```

This withholds the second player's reply for one beat, if asked, after
the memory update. Either copy can go on. A small game and both kinds
of reply are in [the tests](../../tests/test_anneal.py).

```sh
python3 -m unittest tests.test_anneal
```

## A reader returns two passages

One credit puts two quotations from the same impression before the
players. Give the press the sitting, cover and two verbatim excerpts.
For instance, if a reader of `Second` found these lines in copy II,
the command would be

```sh
python3 -m experiments.press quote Second II 'The bell rang.' 'What remains.'
```

The command prints the path to the new impression. For the next reader,
use the same sitting and cover. Play resumes from the latest quotation
on that cover, with a starting allowance of 100. The other covers and
the original sitting stay where they were.

The dealer looks at both edges of each quotation. Try a third cut
strictly between the passages. All three cuts must share a left word
with its punctuation or a right word. Each distinct triple counts once
in reading order, even if a phrase occurs several times.

Take enough TABANRNG decisions to name a triple, at least one. Read H
as 1 and T as 0, most significant bit first. For eight triples, TTT
names the first and HHH the last. In general multiply the binary number
by the number of triples and divide by the number of possible bit
strings, rounding down to get the zero-based index.

Those decisions advance the clock. They buy a single consultation.
New marks alternate from the player due to act. Existing marks keep
their holders. Call the leftmost mark and settle as usual. A stand or
refusal spends the credit. Two distinct passages with no available move
also cost one credit. An absent or overlapping quotation alone cannot
start a turn.

The numbered receipts in `.press/quotations/` keep the balance, the
two quotations, the wager's outcome and the position for the next
reader. The reading in bits compares the page before the offer, ordinary
play over the same decisions and the paid result. Only the paid page
goes to the printer.

```sh
python3 -m unittest tests.test_quotations
```

[Two journeys back to French](circuits.md) let two further readers
choose quotations. A circuit spends three credits on this same account.
