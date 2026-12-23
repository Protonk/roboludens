# Who told her to turn round?

Run `./play agnesi` from the root. Two wasps have made their surveys.
Each has the use of A and B. Each has spent her one crossing of C.

```clojure
(show plus)
(show minus)
(= (:end plus) (:end minus))
(show (then minus :b :a))
```

Each row gives the contact, the three wires, the settings of A, B and C,
and any extra bit you paid to keep. The clerk can show you both journeys.
Give a new player `(play (:end minus))` and the clerk stays behind.

| Contact | First journey | Second journey |
|---|---|---|
| Departure | 25, 0, 0 | 25, 0, 0 |
| A | 7, 24, 0 | 7, −24, 0 |
| C | 0, 24, −7 | 0, −24, −7 |
| B | 0, 0, 25 | 0, 0, 25 |
| B | 0, 25, 0 | 0, 25, 0 |
| A | 25, 0, 0 | 25, 0, 0 |

**The last occasion to tell the journeys apart was at the input to B.**
By the time B has put down its answer and learned from it, the entire live
positions agree. Nobody has yet made a move towards home.

I called the opening arrangement of the wires home. The hinges never
receive that judgement. They keep their education when the wires come home.

## Leave the clock running

```clojure
(def twelve (wind (deal -3) 12))
(show twelve)
(= (nth (replay twelve) 6) (nth (replay twelve) 12))
```

The wheel offers A, C, B over and over, passing over spent contacts.
It sees which contacts remain and keeps its phase. It never looks at a wire.
The fourth contact, A, meets two zeros. Home comes at six, lasts through
seven and comes again at twelve. The first and second returns agree even on
the phase of the wheel. Departure and return agree only on the wires.

## What changed at the hinge?

A touches wires 0 and 1, B touches 1 and 2, C touches 2 and 0, in that order
of sockets. I set A and B both to 3 or both to −3. One choice, installed
twice. C starts at −4. Try `(show (trip (deal 3 {:b -3})))` to break the
agreement.

On the Witch of Agnesi of diameter four, divide the height by four to get
16/(16 + x²). The corresponding projection onto the line through (4,x)
has that fraction in its upper left corner. Twice the projection less the
identity gives the reflection

```text
              1      [ 16 − x²     8x   ]
R(x) =  ———————————  [                  ]
          16 + x²    [    8x     x² − 16 ]
```

At ±3 this divides (25, 0) into (7, ±24). At ±4 it exchanges the wires,
reversing both signs at −4. The [byte version](../../src/gates/ludens/agnesi.clj)
rounds three operations separately, ties away from zero, and wraps the
results as signed bytes. Holding the setting fixed makes the contact its
own inverse. The outside operations undo one another and the middle one
takes b to f(u) − b with u fixed. Rounding can change squared length.
Use `:rule :ideal` for rational reflections.

On a split from one occupied wire to two, or a reunion from two to one,
a plastic hinge samples the lone signal. A and B use the same
[majority vote](../../src/shared/ludens/neurons.clj) **after** moving the wires.
The old setting's sign, bit four of the signal (counting from zero) and
the signal's sign vote on the sign of a new setting of magnitude four.
Positive signs and set bits vote yes. The ideal control truncates the
sample towards zero for the bit vote alone. A swap can never trigger a
second lesson.

That costs three signed bytes, two bits per adjustable hinge and an
availability bit for C, given the fixed wiring and rules. Arithmetic uses
wider temporaries. The Clojure objects, clerk's receipts and clock cost
extra. This is a one-shot local rule. I supplied the geometry, the matching
settings, the pulse and the order of contacts. There is no reward signal.

## Could she have managed without learning?

```clojure
(census)
(census -3 25)
```

All four hands reach (0, 0, 25) by A, C, B. The census visits every live
position reachable from there by **any** finite word in A and B, including
the empty word. It stops when every successor is accounted for.

| Who learns | Positions for either starting sign | Home among them |
|---|---:|---|
| Neither | 65 | No |
| A | 25 | No |
| B | 13 | No |
| Both | 3 | Yes |

There is a separate check for the ideal reflection. Once C is spent, let
a and b be the two remaining settings. They stay fixed in these hands.
Both contacts preserve 16u + 4av + abw on wires (u,v,w), since a reflection
fixes its axis. At the turn the value is 25ab. At home it must be 400.
Only the last row qualifies, and B, A does it.

The single crossing matters. Give C back from the outset and play the exact
reverse order.

```clojure
(show (then (away (deal 3 {:once #{} :plastic #{}})) :b :c :a))
(show (then (away (deal 3 {:once #{}})) :b :c :a))
```

The frozen machine visits every outward arrangement in reverse. The
educated one gets home too. Watch C exchange two zeros. All its hinges
now exchange wires, so **no sequence whatsoever** can make two occupied
wires out of one. Even a player with the clerk's book cannot perform the
old journey on that instrument.

### How small?

Count sites and links in the nearest-byte game. Start with one occupied
site. Allow one two-socket hinge per unordered pair, no outside writes,
and require the frozen control to reach the same turn yet have no way home.

A forest cannot do this. Each single-use edge cuts its tree in two.
Before its use the side away from home is empty. Touching a nonzero value
on the home side sends something across, for every allowed setting and
every nonzero byte. The [tests](../../test/ludens/agnesi_test.clj) check
both socket orders. No subsequent internal move can empty that entire side,
since each fixed contact is invertible and fixes zero. So in a successful
hand every spent edge must have touched two zeros. The frozen control,
reaching the same turn, must likewise have left those sides empty. It can
omit those contacts and reverse all the others. That contradicts the
requirement. The smallest simple cycle has three sites and three links.

## Can she teach someone else?

Change one bit of the opening pulse. 25 is 00011001. 9 is 00001001.

```clojure
(show (back (hands "nine-plus")))
(show (back (hands "nine-minus")))
(census 3 9)
```

At 25 the two votes from the signal agree and overrule either old sign.
At 9 they disagree. The old sign decides both ties. On the first move home
the middle wire carries **9 or −9**. Both machines still get home. Both
remain physically incapable of making the split. Either can now tell a
mechanic which split to make. Try 75 for the same effect with the original
triangle scaled exactly threefold.

At 25 ask A to keep one bit before giving up its old sign.

```clojure
(def marked (trip (deal -3 {:keep :a})))
(def home (:end marked))
(def legs (retrace home))
(= (reverse (path marked))
   (concat (path (first legs)) (rest (path (second legs)))))
(mapv path (retrace home (not (:bit home))))
```

For these two possible histories one bit is necessary and sufficient to
choose the right account. The mechanic supplies considerably more to act
on it. From home run A, B, renew C, reset A and B under the public matching
convention, freeze them, then run B, C, A. The two hands in `legs` record
the positions on either side of the repair. The last line lies to the
mechanic. **She gets home by the other wasp's journey.**

## Working papers

22 December 2026, starting from `6054e2b`. I chose 25 from the 7, 24, 25
triangle. Truncation left a stray unit at B. I kept [that turn](stray.edn)
and used nearest rounding for the census. I first tried letting the sign
of the lone signal decide the new setting by itself. After seeing the
collapse I gave the old sign and the existing feedback bit a vote, tried
75 and scanned positive byte pulses 1 through 127. I selected 9 after that
scan. I added the repeating wheel after the five-contact trip worked.
Everything here is deterministic.

[Plus](plus.edn) · [Minus](minus.edn) · [Nine plus](nine-plus.edn) ·
[Nine minus](nine-minus.edn) · [REPL](../agnesi.clj)

```clojure
(def here (open-game "examples/agnesi/stray.edn"))
(show (through here 2))
(save! "local/another-way.edn" (then here :a :b))
```

Give another player the machine at six or at twelve. Allow her as many
turns of the wheel as she likes. Which homecoming did she inherit?
