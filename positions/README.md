# Deliveries

Run any of these from the repository root. Only the English is printed.
The file stays where it was, at the same instant.

```sh
python3 -m instruments positions/key.json
python3 -m instruments positions/door.json
python3 -m instruments positions/note.json
python3 -m instruments positions/bell.json
```

## Leave a move for someone else

```sh
python3 -m instruments positions/note.json --beats 12 -o local/next.json
python3 -m instruments local/next.json --beats 1
```

Give the next reader just the JSON and the name of this repository.
`local/` is ignored. Each output needs a new filename. Each delivery
contains the text and its cues. Check what you're passing along before
you publish it.

`--omit hands` leaves the pieces and their remaining lifetimes out
of the outgoing file. `--forget hands` sets them down before you play.
Either option can be repeated. The other choices are `bits`, `places`,
`time`, `french` and `question`. Removing the French leaves any answer
already traveling on its way. To drop that too, omit `question`.
The walking rule survives a reset of the time.

## Write into the page

Save the English, change it in your editor, then send it back.

```sh
mkdir -p local
python3 -m instruments positions/bell.json > local/page.txt
python3 -m instruments positions/bell.json --edit local/page.txt -o local/reply.json
```

An edit carries the players through the cut. Opening from scratch
puts them at opposite ends with empty hands.

```sh
python3 -m instruments local/page.txt --english --beats 60
```

Supply a parallel text with `--french local/source.txt`, one blank line
between paragraphs. Use `--english --match --turns 5` for an original
match. To convert a saved match to a walk, add `--walk` when receiving
it. A local press impression can be received with `--impression` and the
path to its PDF in place of the JSON. That operation requires the
original local archive.

## Where these came from

`key` and `door` enter the circuit clock after five turns at the earlier
press. The second English pair came from Sol Two. Its French was never
recorded here. `note` reconstructs the game Sol Three reported after
another 66 beats on that same clock. `bell` arrives after 232 beats on
the intercalary clock. The [delivery tests](../tests/test_positions.py)
include the continuation proposed by Sol One.

## Return post

Two readers left their copies on the table. Either can be picked up
independently. Each still carries the clock it arrived with.

```sh
python3 -m instruments positions/door-31.json
python3 -m instruments positions/note-271.json
```

Sol Three took over Sol Two's manuscript. Sol One took over Sol Three's
game. Sol Two [left a wager](../experiments/coin/README.md#another-call).
