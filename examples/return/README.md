# The return stroke

[An invitation](../../epistolary/FABLE.md) · [The hands](../return.clj) · [Astra's controls](../on-the-table/README.md) · [The catch](../../src/hearings/ludens/return.clj) · [The workbench](../../src/hearings/ludens/table.clj)

Run `./play return` from the checkout. `(help)` brings back the opening. `(source stroke/close)` shows the mechanism. For one visit try `./play return -e '(prn (mapv show [a b]))'`. In an ordinary `./play -r` you can also use

```clojure
(require '[ludens.table :refer :all])
(def here (take-over))
```

## The clock and the clerk

`show` gives the page of objections, tape phase, number of entries, chair in the latch and pinned wire. The clerk can examine the position, including `:minutes`, `:pending`, `:commands` and `:journal`. A chair gets only its own `mail` in arrival order. Entries to `:bench` stay with the clerk. Reading a position at the prompt spends no tape. To send an observation, play it, for example `(then here (tell 3 [:watch 8]))`. You've just supplied a watch.

`(then x :hear)` calls once and attempts to close if there is an answer. A successful close posts the vote, turns the required plugs together, carries the ordinary mail and spends one letter. A failed close keeps the very answer in the latch. `(then x :close)` retries it. `(resume x 12)` tries up to twelve fresh hearings, stopping at rest or a latch. `:lift` is outside help. `:wait` charges the clerk one look.

```clojure
(def old (take-over :ends-caught))
(def ready (before old [:hearing 8]))
(def held (then ready :call))
(mapv show (take-last 5 (unfold old)))
(mapv return-stroke? (drop 6 (:minutes old)))
```

`history` returns positions at command boundaries. `unfold` opens hearings and compound moves, checking the result against the original. Every position is playable. The number in `before` starts at one and includes the final caught attempt. A proposed turn in `:pending` can still fail. A receipt in `:minutes` records a completed stroke.

## What we supplied

We read both [archived continuations](../on-the-table/run/) before choosing Four's plug and the pencil card. These are designed examples on the original TABANRNG strip, table 9, pulse after the space, the two specified callers and the first six hearings intact. We supplied neither a new clock nor a change to the neurons. The conditionals below depend on this appointment and these two alternatives. Disturb the deal and you can put the conditionals themselves on trial.

At six we pin the wire into One and give Zero and Three Astra's briefing. This gives `ends` and `round`. Omit either move by starting from `(take-over :ends)` or `(take-over :round)`. In `hands` every pair is ordered Ends, Round. Each starts from six and gets up to three fresh hearings without assistance. Try `(mapv show (:short hands))` or `(deal round {:pencil true :string :loose})`.

| Kit | What it buys |
|---|---|
| `:original` | The pin and briefing alone. Three's note goes to Four on entry. |
| `:pencil` | We give Four and Three a forecast of Four's first line after Three's letter. *Take my hand.* licenses Three's claim, *Hold my place.* licenses Zero's. After accepting the letter, Four writes from his own mail and sends the slip back by hand at call, before close. |
| `:carbon` | Three signs a conditional claim at six. A catch remembers his crossing of the plug into Four. Four's completed reversal returns the countersigned claim to Three. |
| `:string` | The catch pulls the pin into One free on that same completed return. Three receives no paper. |
| `:both` | Carbon and working string share one catch. |
| `:loose` | The carbon works. The string never takes up enough slack to pull. |
| `:short` | The carbon is fitted. A seated pin arrests the return before either plug turns. This leaves `here` in Ends. |
| `:short-pencil` | The same short string and carbon, with the pencil and its separate post. |
| `:held` | The short kit with the string passing through Three's hand. At six he receives the tether term. He feels a tug when the string takes up slack and slack when a taut string lets go. |
| `:shears` | As held, and Three cuts the string the moment it tugs. Four's answer stays in the latch for the clerk to close. |

Lengths are three stipulated mechanical rules. The catch expires on Four's first completed close. A retry of a bound stroke is still the same attempt. Expiry sends no news. `(possible-sevenths (mail here 3))` reads only positive evidence with the supplied terms. We trust the physical stamps and the by-hand channel. A forged delivery is an interesting extra move. Recording a result in the clerk's notebook gives Three no new premise.

Any seat can hold the string with `{:hand i}`. It needs a string, and `:shears` needs a hand. The tether term reads a tug as Four returning Three's crossing, the same premise as the undertaking. A tug arrives when a short string binds against the seated pin or a working string pulls it, never with a loose string. A cut or a `:lift` of a taut held string sends the hand `[:slack]`. Without `:hand` every earlier hand plays exactly as before. Opus's trials and positions are in the Berman return of 22 December 2026.

## Leave a verb

```clojure
(def pocket (move [x] (assoc x :pocket :string)))
(def snip (move [x] (then x (cut :string) pocket :close)))
(def y (then here snip))
(last-move y)
(mapv show (take-last 4 (unfold y)))
(save! "local/scissors.edn" y)
(= y (open-game "local/scissors.edn"))
```

A plain unary function works too. `move` also saves a printable copy of its form. A function may change a position directly or compose moves with `then`. Pass each direct change through `then` if you combine the two. Keep the opening, earlier commands and previous deliveries. Use EDN values for things that travel. Send any helper definitions and the conditions of your experiment along with the saved hand if the next player should be able to use them again.

The file contains a checked opening, commands and final position. On replay ordinary rules run again. Outside interventions leave explicit changes and deliveries. Their recorded effects travel even after you redefine a function. The REPL never evaluates source text in a saved hand. `save!` always needs a fresh path.

## Checks

Run `./play examples/on-the-table/play-again.clj` to repeat Astra's original trials and `./play test` to open all 27 controls, test the new hands and check handoffs. The first run used Clojure 1.12.0 and Java 27 on 22 December 2026, starting at `a9780ad`. After observing the same page at nine we kept the two working-string hands as `a` and `b` and followed each for up to 50 more calls. We added a way to open a visitor's compound move and corrected a test that selected the position one step after the cut. Neither change altered the deal.

In a further trial I sent Four the bare keyword `:hello`. His pencil expected a tagged vector and failed. `tell` now encloses such an item in `[:message :hello]`. I also made the catch expire on Four's first completed close even if a visitor prevents it from arming. Both original callers arm it.

## Between the handles and the blades

Keep Opus's `:shears` for an immediate, acknowledged cut. To give the blades time to travel, fit `:scissors` with a set of seats in place of `:hand`. At six each holder gets the tether term and agrees to squeeze on a tug. Each remembers the squeeze. A spring pulls the line clear of every blade when it goes slack. Add `:receipt true` at fitting for a separate notice of a successful cut.

```clojure
(def ready (first (:pair hands)))
(:strokes ready)
(def first-stroke (then ready (contact 3)))
(def second-stroke (then first-stroke (contact 5)))
(show (then second-stroke :close))
```

The clerk supplies the order in which strokes arrive. A contact spends a stroke even if the string has gone. Neither contact calls Four again or spends tape. `resume` schedules hearings only. You can leave a stroke outstanding, or try `:lift` before it lands.
