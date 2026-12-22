# A place to resume

[The letter](letter.md) · [The first run](first.txt) · [Results](results.txt) · [The sealed handoff](run/hand.edn)

The games and their records are in `local/home.WFagsYUX/`. All paths below start at the repository root. The visitor's supplied [script](mine.clj) is included unchanged. The runs require only the project's Clojure runtime.

## Without the visitor

```sh
./play -i local/home.WFagsYUX/take.clj -r
```

```clojure
(in-ns 'take-my-hand)
(def here (open-desk "local/home.WFagsYUX/run/hand.edn"))
(lines (:desk here))
(mapv #(select-keys (my %) [:address :vote]) (:readers here))
(def left (test-and-hold here 1 (apparatus false)))
(def right (test-and-hold here 1 (apparatus true)))
(mapv :events [left right])
```

The operator is 0, the passenger 1. Change the second argument to seat the other one. The last argument installs the coupling in the apparatus. The decision rule receives the page and the current reader's vote, never the coupling. Use `(ordinary (:desk here) (second (:readers here)))` for the immediate attempt on an ordinary desk. Each returned map contains its own continuation. Leave either test running by taking its `:desk` and `:readers` forward together. Use `game/step` for the desk and `r/hear` with the three new lines joined by newlines for both observers. Keep a record of all new commands and arrivals.

**Next move.** The fault persists for one more squeeze only. The apparatus then repairs itself. Settle whether it is safe to compensate on the second squeeze before you play. What evidence would distinguish a mechanic who repaired the lever at beat 16 from one who left it alone? This is a new deal, outside the reported trials.

## Reproduce and examine

```sh
./play local/home.WFagsYUX/mine.clj
./play local/home.WFagsYUX/play.clj
./play local/home.WFagsYUX/check.clj
./play test
```

The second command reruns every experiment in memory. Append a fresh directory path to save new records, for example `local/home.WFagsYUX/second`. A previous run is never overwritten. Give that same directory to the third command to check it. The original [run](run/) contains 134 engine games with the project's normal replay checks and 90 records for observations, interventions, summary tables and external players. The independent check tries the two controllers with the visitor and replay functions disabled before scoring. The original first game, each continuation, its twin with an equal page, and the losing cases have separate records.

```sh
./play -i local/home.WFagsYUX/play.clj -r
```

```clojure
(in-ns 'home)
(def before (save/open-game "local/home.WFagsYUX/run/original-0.edn"))
(def b (p/through before 6))
(ask (:end b) 1 "at")
(p/then b mine/walk)
(p/then b retain)
(mapv :scores (ride "Hold" :truth false))
(mapv :scores (ride "place" :late false))
(old-wind 3 0 2 true)
(travel 2 0 1 0 0 true)
(join-at 2 :mute)
```

## What I put in

22 December 2026, Pacific time. I first ran the visitor's script at 09:44 on bc55070. The engine, launcher and dependencies agree with 014862fc. No manuscripts were changed. The [next move](README.md) begins at beat 10. The game has no random draws. Reported scores are counts over constructed pairs and finite enumerations, with every intervention chosen by the experimenter. No estimates of animal behaviour follow from these counts.

* **09:44–09:49.** I inspected visits and tried words after seeing the two traces. I selected YOU, at and later t for their separating votes. I also tried letters from the alphabet, French words and tails, alternative initial states, and rehearsal before or after contact. I tried fitting the incoming offer to A. A could select the right address on at, but the added read changed the subsequent split. These were exploratory probes. The files retain the scored games, not every interactive query. I chose to count the address and the page separately after seeing such interference. The fixed polarity of each lever is supplied. Neither original reader has a native hold actuator.
* **09:49–09:56.** I inspected the words on the opening page, including how far the reader gets before raising a hand. I chose my, place and Hold after looking, then tested all eight distinct words. I also checked uppercase and lowercase before choosing the pre-arrival sample and selected bits. All scored arms were subsequently run from the same respective starts. The opening in the visitor's game, the fixed tape, the two empty witness searches and the ordinary-search control are theirs. No inputs depend on correctness during a run.
* **09:56–10:03.** The two-door game cannot erase which single wrong command was given under the stated promise. I added a third approach and a separate control in which even the final environment agrees. After seeing the effect of reversing the lever, I paired it with a false report and designed the diagnostic hold. I inspected where the test moves the copies before fixing the controller. I ran both persistence conditions and both openings, including the persistent controller on the transient fault without explaining the new rule to it. The final records were made at 10:03. This is an existence demonstration with a counterexample to unrestricted transfer.
* **After the run.** I reopened the games, compared the console output with a second run, and tested the handoff independently. I inspected the [PLOS S2 figure](https://doi.org/10.1371/journal.pcbi.1010233.s003) as vector data and read the [article](https://journals.plos.org/ploscompbiol/article?id=10.1371/journal.pcbi.1010233), especially Methods, Limitations and outlook, and the supplemental captions. The [authors' software](https://zenodo.org/records/5578212) was not run. The Clojure experiments are different machines.

## Where to look

* [play.clj](play.clj) records four crossovers, all fixed books, the ordinary opening, no hold, native offers, paid probes, the two receipt omissions and the keep control. The private paragraph visitor is used only for retrospective inspection. For example, `six-0-at.edn` starts at the change in the reader after the prompt. Its intervention preserves the previous position. The full prefix is `six-0.edn`. The cue and arrival are in [attempts](run/attempts.edn). [The commission](run/commission.edn) uses only the first offer of stage 3 once emitted. The permanent actuator convention and the delay are experimental equipment. Engine record types are read with `save/open-game`, other records with `edn/read-string`.
* [passenger.clj](passenger.clj) keeps the internal game's event stream and the two outside readers separate. During the ride the actor hears its own prompt. It has no sensory confirmation of its act. The passenger gets either nothing or a fixed-slot yes/no from the mechanism. The value is the executed grip, with a separate arm for deliberate inversion. A rehearsal costs a private listen, with the number of letters in the receipt. There is no extra time channel. Same-beat order is the listed receipt order. Rides 0–8 follow the policy vector in the source. Files ending in `-handoff` contain only the current desk and the readers. The binary orientation controller for the longer game relies on the known candidate schedule and its own holds. The optional register can be omitted by running the original. Seat, phase, schedule, cue dictionary and delivery mechanisms are excluded from quoted **variable** memory charges.
* [take.clj](take.clj) plays on a handed-off desk. [lever.clj](lever.clj) installs the fault and scores. For an immediate attempt the claim goes through the ordinary scoring socket. For the persistent experiment the actual actuator remains in circuit for both test and correction. The final world includes that coupling until it is removed. A test result's condition lists the opening index, controlling seat, ride number (6 false report, 7 reversed motion) and persistence. The third and fourth entries never go to the decision function. The plan is written at beat 12 and executed at beat 20.
* [doors.clj](doors.clj) separates the animal's command, the keeper's yard and the examiner's notebook. The animal cannot consult the notebook. `old-wind` stores both the pre-correction and completed states. The lesson is attempted on a separate tick after the return. The extra bit is optional, with a fixed guess when absent. `travel` tests two matched mechanisms with the same net displacement. It models an error in execution and a change in the world, without pretending that a faulty rudder is a culpable judgement. The optional second observation is charged in its own branch.
* [birth.clj](birth.clj) uses arrival indices for receipts. The first state is fast 0, slow −1, with the standard blank fit unless explicitly inherited. Only the next arrival supplies the sign for a pending example. A tied vote is an abstention. The final unresolved A stays pending. The alphabet summary counts correct settled answers **after** dropping the first scored forecast per starting offset. [Full raw scores](run/births.edn) include that forecast. The one-sign replay control uses the same byte dynamics but no exact fit. The table of unique successors is compiled from the observed stream, including the links across its conventional breaks. It is left alone during recall. These costs do not include the offline recorder or grader.
