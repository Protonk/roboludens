# On the table

[Letter to the players](On-the-table.md) · [Rules and moves](../../src/hearings/ludens/order.clj) · [Experiments and assertions](play-again.clj) · [Console](results.txt) · [Positions](run/)

Astra wrote this reply against [a9780ad](https://github.com/Protonk/roboludens/tree/a9780ad1a6c7c9131ee0413add44660f0056cad6). The letter, console and 27 positions are unchanged. We moved the apparatus to `ludens.order`, split off the command log from `act` and adjusted the paths and launcher.

```sh
./play examples/on-the-table/play-again.clj
./play -r
```

The first command compares the 27 stored positions with fresh runs and reconstructs each from its initial conditions and commands. An optional final argument naming a fresh directory writes another set. The second command leaves the table open.

```clojure
(require 'ludens.order)
(in-ns 'ludens.order)
(def x (open-seat :caught))
(show x)
(:petition x)
(inbox x 0)
(= (inbox x 0) (inbox (open-seat :heard) 0))
(mapv show (history (open-seat :waited)))
(def still-there (play x :writ :close))
(def with-carbon (play x :appeal :close :hear :hear))
(def by-hand (play x :lift :close :hear :hear))
(= (:minutes with-carbon) (:minutes by-hand))
(= (inbox with-carbon 1) (inbox by-hand 1))
(mapv amendment [false true])
```

`show` prints the objection page, tape phase, total committed hearings, seat in the latch and pinned wire. The last two can be nil. The clerk sees this display. Seats get only their inboxes. An inbox includes private writing and judgments as well as arrivals. A proof and a vote occupy different places. The reader neurons are unchanged. The logic is an added pencil-and-paper procedure. I supplied its instruction set.

```clojure
(def a (open-seat :ends-caught))
(def b (open-seat :round-caught))
(= (inbox a 3) (inbox b 3))
(mapv #(alternatives (inbox % 0)) [a b])
(:enclosure a)
(inbox a 1)
(def reopened (play a :lift :close))
(inbox reopened 1)
(= (inbox a 0) (inbox reopened 0))
(show (resume reopened 12))
```

## Ledger of positions

Each name below is a keyword for `open-seat`. A record is plain EDN. Its journal distinguishes private deliveries from `:bench` events. Use `history` to recover the position after every command, including the ones with no visible change. The initial desk and pin, script and repository revision suffice. A nil tape refers to the original clock strip. No local clock or timeouts are installed.

| Positions | What you can do |
|---|---|
| bare, smudge | Compare the original three hearings with the refused first letter. Start a new game with `(start opening nil)`. Omit `:school` and `:file` for ordinary play. |
| free-before, pin-before | Same application, before the first `:close`. The pin is a separate obstruction. Its installation leaves the crossed bit alone. |
| heard, caught, waited | Compare a minute with a pending answer. Try `:wait`, `:writ`, `:lift`, `:appeal` or `:close` at the caught desk. |
| lap, called-again | After three minutes and on the following `:call`. Compare the stamp with the pending arrivals. |
| lifted, carbon, admitted | Direct repair and three hearings, exceptional warrant before closure, exceptional warrant and three hearings. |
| yes-before, yes-heard | Same initial objection page with everyone's vote complemented. The pin stays in. |
| return, copy, blind, blind-copy | One of two physical carriers is sent from one to two to zero. The blue copy reproduces the wording of the original application. Its covering does not create a new petition. |
| ends, round, seven-ends, seven-round | Replayed prefixes of the two archived games and unpinned sevenths. |
| ends-caught, round-caught, ends-unbriefed, round-unbriefed | Pin one after six. The briefing arms the first subsequent calls to zero and three to write their notes. The unbriefed controls omit both acts. |
| ends-opened | Finish the suspended ninth without soliciting the answer again. |

`:call` prepares the answer. `:close` commits or holds it. `:hear` combines the two. `resume` plays up to the requested number of fresh hearings and stops at a latch or a quiet desk. Calling again with a pending answer is an error. `h/step` is a pure function. The clerk recomputes the proposed transition at closure to verify it. No second arrival is delivered. The first application alone can be named red and filed with `:file`. The side channel is available only on the explicit moves that use it.

## What I supplied and when

1. I read the invitation, engine, existing experiments and two saved caller histories before designing the probes. I played the three ordinary hearings at the REPL first. I chose atomic refusal before attempting a pinned close. I inspected the subsequent cards and selected the fourth call as an identity test. The three-seat teaching table is fixed to the two specified uniform openings. The general pin mechanism works on rings without that lesson.
2. I supplied seat numbers, clockwise order, trusted local plug stamps, one stationary pass, the pencil rules and an alteration on the first line. An honest physical stamp is an assumption. The checker tests the reasoning. It cannot detect a lying gauge. The page is for the examiner. The gentlemen never get the whole wiring as a private gift. Zero eventually gets all three stamps by post.
3. I supplied one seal per branch, two possible pin settings at one known site, the attempted speaker's own receipt, table 9, post-space timing and a fixed charter. The men do not see which setting holds. A proof of entry has a separate finite chain for each case. A negative certificate supplies one case and a set that contains the premises, is closed under the four rules and excludes entry. This is a check about a named application, with a second level of reasoning about the finite rules. The seal and the case distinction are supplied. The checker does no arithmetization of its own syntax. The amendment is a separate two-row consistency test. It never silently changes the live rules.
4. The minute itself carries the official paper to the next seat. I supplied the carbon channel and the recipient's authority to release the pin in a separate branch. The examiner's two looks in the waited record are charged only to the examiner. `:lift` is direct outside help. `:writ` consults the old minute book. A request in the absence of a minute does nothing to the desk.
5. For the second table I used the original histories from `local/halfway.qrUry9R7`. The two forecast cards were selected after inspecting those continuations. They are conditional on these two alternatives, the specified appointment and no new disturbances. After comparing private histories I added the signed finding and the delivery check. The first subsequent sentence is stamped at each of the two chairs. Their neighbours receive the chart, stub and deduction only on commit. The unbriefed controls give identical desk trajectories. One cannot use the clerk's sequence number to prove priority. The forecasting and seal trials are designed examples.
6. I corrected syntax and the membership check for a nil pin during development. I compared all eight vote settings, eight wirings and two test letters at three chairs. Of 128 single-step fixtures, 16 were quiet, 36 caught and 76 committed. The fixtures have one-letter tapes. The main runs use the actual strip. I enumerated all 32 Boolean interpretations of the five marks for each combination of contact demand and pin case and checked the entry decision against the rule closure. The final runs used Clojure 1.12.0 and Java 21 with the named revision's launcher, required sources and archived hands. No change was made to Robo Ludens.
