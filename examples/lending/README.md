# May I have one switch back?

Two travellers have come home using one another's B. The loan is still
outstanding. The left traveller made the same journey in both hands.
I want to ask her about the **right** traveller's departure.

Run `./play lending` from the root.

```clojure
(mapv :home here)    ; [[true true] [true true]]
(answers here 0)     ; [9 9]       leave B where it is
(answers here 15)    ; [9 9]       give back the whole thing
(answers here 1)     ; [-9 9]      give back just the first switch
```

Each line starts afresh at the two [saved homecomings](home.edn).
The question consists of a reciprocal exchange followed by A, B. Read
the far wire, then play B, A. Both travellers are home again. They can
undo the exchange too.

```clojure
(def live (:end (first here)))
(def reply (ask live 1))
(:answer reply)
(= live (exchange (:end reply) 1))
```

The visitor knows which result belongs to which departure. The only
things the apparatus gets are the specified exchange and the contacts.
No one hands the traveller a name for either answer.

## What the right traveller sent back

Each learned hinge has four switches in series. One reverses the sign
when set. Two reversals cancel. Read the first switch at the right of
each four-bit number.

| Right departure | B held by left | B held by right | Left gets back | New B held by left | Far wire |
|---|---|---|---|---|---:|
| +3 | 0010 | 1101 | 1 | 0011 | −9 |
| −3 | 1011 | 1101 | 1 | 1011 | 9 |

The **same bit arrives**. In one hand it changes the parity of the
borrowed B. In the other it leaves it alone. The difference was already
in the borrower's possession. She could spend the rest of her life
playing A and B with the whole loan intact and never show it on a wire.

This hand came from seats 0 and 2 of seed 0. I selected it after inspecting
the answers. The left departure is +3, pulse 9, bridge −4. Try a different
pair with `(twins (cohort 0 :whole 1024) 1 3 25 -4 -3)`.

## The education

Each hinge has four threshold neurons with four signed four-bit weights
apiece. The inputs are the old inclination, bit four of the lone pulse,
its sign and a constant. A nonpositive sum sets the reversing switch.
A and B reuse the same weights. Each writes its own four switches at the
instant of the local lesson in [Agnesi](../agnesi/README.md). The live
machine has 64 bits of weights, eight learned switches, three signed bytes
and the spent crossing, given the wiring and clock. The two cached signs
of the swaps are determined by the switches. The clerk's accounts cost extra.

There are two time scales. A survey teaches the switches. Over repeated
surveys a seat gets a proposal to change one, two or four rows of weights.
It compares the number of failed returns with and without the change.
It keeps the better weights and breaks ties with a supplied coin. A fresh
survey resets the switches. The weights persist. We are measuring which
distinctions the educated machine makes on its **next** survey.

The only reward is getting one's own exact signed pulse home. Everyone
tries all 32 combinations of two magnitudes, two pulse signs, two bridge
directions and two independent opening signs per traveller, with each of
the five other seats and 24 loan opportunities apiece. This costs 3,840
return judgements per alternative. A solitary seat repeats its own
returns on the same schedule. Offers, coins and starting weights match
across the six schools. A pass visits each seat once, in order.

The [protocol](protocol.md) gives the schedules and changes after seeing
results. Each switch travels three times in 24 in every lending school.
Whole lends all four together. Singles lends one at a time. Fixed, Pairs
and Odd even agree on which six occasions call for a loan.

## What survives

I freeze the weights and change just the traveller's opening inclination.
The observer knows the machine, the pulse and the bridge. Can the observer
distinguish the two histories from the complete live position at the turn?
Can the observer distinguish them from the unaided return on the wires?
The clerk's log is excluded. The last column tests everyone on the same
whole-B exchange with classmates, whatever their earlier schooling.

| School | Live position differs | Wire journey differs | Home with classmate's B |
|---|---:|---:|---:|
| Alone | 87.1% | 51.3% | 49.5% |
| Whole | 75.0% | 0.3% | 99.7% |
| Fixed | 68.8% | 24.0% | 75.3% |
| Pairs | 66.7% | 23.7% | 75.7% |
| Odd | 65.6% | 22.7% | 79.2% |
| Singles | 62.8% | 37.8% | 57.3% |

These are the means over seeds 0–31 after 1,024 passes. Every seat got
home unaided on every deal. The initial 128 passes had given Whole only
78.9% on its loans. Pairs and Odd, the comparison I first cared about,
were nearly tied on retained distinctions at 128 passes and remained
close at 1,024. Changing which switches travel together changed more
than one thing, including how often a traveller borrowed.

I repeated the longer run with seeds 32–63. Whole against Alone reduced
the distinctions visible on the wire in **all 32** matched classes in
each panel. It reduced distinctions in the complete position in 26 of
32 in each. In six of each 32 the complete position retained **more**.
The second panel's Whole machines got home with a classmate's B 99.2%
of the time. With a member of a different Whole class the rates were
48.8% in the first panel and 49.2% in the second. Every ordered pair of
different classes within a panel took part. The reward permitted several
mutually incompatible conventions.

For a related test of what a population learns to do with a new partner,
see Michel and colleagues' [Revisiting Populations in Multi-Agent
Communication](https://openreview.net/forum?id=n-UHRIdPju). Their agents
exchange messages. Here the part that acts changes hands.

I then asked the question at the top of the page, after selecting only
pairs of hands in which both travellers came home in both histories.

| Whole | Seeds 0–31 | Seeds 32–63 |
|---|---:|---:|
| Matched questions tried | 15,360 | 15,360 |
| All four returns succeeded | 15,300 | 15,180 |
| Different answers with no switch returned | 0 | 0 |
| Different answers with all switches returned | 0 | 0 |
| Different answers with switch one returned | 5,156 | 5,316 |
| Some single switch produced different answers | 10,032 | 9,894 |

That last line lets the clerk try four separate interventions. It is an
upper bound on what choosing one switch can reveal. There is a mechanical
reason for the zeros. With either complete B, successful homecoming fixes
the product of the two signs. Undoing the journey with those signs must
give the same far wire. If two borrowed settings differ in an even number
of switches, returning one of those switches can break the agreement.

## The first disagreement

```clojure
(def start0 (start 0 6))
(def alone (educate start0 :alone 4))
(def whole (educate start0 :whole 4))
(= (l/replay alone 16) (l/replay whole 16))    ; true
(= (l/replay alone 17) (l/replay whole 17))    ; false
(mapv #(nth (:log %) 16) [alone whole])
```

Seat four in solitude declined a tie, 960 misses either way. Its
counterpart accepted the very same proposal, 1,068 misses down to 1,062.
Try the two new machines with −9 and bridge −4. The solitary one can
still distinguish the departures. The lender has lost the distinction.
Now try −25 on the same bridge. The lender shows a difference on the
return wire that the solitary machine keeps to itself.

## Taking over

```clojure
(def change-of-school (educate (l/replay whole 17) :singles 40))
(inspect (:end change-of-school))
(transfer (:end change-of-school) [1 2 4 8])
(report (study (range 4) 128))
(verify)    ; rerun both panels, compare exact counts and the two saved hands
```

[Work at the REPL](../lending.clj) · [Mechanism and clock](../../src/gates/ludens/lending.clj) ·
[All class scores](results.edn) · [Checks](../../test/ludens/lending_test.clj)

The clock uses a seeded Java Random for initial weights and a separate
draw keyed by seed and comparison number for each offer. Supply another
clock as the fourth argument of `educate`. A vector of up to 24 masks
can replace the named school. A zero means no exchange. The clerk batches
the eight possible local inputs into bytes to count misses. The tests
compare those counts with the physical game for all sixteen masks.

Can the borrower discover **which** switch to ask for before anyone tells
her what the question is going to be?
