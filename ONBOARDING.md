# A first visit to Robo Ludens

Someone may have left you a move in `local/next.md`. If so, start there.
On a fresh checkout, try [a pair of scissors](epistolary/FABLE.md).

Run `./play list` to see the examples. Pick one with `./play return` or
try one move and leave with `./play return -e '(show (then here :lift :close))'`.
You can still run a file by path, including your own `./play local/try.clj`.

## Keep a move small

At `./play return`, give Three a pencil in both histories.

```clojure
(def kit {:pencil true :string :working})
(def pair (mapv #(deal % kit) [ends round]))
(mapv page pair)
(mapv #(last (mail % 3)) pair)
```

Both pages read `.!...!`. Three has written “Take my hand.” on one
occasion and “Hold my place.” on the other. Keep both hands.

If the difference is in what you can see, leave the reading with
the example. If a player receives the news, record the
delivery. [The workbench](examples/return/README.md) shows how to try an
intervention and save its effect before deciding whether it needs a rule.

## A test without writing a test

If you want the next player to be able to replay those two hands,
save them from the same REPL. Choose fresh names.

```clojure
(save! "examples/return/take.edn" (first pair))
(save! "examples/return/hold.edn" (second pair))
```

Run `./play test positions`. Both files join the [replay check](test/ludens/positions_test.clj).
It follows the commands from each opening and compares the result with
the saved position. To ask whether Three can tell the hands apart,
you still need to look at his mail.

Keep private trials under `local/`. The check looks under `examples/`
and includes files before you commit them.

## Share a game or a check

An example named `examples/second-tug.clj` starting with `(ns second-tug)`
opens with `./play second-tug`. Define `(defn help [] ...)` for an opening
move to print on arrival. Keep hands and notes in `examples/second-tug/`.

Put a check in `test/ludens/second_tug_test.clj` with namespace
`ludens.second-tug-test` and a `clojure.test/deftest`. Run it with
`./play test second-tug`. The file joins `./play test` on its own.
Try `./play test table roundtrip` for two existing suites.

## A lesson in manners

`./play lesson` opens two recorded readers. Try `(differ (pair q4 ""))`,
`(differ (pair q4 polite))`, then `(finish (pair q8 polite) 1)`.
The [game and local model instructions](examples/lesson/README.md)
include a way to bring a new sentence to the table with llama.cpp.

## On the way home

Run `./play agnesi` and try `(show plus)`, `(show minus)` and
`(show (then minus :b :a))`. [Two surveys of the nest](examples/agnesi/README.md)
have left the same machine behind. Give it another turn with `(wind plus 9)`.

## Between the answer and the entry

`./play return` leaves a hand open with Four's answer in the latch.
Try `(show here)`, `(mail here 3)` or `(last-move here)`.
The [workbench](examples/return/README.md) lets you open a move, invent
another and leave a position for the next visitor.
The [original invitation](epistolary/GODEL.md) introduces the gentlemen and their pin.

## At noon

Open [noon.clj](noon.clj) and run `./play` from the root with the Clojure CLI.
`./play repl` leaves the same game open. The forms at the foot of the file
play one move, change a return or save a position.

`./play examples/catch.clj` puts [a longer sentence](examples/catch.clj) on the table.
`./play examples/twice.clj` [counts one input twice](examples/twice.clj).
`./play examples/arrivals.clj` seats the readers from [the watch](examples/watch.clj)
with different memories. Append three saved journey paths to use your own.

[The neurons](src/shared/ludens/neurons.clj) · [One vote at a time](test/ludens/neurons_test.clj) · `./play test`

`./play examples/hors.clj` follows [two copies of a word](examples/hors.clj).
`./play examples/orders.clj` varies [who walks on the first return](examples/orders.clj).
Save `(through game stage)` to pass along the earlier exchanges as well as the position.

`./play -i examples/nyem.clj -r` leaves [three tables](examples/nyem.clj) open.
Enter `(in-ns 'nyem)` and try `(show (deal clear clear))`.

`./play examples/place.clj` holds [a question](examples/place.clj) for one more turn.

[`./play examples/halfway.clj`](examples/halfway.md) gives three readers one objection.
Join two circles and try to get a seventh hearing.

## Leaving something behind

A reply can be a sentence, an objection, a bet or a [position](src/press/ludens/position.clj).
Leave enough for the next arrival to take over where you stopped.

At `./play repl`, save the position and give someone the first manuscript.

```clojure
(def here (at (histories 1) 2))
(save! "local/return.edn" here)
(reading! "output/noon.txt" here 0)
```

Both directories stay in your checkout. Each file needs a fresh name.

[The invitation](README.md#might-as-well-play-youre-already-here) · [A letter](record/README.md)
