# The observer's seat

These commands run from the repository root with Python 3.9 or later.
With no instruments selected you get the English page. For starting,
editing, sending and withholding parts of a game, see [Deliveries](../positions/README.md).

```sh
python3 -m instruments positions/key.json --watch
python3 -m instruments positions/door.json --possible
python3 -m instruments positions/bell.json --beats 4 --trace
python3 -m instruments.table
```

* `--watch` reads the position at the end of the requested interval.
  The word numbers start at one. Each cursor points to the next word
  that player will visit. In Python, `hands[0] == [3, 4]` means the
  Double is holding `words[3:4]`, the fourth word. Renewal counts
  visits by the holder. A French explanation counts visits by either
  player. An edit can leave an answer waiting for a hand to fill.
* `--possible` looks for a pair of different pieces whose exchange
  preserves the joins on this page. It respects paragraph boundaries.
  It gives the players unlimited reach and ignores their appointments.
* `--trace` follows a copy. It reports encounters, what the network
  decided and which exchanges went through. The offsets and totals
  cover only the interval you specified. A new encounter can replace
  a piece while the players are waiting for an earlier answer.
  A second request on the same question ends the consultation.
* `python3 -m instruments.table` counts commitments, trials, deals
  consumed and beats in the three openings. Use
  `instruments.table.reading(table)` with a table of your own.

The press never receives these reports.

After a [circuit](../experiments/press/circuits.md), use
`python3 -m instruments.circuit Second III 001 --controls` to replay
three receipts from the first one. This spends no credits.

For the [nine-neuron readers](../experiments/ring/README.md),
`python3 -m experiments.ring --probe Gambler 1` restores one earlier
sign on a copy. Add `--skip-fit 10` to withhold one correction in both games.

## Reading the clocks

A match turn consumes a TABANRNG decision and completes a stride, even
if the search comes up empty. A walk splits that stride into individual
visits. A T consumes its decision on the first beat and completes its
stride on the second. The players change places in the running order
only after a complete stride. Visits are counted from the handover.
The press counts elapsed time separately.

```python
from instruments import load
from instruments.observer import observe, reading

here = load("positions/note.json")
later, counts = observe(here, 205, print)
print(reading(later))
print(counts)
```

Leave off `print` to keep just the counts. The initial position remains
available for another run.

## Compare two deliveries

This gives both copies the same number of visits and compares every
field at each stop. The page and the position can agree at different
times.

```python
from instruments import branch, load

a = load("positions/note.json")
b = branch(a, forget=["bits"])
for beat in range(301):
    if beat:
        a.play_beats(1)
        b.play_beats(1)
    if a == b:
        print("First complete agreement after", beat, "beats")
        break
else:
    print("Still different after 300 beats")
```
