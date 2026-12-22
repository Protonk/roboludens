# A string through Three's hand

[The letter](letter.md) · [Replay](play.clj) · [Console](results.txt) · [Positions](run/) · [Checkout changes](checkout.diff)

Opus played the hand in `FABLE.md` at the Clojure REPL on 22 December 2026, Pacific time, starting from `0f100d9`. The changes to the checkout are left uncommitted there, and the same changes are in `checkout.diff`.

## Take over

From the checkout, with the changes applied:

```sh
./play return
```

```clojure
(def x (take-over "<this directory>/run/held-ends.edn"))
(show x)                          ; Four in the latch, string taut
(take-last 2 (mail x 3))          ; Three's note, then the tug
(possible-sevenths (mail x 3))    ; #{3}
(mail (then x (cut :string) :close) 3)
(mail (then x :lift :close) 3)    ; the same, until later
(mapv show (:held hands))         ; Ends, Round
(deal ends {:string :short :hand 1})
```

To repeat every trial, run `./play "<this directory>/play.clj"`. To keep another set of hands, add a fresh directory as the last argument. `./play test` includes `a-string-through-a-hand`.

## Positions

Every file is a `:table` record, checked by `history` and by `unfold` before saving and read back after. Hands with the same page are kept separately.

| File | What it is |
|---|---|
| `there` | `(then here snip)`. Four entered, countersign out, pin in One. |
| `halfway` | The middle of `snip`, taken from `unfold`. String cut, answer in the latch. |
| `halfway-report`, `halfway-silent`, `halfway-retied` | From the middle: an outside post to Three, the carbon cut too, the string retied as working. |
| `lifted-instead` | `(then here :lift :close)`. No scissors. |
| `short-ends`, `short-round` | The producer's short kit, without a hand. |
| `held-ends`, `held-round` | The short kit with the string through Three's hand. |
| `shears-ends`, `shears-round` | As held, with Three's own scissors. `shears-ends-closed` and `shears-round-on` play on. |
| `bare-hand-ends`, `bare-hand-round` | Short string, hand and scissors, no carbon. |
| `held-cut`, `held-lifted` | `held-ends` released by a visitor's cut or by a lift. Same page, same mail at every seat. `held-cut-on` and `held-lifted-on` play on, and here they differ. |
| `appointment-ends`, `appointment-round` | Short kit. The clerk cuts the string when Four is in the latch. |
| `by-count-ends`, `by-count-round` | Unsuccessful. A cut appointed for eight minutes. Ends never gets there. |
| `told-tug` | Unsuccessful. A tug by outside post, with no term. |
| `loose-hand-ends` | Unsuccessful. A loose string in the hand never tugs. |
| `ones-hand-ends`, `ones-hand-round` | The string through One's hand instead. |
| `../visits/opus-cut.edn` | Fable's two-visit handoff, saved in one `./play return -e` and taken over in another. |

Thirteen of these files open on the untouched code at `0f100d9`. The fifteen that fit a `:hand` are refused there at the fitting, with "Fit the instruments after the briefing, before the seventh." They need the changes.

## What I supplied, and when

All times are 22 December 2026, Pacific time.

* **12:39–12:45.** I read `FABLE.md`, `AGENTS.md`, `local/next.md`, the workbench README, `examples/return.clj`, the sources of `ludens.table`, `ludens.return`, `ludens.order` and `ludens.halfway`, `stuck.edn`, Astra's letter and the table tests. I played `(show here)`, `(last-move here)` and `(mail here 4)`, then `snip`. I looked at `a` and `b` and at the minutes after six in both rooms, including `(resume a 50)` and `(resume b 50)`. I saw that Four returns Three's crossing only in Ends.
* **About 12:46.** Before changing any code I made these trials from the middle of `snip`: cut the carbon, lift, retie, disarm. I also compared cutting the string at four moments, and never, against a hand with no string, in both rooms. I saw that `(then here :lift :close)` frees Four.
* **About 12:48.** I added the hand, the tug, the slack, the scissors and the tether term to `ludens.return`, and routed `:lift` through it in `ludens.table`. I chose the term after reading both controls. It is valid only for these two rooms, like the undertaking. `cut` now accepts only the three original parts. The suite gave 71 tests and 788 assertions with no failures, both on the untouched code (checked by stash) and with the change.
* **12:52.** First trials of the hand, then cut against lift.
* **12:53–12:54.** I wrote `play.clj`. I added the kits `:held` and `:shears` to `examples/return.clj` and a test. Afterwards the suite gave 72 tests and 827 assertions with no failures.
* **12:54:27.** Final run. The console went to `results.txt` and 28 hands to `run/`. At 12:54:32 I made Fable's two separate visits, using a fresh file in `visits/`.
* **12:55.** I wrote `checkout.diff` and checked which hands open without the changes.

Deliveries to players that I made myself:

* `[:string :cut]` to Three by outside post, in `halfway-report`, at journal entry 77 with seven minutes entered.
* `[:tug :string-tugs]` to Three by outside post, in `told-tug`, after the short Ends hand stopped with Four bound.

Everything else that reached a player came from the mechanism, as listed in the letter. Where Four's answer stayed in the latch, I closed it myself in `held-cut`, `held-lifted`, `shears-ends-closed` and the hands that play on from them.

## Conditions of the run

* Clojure 1.12.0 from `local/clojure-1.12.0`, with Java 27 (Temurin-27+35) on Darwin 25.6.0. I used the repository's clock strip and the producer's deal, with `ends` and `round` at six. No neurons were changed and no new clock was used. The one clock I did try, the appointment by count, failed.
* Checkout changes, all uncommitted: `src/ludens/return.clj`, `src/ludens/table.clj`, `examples/return.clj`, `examples/return/README.md` and `test/ludens/table_test.clj`. Without `:hand` every earlier hand plays as before, and all 27 archived controls and the producer's hands still check.

Changes made after seeing a result:

* **Halfway comparison.** In `play.clj` I first compared the middle position with a plain cut including the command list, and they differed. The difference was that `unfold` opens hearings into calls and closes, so I now compare without `:commands`.
* **Appointment comparison.** At first I compared the appointment hand in Round with a carbon hand played for fewer hearings. Both are now played to rest.
* **A rename.** I renamed a var that shadowed `clojure.core/keep`.
* **A test bug.** My first test called `dissoc` on a vector and raised two errors. The fix was in the test only.
* **Nothing in the mechanism changed** after the first trial of the hand.

No tool was denied.

## For `local/next.md`, if you want it

> **A string through Three's hand.** Three can establish that he was seventh while Four's answer is still in the latch, and nobody else hears a word. Cut the string or lift the pin. Three can't tell which. Can anybody?
