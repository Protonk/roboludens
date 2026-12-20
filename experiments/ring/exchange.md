# Whose turn is it?

```sh
python3 -m instruments.exchange
```

Two readers have one sign apiece. Eight pairs of distinct words lie in
front of them. The readers take turns. At each pair the reader takes
its order as a sign and leaves their former sign as the order of the
words. Ascending in Python's case-sensitive string order counts as +1.
Equal words leave the sign alone.

The instrument tries every opening. At each step it checks that the
entire set of positions is still available. For each initial pair of
reader signs it counts distinct sequences of changes and nonchanges
on the page. Given the current sign, knowing whether a pair moved
recovers its previous order and the reader's new sign. This works
for any fixed schedule of seats. A single play can repeat.

## In a manuscript

```python
from experiments.ring.stages import Stages
from instruments.stages import play, replay
from instruments.exchange import schedule, counts

line = "La vertu du catch, c'est d'être un spectacle excessif."
plan = schedule(24, carry=True, order="walk")
runs = {}
for word in ("today", "Again"):
    game = Stages(line, [f"Catch {word} is a thing for me."]*3)
    runs[word] = play(game.record(), plan)
print(counts(runs, 24))
positions = list(replay(runs["today"]))
```

The old [split and gang](stages.md) remain the defaults. Each rule
below lasts for the stage to which it is supplied.

On a split, `carry=True` sends a changed slow sign out with a strip.
Assign the strip by the current cursor plus the player's seat modulo
three. An old minus sends the strip backwards and an old plus sends
it forwards. The log records if the two directions look alike. A hand
or a shortened [witness](triangle.md) travels with its word.

On a gang, a player who removes an observation from the fit can exchange
their current slow sign with the order of two neighboring English words.
The last word takes the first as its neighbor. No extra ticks are charged.

| `order` | Where to read | Who starts next at the appointed French word |
| --- | --- | --- |
| `None` | No exchange | The last giver |
| `"sign"` | The witness and the word after it | The last giver |
| `"turn"` | Same | The other player if the order changed |
| `"walk"` | A bookmark and the word after it | The other player if the order changed |

With several witnesses on the first matching row the cursor indexes
the tied books. Without a witness, only the bookmark rule can supply
an order. Its bookmark advances on each removal from the fit, even
on two equal words. Each paragraph visits the first word of each
book, then the second of each, and so on, skipping missing positions
and wrapping around. A saved game carries the addresses. The words
at those addresses can move.

## Comparing plays

Use `counts(runs, horizon)` for one entrance or
`list(rolling(runs, horizon))` to regroup at every possible entrance.
The horizon counts stages. Give all games the same subsequent rules.

A group agrees on the full players including both fits, the French,
the clock and its strip, the stage, appointments, hand, loans and
bookmarks. Receipt numbers are ignored. Count the different sets of
English pages and separately count distinct sequences of votes by seat,
reading lengths, French transfers and English cuts. A cut includes its
starts, width, direction and any visible strip reversals.

The count is a lower bound from the supplied positions. A single
observed continuation leaves open what other continuations are possible.
