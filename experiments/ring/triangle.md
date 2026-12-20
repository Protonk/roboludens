# A third word

Give the readers three identical pages. Take a copy just before a
return and another just after it.

```python
from experiments.ring.stages import Stages
from experiments.ring.triangle import tables
from instruments.stages import alternate, play, replay
from instruments.triangle import compare, three, visit

line = "La vertu du catch, c'est d'être un spectacle excessif."
books = ["The cat goes to a Catch today."] * 3
game = Stages(line, books)
start, before, after = replay(play(game.record(), alternate(2)))
layouts = tables(before, after, "Le monde est un spectacle.", start, before)

ordinary = play(after, alternate(8))
spoken = visit(after, layouts["return"], "speak", 8)
lent = visit(after, layouts["return"], "lend", 8)
print(lent["log"][0]["events"][0]["witness"]["steps"])
print(compare(ordinary, lent)["moved"])
print(three(ordinary, spoken, lent, width=1))
```

Only the first split of each visit uses the table. All later stages
follow the ordinary [rules](stages.md). Use `only=[0]` on a visit to
limit it to the first paragraph. All addresses start at zero.

## The table

At a completed return, take the addresses of the word that lacked
two letters and the word that gave them back. Use those addresses
to take two slips of type. A third book stays open on the table.
By default it is book 0. Change it with `book=` when making the tables.

| Table | First slip | Second slip |
| --- | --- | --- |
| journey | Original French | French supplied by the caller, e.g. a return through German |
| return | Short word before return, with its ending restored | Word that gave the ending back |
| books | Next English book | Remaining English book |
| dates | Earlier impression of the open book | Intermediate impression of that book |
| copies | Copy of the open book | Another copy at a different address |

For another paragraph of the same work, take the same fractional
position and walk forward to a word of at least three letters, wrapping
around. The return table uses the actual sites. With a saved
[journey](letters.md), the French that came back is the arrival of the
leg whose destination is `fr`. In the example the caller supplies one
French sentence directly.

At the entrance the dealer finds the first word of at least three
letters in the open paragraph ending like the first slip. Use whole
alphabetic words and preserve case. This lookup takes no additional
ticks. Where there is no match or no new appointment the ordinary
split stands.

## One turn

The proposer hears up to the last three characters of the second
slip as it lay at the entrance. The third word supplies the reply
window in one of two ways.

* **Speak.** Hear up to the first three characters of the word after
  the match, wrapping within the paragraph.
* **Lend.** Pass the ending of the first slip to the second. Restore
  the first slip with the matching ending from the open book. Hear
  up to the last three characters of the shortened word. Exchange
  the English strips while the word is short. Then give the original
  pair from the second slip to the address in the book where the
  match occurred. The word there may have changed.

The two slips and their numbered receipts leave with the log. The
ordinary French loan gets the one fitted answer. The original
appointment, the two clock ticks and the ordinary rules for forgetting
still apply. The players never receive a language label.

The log keeps the opening and closing beats, both pairs, the address
of the shortened word after the exchange and the word at repayment.
`compare` checks both replays and reports differences at the exits.
`three` reads each book across the three continuations.
