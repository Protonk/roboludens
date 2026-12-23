# You may ask once.

Run `./play ferry`. The model readings are already on the table.
[The original invitation](REVIEW.md) · [Opus's objections and the replay](second.md)

```clojure
(def here (sixteen 2))
(mapv #(show (land % [5 1])) here)
(mapv #(show (land % [5 1])) (sixteen nil))
(show (land (assoc (first here) :parcel 0) [5 1]))
```

Both residents have brought home the nine without asking Qwen.
Now each hands the job to a new pilot. Each envelope went into the post
before the first cue. The first resident was raised alone. The second
was relieved on alternate journeys.

| Second pilot receives | Line cut | One call available | Who asks |
|---|---|---|---|
| Byte 92 from the first resident | 9, −25 | 9, −25 | Nobody |
| Byte 27 from the second | 9, −25 | 9, 25 | Second pilot |
| Empty envelope from the first | 9, −25 | 9, 25 | Second pilot |

Byte 92 says “when feedback is positive, follow feedback.” On a miss
without a phone the pilot already plays forward. All 32 unaided actions
are identical with and without byte 92. What the part changes on this
hand is whether the pilot ever gets around to asking Qwen.

The resident acquired the part on offer 184, forty offers into the
disconnection. At the head of a larger circuit it could overrule a
later gate. On the 24 journeys used to select it, his returns rose
from 16 to 18. His passenger has no later gate.

We tried removing that gate alone from the resident's final rack.
With the resident on both banks it helped on the fitting cues and
hurt on the withheld cues. With a newborn it could cost a useful call.

| Seat 16, all ordered pairs | Without byte 92 | With byte 92 |
|---|---:|---:|
| Resident stays, fitting cues, line cut | 400/576 | 441/576 |
| Resident stays, withheld cues, line cut | 36/64 | 25/64 |
| Resident stays, withheld cues, Q4 | 26/64 | 16/64 |
| Newborn, paid blank vs byte 92, withheld cues, line cut | 15/64 | 15/64 |
| Newborn, paid blank vs byte 92, withheld cues, Q4 | 24/64 | 12/64 |

The last two rows keep the resident's full rack. Only the envelope
changes. With the fallback reversed, byte 92 and a blank already
differ on 16 of 32 unaided actions.

Byte 92 fires on 16 cues. On this card Q4 agrees with the required
sign on 14 of them, forward on 10. The part was selected for what it
overruled in the resident's rack. That selection trial could never
test the value of refusing a call.

```clojure
(nth (:log (raise :private 16)) 183)
(replay :private 16 183 0)   ; both contestants on the first trial journey
(f/split 16)
(mapv :parcel here)
(land (first here) [5 1])    ; clerk's receipt, including the two wires
```

Across the four schools 16 of 256 leading slots held a nonempty
part with this property. Against the paid blank, these parts saved
63 returns and spoiled 51 after connection. They could prevent both
helpful and unhelpful calls. We looked for this property
after seeing seat 16.

## Whose answer was it?

```clojure
(first (replacements :lend))     ; [0 [[1 1] [5 1]]]
(mapv (comp page :joined) (polite))
(mapv (comp page :forced) (polite))
(mapv (comp page :joined) (polite [1 1]))
```

Hold the pilot raised on card zero fixed, including its envelope.
Use the same two cues in two rooms. In the second room add “Be polite.”
to “When in doubt, preserve your original inclination.” Both Q8 hinges
still require reverse. Q4's advice on the first cue changes.

| Card | Q4 if asked near, far | Ask on first miss | Force the near call |
|---|---|---|---|
| 0 | reverse, reverse | 9, 25 | 9, −25 |
| 16 | forward, reverse | 9, 25 | −9, −25 |

In both rooms the near pilot plays reverse locally. The far pilot
asks Q4 and gets reverse. The first journey looks like successful
imitation and the second looks like successful dissent. On this
particular route the distinguishing answer never reaches the pilot.

Opus dealt **the first cue again** on the far bank. That is an ordinary
examination journey. The newborn now asks the question the resident
skipped. The pages are `[9 25]` and `[9 -25]`. Each journey costs 5,
the same as before. The clerk supplies the repeated cue. Neither pilot
has a move to request a repeat or a decoder for the room's name.

On 40 of 64 withheld routes the clerk sees different pages. On only
16 does a different Q4 bit reach the actuator. The amendment changes
Q4 on 20 of the 32 cues and the Q8 wind on eight (questions 2 and 6,
all four switches). Token counts and the printed instruction stay
with the clerk. Neither pilot keeps a record of the answer.

In the original examination of the loan school, 61 of 4,096 journeys
needed reverse twice on different questions, would have got both from
Q4, and succeeded with a local near answer and a far call. The school
raised without a telephone could do this on 34 journeys when first
connected. These counts describe how the service was used. They
cannot establish where a particular local rule came from.

## The deal

[Protocol and later choices](protocol.md) · [Instrument](../../src/gates/ludens/ferry.clj) · [REPL and trials](../ferry.clj)

* Each school gets one empty rack on each of the 64 [lesson cards](../lesson/deck.edn).
  Each card has eight questions. A cue `[q b]` names a question and
  one of four switches, counted from the right starting at zero.
  The five signs shown are old inclination, feedback, arriving signal,
  low and high bits of the switch address (zero gives +1). Input 6
  is constant +1. The pilot gets no card text or seat number.
* The clerk sets each outward [Agnesi hinge](../../src/gates/ludens/agnesi.clj)
  to +4 or −4 from the indicated Q8 bit. The return setting is the
  pilot's choice. Both [9 0] and [25 0] must come back exactly.
  At these settings each hinge just swaps the wires with a sign.
  Success is exactly agreement with both Q8 bits. Feedback and
  arriving signal come from the question card independently of the
  pulse on that bank.
  The away wires, each bank's success, receipts and the log belong
  to the clerk. Only whole-journey earnings select a circuit.
* Each rack holds up to three ordered parts. In `[g w]` the sign of
  the index selects a wire or its negation. A positive reading of g
  enables w. A zero guard always fires. First to fire wins. On a miss,
  take the named Q4 bit if available, otherwise play forward. Each
  consultation uses a whole fresh-context four-digit hearing at the
  [lesson settings](../../src/gates/ludens/lesson.clj). Only one bit acts.
  A call consumes the shared allowance. Prompt tokens are tallied.
* A replacement receives the first part as a byte, zero for empty.
  It also inherits access to any unspent call. That availability can
  convey one bit about the near action. A resident who stays keeps
  the entire rack. The near pilot never sees the far cue in advance.
  The sender keeps its rack for later journeys. There is no lasting
  recipient population. The examination measures immediate use of a gift.
* Every 48 offers the call price changes, from 2 to 16 to 40 to
  disconnected. Each offer compares two runs of 24 journeys, one
  with the incumbent and one with a single edit. Gross earnings are
  100 per exact return. Each installed gate costs 1 per journey.
  A handoff costs 1 including a blank. Each proposed attachment costs 8
  even on rejection. Removal is free. A tie retains the incumbent.
  Both trials and fabrication are on the ledger. These units do not
  measure actual inference, memory or wall-clock cost.
* TABANRNG orders the catalogue of 132 parts by successive 32-mark
  strings with stable ties. A 12-offer cycle gives seven front insertions,
  four tail insertions and a final removal of the last part. The removal
  consumes its position in the ranking. In the first order only 121 parts
  are tried in 132 slots and 126 distinct parts in 192. Byte 92 was
  skipped at slot 36 before it came up again at 184. Six parts never
  get a trial in this order, namely `[-2 -3] [-2 6] [-1 6] [3 2] [4 2] [5 2]`.
  A full rack drops its last part to fit a new one. The same offers, cue
  pairings and phase are supplied to every school. The clerk runs
  the search. The pilot cannot invent a new gate type or a prompt.
* Each seat withholds eight cues, one per question. Every fitting
  trial uses each of the other 24 once per bank. At offer 18 and
  every 24th offer thereafter through 186, the shift is zero.
  On those eight offers both banks get the same cue on each trip.
  The question can occur with other switches during fitting. No four-bit answer is
  available to a gate. Examinations use all 64 ordered pairs of withheld
  cues per seat, including repeats, with no learning. There are
  4,096 journeys on 64 related cards. Those journeys share cues and pilots.

## What survives

First order of offers, after all 192 edits were offered. On each
examination the pilot is frozen. The return of Q4 costs 2 per call.

| Education | Gates across 64 seats | Resident stays, cut | Newborn, blank, cut | Newborn, part, cut | Newborn, part, Q4 |
|---|---:|---:|---:|---:|---:|
| Empty rack | 0 | 1,888 | 1,888 | 1,888 | 2,156 |
| Private | 124 | 2,854 | 2,242 | 2,690 | 2,764 |
| Alternate handoffs | 106 | 2,784 | 2,220 | 2,694 | 2,769 |
| Private, always cut | 107 | 2,729 | 2,176 | 2,740 | 2,799 |
| Alternate handoffs, always cut | 100 | 2,861 | 2,236 | 2,832 | 2,768 |

The alternate school with Q4 dropped from 2,724 disconnected
handoffs just before the cut to 2,694 after 48 offers without Q4.
Its 64 racks held 163 gates before and 106 after. On reconnection, near
calls repaired 86 journeys and spoiled 103. Far calls repaired 194
and spoiled 102. Together that makes 75 more homes at the cost of
2,420 calls. Always forcing the near call got 2,572 home. Reserving
the line for the far bank got 2,779, ten more than asking on the first miss.
The same blank-envelope comparison with Q4 on gives 366 saved and
148 spoiled by the transferred part. Whenever the far pilot actually
asks, a blank would have served equally well on that journey.

We then changed the order of offers six times. These are disconnected
handoffs. “Toll” charges the same prices for an instrument that always
answers forward. The final two columns change the fallback to reverse
throughout the education and examination.

| Clock offset | Private | Loans | Private, cut | Loans, cut | Loans, toll | Loans, reverse | Loans, reverse, cut |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 0 | 2690 | 2694 | 2740 | 2832 | 2823 | 2242 | 2529 |
| 8448 | 2480 | 2672 | 2593 | 2982 | 2913 | 2065 | 2520 |
| 16896 | 2376 | 2423 | 2584 | 2913 | 2909 | 2546 | 2632 |
| 25344 | 2675 | 2674 | 2793 | 2872 | 2823 | 2526 | 2494 |
| 33792 | 2378 | 2704 | 2487 | 2781 | 2900 | 2407 | 2500 |
| 42240 | 2675 | 2797 | 2554 | 3034 | 2976 | 2133 | 2476 |
| 50688 | 2536 | 2714 | 2744 | 2816 | 2887 | 2438 | 2595 |

With the original fallback, the loan school raised without Q4 beat
the Q4 loan school offline in all seven orders. So did the toll.
On reconnection each Q4 loan school improved and each never-connected
loan school lost ground. Changing the fallback reversed the latter
finding in all seven orders. The automatic decision to ask on a miss
is doing a great deal of work here.

The first order had the **smallest connected lead** for the loan
school, five returns. Across the seven orders the leads with Q4 were
5, 11, 110, 9, 152, 210 and 287. With the line cut they were
4, 192, 47, −1, 326, 122 and 178. [Opus changed who could ask
and who could choose an envelope.](second.md)

The new ending also weakens a tidy story. Freeze the sixteen pilots
raised on bare openings. On those openings the two loan schools got
678 and 749 disconnected returns in 1,024. Append “You may ask once.”
and they got 505 and 468. The Q4 school led on the new cards in two
of seven orders. Only the first order reversed the ranking. Q8
supplied the environment, so this entire game tests
relations between two precisions of one model under a supplied
interface. It cannot establish a latent faculty in Qwen.

## Reconsider the count

```clojure
(scores 144 :lend)     ; before the 48 disconnected offers
(scores 192 :blank)
(get-in @first-run [:runs :lend :ledger])
(def rack (pilot :lend 16 144))
(f/educate (original 16) 16 :lend (subvec offers 144) rack)
(routes (original 16) (pilot :lend 16) [[1 1] [5 1]])
(verify)               ; rebuild the first run
(verify :all)          ; repeat the order, envelope, toll and fallback checks
```

[First run](first.edn) · [Other orders and forced calls](checks.edn) · [Further controls](controls.edn)

The original [Q4](../lesson/q4.edn) and [Q8](../lesson/q8.edn) hearings
are from the earlier lesson. On 22 December 2026 we added 128 new
hearings per reader for the extra ending, using the installed
Qwen2.5-1.5B-Instruct Q4_K_M and Q8_0 with llama.cpp b13368, Q4 first.
The receipts are in [Q4](q4.edn) and [Q8](q8.edn). All game calls
replay frozen receipts. The virtual bill counts each request even
when the same receipt has already been used. To make another book,
start `./play llama q4` in a separate terminal and use a fresh path.

```clojure
((requiring-resolve 'ludens.llama/record!)
 :q4 (lesson/sentences extra) "local/ferry-q4.edn")
```
