# Notes on the two-knob table

The table uses Python 3.9 or later and the standard library.
The [experiments](experiments/README.md) have individual entrances. You can
[receive a position](positions/README.md) and [watch it](instruments/README.md) without
setting up the printing press.

```sh
python3 first.py play
```

Turn both knobs to +½ or −½. A reading below 1 earns a point. Write
`+- 9/16` to set the first knob positive, the second negative, and predict
9/16. The other possible readings are 1 and 25/16.

Put down what you'd play if the dealer refused you a trial. Press Return
to play it, or spend ⅛ to try a setting and predict its reading. You can
leave either knob at zero on a trial. The dealer resets both knobs, the
Gambler waits, and you make a fresh commitment on the same machine.

The twelve hands start over each run. The Gambler follows one fixed rule.
It bets on getting the machine you just played. Both players' receipts
stay in memory for the session.

## Run the first hand three ways

```sh
python3 first.py
python3 -m unittest -v
```

The dealer reads one line of [opening.txt](experiments/table/opening.txt) per hand. These
are the first twelve pairs from `appointments(answers())` in Underhand's
[TABANRNG](https://github.com/Protonk/underhand/tree/main/clients/tabanrng).
Column one gives the date. Column two
selects A on zero and B on one. The check in [test_table.py](tests/test_table.py)
reconstructs the pairs by multiplying from one through tick 200.

The players never receive the dates. The waiting player sees how long the
last hand took when it closes. The default clock counts a commitment as
one hand. A second clock adds one beat for a trial. Neither advances the
dealer during a trial.

Each event keeps the player's view before acting and the private receipt
that followed. The public tape keeps only the name, ordered settings and
dial reading of each commitment. In [table.py](experiments/table/table.py), `alternate`
chooses who acts next. The clock measures the wait separately.

This replay stops at the first choice that needs to be made again.

```python
from first import openings, echo
from table import beats

direct, both, one = openings()
played = both.play("Gambler", echo(both.view()))
again = played.replay(clock=beats)
print(both.view())
print(again.view())
```

The Gambler originally saw a wait of one. Now it sees two. Replay stops
before reusing its bet, even though the rule we wrote for it ignores time.

## Which end of the tape?

```sh
python3 reflection.py
python3 reflection.py --swap --read chair
python3 reflection.py --swap --read player
```

The Double starts on the left. The left chair opens with `++`. Both
players then use [the original echo rule](experiments/table/first.py#L45) on the last line
they encounter. They keep the first sign and flip the second if the dial
was high. They always predict 9/16. Neither probes or learns in this run.

Lay the completed lines down from left to right, oldest first. Where
does each player begin reading?

| `--read` | Double | Gambler |
|---|---|---|
| `chair` | At the occupied end | At the occupied end |
| `player` | Always on the left | Always on the right |
| `common` | Always on the left | Always on the left |

Use `--swap` to exchange the occupants before play. Use `--reverse` to
turn the strip end for end before each reading. Use `--knobs` to exchange
the two knob positions for both players on input and output. Combine these
freely. Every run uses the same twelve deals in the same order. Use
`--trace` alone to see the original seating.

The [comparison](experiments/reflection/reflection.py) aligns runs by hand. The dealer records
names and physical moves. Each player sees authors as *me* and *other*,
the tape in reading order, waits and private receipts in time order, and
all settings in local knob order. The dealer records which line supplied
the bet separately. The players never see its number.

### Leave the second line in

After exchanging the players, try each reading with and without
`--flip-second`. This makes the Double actually play `-+` instead of
`+-` on hand two. All subsequent bets are made afresh.

| Reading | Later moves that change |
|---|---|
| Chair | Hand 3 |
| Player | None |
| Common | Every hand from 3 through 12 |

Both signs changed together, so their product stayed the same. Echo
copies the first sign of the line it reads and bases the second on the
same dial reading in both runs. Thus a changed pair of signs travels
whenever that line is used. Every payoff stays the same.

On hand four under the chair rule, the Double reads down to line one.
The difference is still there on lines two and three.

## One bit each

`python3 again.py` runs a pair of games. The Double opens with `++`.
Thereafter either player can end the game by declining a hand. Each sees
only the latest line and has one private bit, initially −1. There are no
probes in this experiment.

Both players use the same three threshold neurons. Let *h* be the bit,
*a* the first sign on the incoming line, and *d* equal +1 for 25/16
or −1 for 9/16. The sign of each sum is the output.

| Neuron | Sum | Positive output |
|---|---|---|
| Memory | h − a + d | Store +1 as the new bit *u* |
| Decision | 1 − u + d | Play another hand |
| First knob | −u − a − d | Turn to +½ |

The second knob completes a bet on the previous machine. Each bet
predicts 9/16. A refusal leaves the next deal unplayed.

I chose these weights after looking at the twelve deals. I searched
rules with a signed memory input and two more signed inputs drawn from
the knobs, the dial and a constant. This is a constructed example.
The weights stay fixed throughout play.

In the second game the dealer intervenes once, reversing both signs of
the Gambler's bet on hand two before the dial is read. The record
keeps the proposed and actual bets separately. Hands three through
eight look alike in both games. The Double carries a different bit in
each.

On hand eight the Gambler plays `++`. The Double's bit becomes −1 in
both games. In the first game alone, either of two changes
makes the Double stop before hand nine.

* Hold the Double's old bit through that update.
* Let the Gambler play `--` on hand eight. The dial still reads 9/16.

The original second line survives in each book. The network has no
way to consult it again.

## Replay

`python3 replay.py list` shows the entire sequence. The numbers are
editorial stopping points. The first three experiments went into Git
together in `a8b359e`. Their separation here is a reconstruction.
The early table can be read before Kleist, although the reading and
the work on the table overlapped. The correspondence is a selection.

From a full Git clone, with Python 3.9+ and Git 2.28+, the following
creates an independent repository through the first table.

```sh
python3 replay.py open 2 ../reading
git -C ../reading log --oneline
```

The new repository has no remote. Its `work` branch starts at
`record/02`. The original invitation comes from the Git blob preserved
before the file was emptied. No later stages are copied. A participant
can work in this directory alone, using ordinary Git commits for edits
and observations. A message can stand on its own.

```sh
git -C ../reading commit --allow-empty
```

The next commands expose the record through the interruption, compare
it with the current work and start a branch at that point.

```sh
python3 replay.py reveal 7 ../reading
git -C ../reading diff HEAD record/07
git -C ../reading switch -c reply record/07
git -C ../reading switch work
```

`reveal` adds tags and leaves the current branch, index and working
files alone. Once revealed, later stages remain in that repository.
A new directory gives a new starting point.

## The catch

Run `python3 catch.py` and open `catch.html`. The slider holds the first
eleven moves. Playing for either side replaces the continuation from there.
**Save a copy** keeps the page and its history together.

The players use the sixteen possible replies from [again.py](experiments/table/again.py).
A word gets one sign, a phrase the other. Matching last letters deal A.
Asking holds the turn and brings the French cues into play. The cursors
walk one or two places on a loop of the first 2,048 TABANRNG decisions.

## The press

Run `./press.py` to pull the next copy. The press uses uv, or you can
run `python3 press.py` with ReportLab 4.4.9 installed. Only the PDF goes
on the shelf in `output/pdf/`. Keep `.press/` with this checkout. It
holds the positions and the original printings.

To start from scratch, supply the French and English as UTF-8 text with
a blank line between paragraphs. Pair the paragraphs in order.

```sh
./press.py start french.txt english.txt
```

To write back into a copy, export the text, edit the file it names, and
resume under a new name. The first pull on the new branch prints the
edit as supplied. The earlier game keeps its own time.

```sh
book="output/pdf/The World Where We Wrestle.pdf"
./press.py edit "$book"
./press.py resume "$book" "output/The World Where We Wrestle.txt" --game second
./press.py pull --game second
./press.py reprint "$book" copy.pdf
```

After the opening, the press allows ten seconds per match turn or
walking beat. The press catches up when asked. No process stays running.

### Walking from an impression

`walk` starts at the instant on the page, with the players' positions,
memories and outstanding offers. Use a fresh game name for each branch.

```sh
book="output/pdf/The World Where We Wrestle.pdf"
./press.py walk "$book" --game walk --beats 65536
./press.py pull --game walk
```

To try a correction, use `edit` to prepare a manuscript. Run `walk` again
from the same PDF with a different game name, the same number of beats
and `--text path/to/manuscript.txt`. Both branches get the same sequence
of steps. Pulling a copy from either branch leaves the other alone.

One beat now buys one visit to a word. A two-word stride takes two beats.
Each player can hold a piece for up to 256 visits of their own, giving
it up early to answer the other player. Asking costs a beat per word of
the two French cues. The players keep walking. The old endings choose
the machine and the pieces in hand when the answer arrives supply the
settings. Only a pair that still fits can trade places.

### Two walking clocks

New walks use `intercalary`. If a player returns to the very place they
picked up an offer just as it expires, they can pass it empty-handed.
A reply or an explanation already on the way takes precedence. The
`circuit` clock immediately picks up at that same place. On a short
page those two clocks make quite different games.

Use `Walk.open(english, french, clock="circuit")` for the earlier rule.
An original match advances by `play_turns(n)`. A walk advances by
`play_beats(n)`. Both still accept `play(n)`. A beat visits one place.
H gives a player one beat, T gives them two consecutive beats. Then the
other player takes over.

The Double and the Gambler share the network in [again.py](experiments/table/again.py).
At the press the signs distinguish a single word from a longer piece.
Matching last letters select A. The French cues come from dividing each
French paragraph across the English word positions. They travel with
the pieces.

The press remembers the clock with each impression. Older walks retain
`circuit`. Use `--clock intercalary` or `--clock circuit` with
`press.py walk` to choose a different clock on a new branch.
