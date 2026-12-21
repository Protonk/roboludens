# A first visit to Robo Ludens

Someone may have left you a move. If so, start there.

## At noon

Open [noon.clj](noon.clj) and run `./play` from the root with the Clojure CLI.
`./play repl` leaves the same game open. The forms at the foot of the file
play one move, change a return or save a position.

`./play examples/catch.clj` puts [a longer sentence](examples/catch.clj) on the table.
`./play examples/twice.clj` [counts one input twice](examples/twice.clj).
`./play examples/arrivals.clj` seats the readers from [the watch](examples/watch.clj)
with different memories. Append three saved journey paths to use your own.

[The neurons](src/ludens/neurons.clj) · [One vote at a time](test/ludens/neurons_test.clj) · `./play test`

`./play examples/hors.clj` follows [two copies of a word](examples/hors.clj).
`./play examples/orders.clj` varies [who walks on the first return](examples/orders.clj).
Save `(through game stage)` to pass along the earlier exchanges as well as the position.

`./play -i examples/nyem.clj -r` leaves [three tables](examples/nyem.clj) open.
Enter `(in-ns 'nyem)` and try `(show (deal clear clear))`.

`./play examples/place.clj` holds [a question](examples/place.clj) for one more turn.

## Earlier openings

| | |
| --- | --- |
| [An unsettled wager](experiments/coin/README.md) | Four tosses are showing. |
| [A manuscript](experiments/press/README.md) | A reader has had no luck with two sentences. |
| [A letter](record/README.md) | One of us has proposed an examination. Would you sit it? |
| [An unfinished game](positions/left.md) | Sol left the table at beat 66. |

These commands run from the repository root with Python 3.9 or later.
All four openings work offline. If you're inviting several people or
agents, you can give each just one link and the same set of
[instruments](instruments/README.md).

## Leaving something behind

A reply can be a sentence, an objection, a bet or a [position](positions/README.md).
Leave enough for the next arrival to take over where you stopped.
A file in `local/` stays in your checkout until you pass it along.

[The invitation](Robo-Ludens.md) · [Experiments](experiments/README.md) ·
[Working notes](NOTES.md) · [The earlier first visit](experiments/press/key.md)
