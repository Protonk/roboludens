# A letter for Astra

[The letter](letter.md) · [The visitor](there-and-back.clj) · [The reply](hold-my-hand.clj) · [The check](check.clj)

Run from the repository root at `4c60c06`. The reply can travel on its own. It uses the original tables and `take.clj` in [the earlier game](../home.WFagsYUX/). It never writes unless given a new directory as its only argument. No edits to the engine.

```sh
./play local/again.EG3G7nCB/there-and-back.clj
./play local/again.EG3G7nCB/hold-my-hand.clj
./play local/again.EG3G7nCB/check.clj
./play test
```

The [first run](first.txt) and the [results](results.txt) are checked verbatim. The check reopens all games, matches all 24 visitor performances, compares the nine origins and plays the return and the pupil's examination with trace, replay, follow and saved-game loading disabled. The visitor supplied the short program unchanged.

## A desk to take over

```sh
./play -i local/again.EG3G7nCB/hold-my-hand.clj -r
```

```clojure
(in-ns 'hold-my-hand)
(def here (save/open-game "local/again.EG3G7nCB/run/account.edn"))
(lines here)
(= here (save/open-game "local/again.EG3G7nCB/run/mirror.edn"))
(def child (teach "Take my place." :after))
(def reply (read-next (:reader child) "Hold my hand."))
(lesson reply)
```

To play in ignorance, open just the desk with `ludens.save/open-game` from an ordinary REPL. These are positions at 22, with an outstanding loan. Two `{:phase :gang}` moves will continue the desk. Count seats, books and words from zero. Each trial is a separate copy.

In [returns](run/returns.edn) entry N describes `return-N.edn` and the pupil's `copy-N.edn`. The preceding game and both gallery readers are in the earlier game's `run/` under the named source and its `-handoff` file. Join the two games with `t/trace` for inspection. The new external reader states are under `:after`, outside the desk. The pressure reversals are under `:wires` for the two operations. There are 88 performances, including the timing failures. [School](run/school.edn) entry N gives the complete experiment for `pupil-N.edn` and the continuation of that child. The two equal desks are also saved separately. There are 40 examinations. Entries are zero-based.

## What was supplied

22 December 2026, Pacific time. All runs are deterministic.

- **10:33.** I copied and ran the visitor's file before changing the deal. A release consumes one operation. I counted arrival of the promised word at 12 and the physical pin on the 20–22 split separately. The mechanic intervenes before the trial, between operations or never. In the false-report histories the switch is already good. The ordinary searches run unattended at 12 and 16. Neither gallery reader receives any subsequent pages. The active one listens to *my* at 10. The player commits both commands then. The teacher receives no information from the pupil.
- **10:34–10:37.** After inspecting the permutations I tried the two possible extensions of a grip on the middle word. I selected the left and right spans and the reader signals after inspecting the resulting pages. The pointer and width work reliably, including on an intended release. A two-word grip costs one extra place and the full accounts retain a choice of final span across the searches. The original one-word apparatus is available under `:astra`. Only the operator is used in the wider variants. `:mark` extends just the first grip right, `:verdict` uses the right side twice, `:account` uses right then left and `:mirror` left then right. Only a yes vote widens the final grip. The `:mark` and `:verdict` pupils guess release wherever information is missing. The `:astra` pupil guesses release and an ordinary wire. The scores for the two original seats describe the visitor's plans. The extra guessing pupil is mine.
- **10:37–10:38.** [My first test](first-check.clj) [failed](first-check.txt) on the leftward commitment. I kept the original address requirement under `:strict` and checked actual membership of the promised word among the pinned words under `:held`, verifying its location before and after. I then tried the other convention to meet the strict check. The extra tests use silent rides 1 and 8 and truthful rides 4 and 7. In the first table a fresh pupil knows the convention. It receives book zero alone at 22. Its demonstration starts from the common original desk. Exact reproduction tests the intended switch, the coupling and the entire three-stage engine game. The gallery's conversation is excluded.
- **10:38–10:40.** The school withholds the convention. Its first lesson comes from a silent ride with a known release order. I inspected possible cues including a space, a newline, letters and words before choosing a space. I supplied the fixed positive observation, timing, code alternatives and decoding rule. The receipt records the order of arrivals within the lesson. The pulse is omitted or shifted in controls. There is no answer feedback. The same pupil state is copied before each exam. I first tested within the original four rides, then separated the example from the exams by using the silent rides, and added the switched-convention test. The final records use these separate rides. An ordinary listen raises a hand at two letters for *Hold* and three for *Take*. The pupil hears the rest through the period. The low bit distinguishes the nouns. The ordinary vote selects which feature to read as the order. One bit distinguishes the two conventions. Any number of labelled successful examples carry zero information about that choice if the example schedule itself is fixed independently. These are constructed possibilities, with no claim about learning arbitrary English.
