# After six hearings

[The game and argument](../../examples/halfway.md) · [Results](results.txt) · [Two silences](run/silence.edn)

Open [the first desk](joined-six.edn) or [the second](round-six.edn) at the next hearing.

```sh
./play -i examples/halfway.clj -r
```

```clojure
(in-ns 'halfway)
(defn take-over [name] (edn/read-string (slurp (str "local/halfway.qrUry9R7/" name "-six.edn"))))
(def x (take-over "joined"))
(def y (take-over "round"))
(h/page x)
(h/step x)
(h/step y)
(h/play (h/turn x 3) 18)
```

The full openings are [here](run/joined.edn) and [here](run/round.edn). The caller is visible to us, inaccessible to the readers. No elapsed count is used in choosing a reply. The next strip index is in the position, and the whole default strip is saved in [tape.edn](run/tape.edn). To play from a saved position with its own replacement tape use `(assoc x :phase 0 :tape "HT")`.

```sh
./play examples/halfway.clj
./play local/halfway.qrUry9R7/check.clj
./play test
```

The checker reloads all ordinary and compressed histories and verifies the arrivals and the toggling of the next objection independently of the table search. To keep another run supply a new directory to the example, then that directory to the checker. It compares with this run's printed results.

## Ledger

22 December 2026, Pacific time, Robo Ludens. The work stayed here. No change to the other paper.

* **11:11–11:16.** I read the two schools invitation, the clock and the earlier player examination. I adopted the two sentences and the space from the pupil's lesson. I inspected several words, whitespace and cue votes before using *my*. I knew which feedback I wanted. I supplied the rule that an addressed objection must be settled, the two possible plug changes, the four inputs to the table, who speaks first and the meaning of H and T. I expected table 9 to pass. Neither the elementary neuron nor its vote rule was modified. The experiment uses the ordered letters of the strip directly, one per hearing, with no use of the separate manuscript cursor's one- or two-place strides.
* **11:17–11:18.** The [first exploration](look.clj) began with three no votes and one crossed lead. The [output](look.txt) includes three timings of the same computation. I subsequently gave the two main circles the previous three letters at phase zero. I tried the rotating caller to keep two objections apart and noticed the matching six hearings after running the two callers. I scanned the circular strip for the longest omissions after seeing the short losing runs. Numbers such as 8,269 are selected examples.
* **11:19–11:22.** The two circles start at the same tape phase, with a common appointment to join before 0. The 64 pairings are the Cartesian square of the eight settings with the sole objection at 0. They include fresh openings that need not have a past on an endless orbit. With the single timing fault, chair 1 receives the pulse before the space on the first T. Both circles have had exactly two hearings when joined. The ordinary timing resumes even on a silent side, except in the permanent treatment. No plug is altered at those joins. The caller on the joint circle inherits the common chair index. I selected the two finished rings with identical receipts after examining those runs. In [silence](run/silence.edn) both use the rotating caller from the outset.
* **11:23–11:26.** I added the [mechanic control](mechanic.clj) after seeing the benefit of an early pulse, then included it in the example. The output plug can follow the actual input plug. In the single-circle controls with this linkage, ordinary and early hearings make different readers and wirings but identical pages. Three hearings after the fault even those differences disappear. See the two pulse-coupled files. The first comparison of compact histories included their different final entries in the dictionary. I corrected it to compare the decoded common prefix. The first independent test of the rotating caller incorrectly applied the fixed-end priority and was corrected to search backwards. I also corrected an argument count in the file checker. No player changes were needed for those checks.
* Six exact returns of 196,608 physical hearings, the paired failures and all short trials were preserved. Recomputing TABANRNG at 18,432 bits gave the stored 65,536 letters. The second run agreed byte for byte. The finite clock is a condition of the recurrence claims. There is no assertion that a nonrepeating extension would have this period.

In `run/`, files beginning with `before-` and `after-` give each numbered table's 64 games, with vote mask outermost and wire mask innermost, chair zero the low bit. The direct joins are in `joins.edn`. The files named after two timing choices, and `mechanic.edn`, keep both prior games and the joined suffix. `missing-` files give the pairs separated by a single table entry. In the six `-return` files each dictionary index represents one arrival record, with phase implied by the initial phase and position in the string. All receipts remain available to the next examiner.
