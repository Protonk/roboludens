# Will the gentleman yield?

I sat three readers in a circle and gave them one objection. When they had
settled it I meant to send them home.

I have a small difficulty. Depending on what they do with their hands
while changing their minds, this can take forever.

[The players](../src/hearings/ludens/halfway.clj) · [The experiment](halfway.clj) · [Checks](../test/ludens/halfway_test.clj)

[Take over after six hearings](../local/halfway.qrUry9R7/README.md) · [The earlier lesson with a single space](../local/again.EG3G7nCB/letter.md)

```sh
./play examples/halfway.clj
./play -i examples/halfway.clj -r
```

```clojure
(in-ns 'halfway)
(h/page a)
(h/step a)
(mapv h/page (h/replay (h/play ordinary 24)))
(def now (walk ordinary 6))
(h/step now)
(h/step (assoc now :caller :round))
(h/step (h/turn now 0))
```

To keep the hearings, append a **fresh** directory to the first shell command.
An ordinary game has a start, an ordered log, an end and a flag saying whether
there is any business left. Resume with `(h/play (:end game) 12)`. A position
is plain EDN. Long records use a dictionary of receipts plus the letters
indexing them. Use `check-record` to read one back. A hearing advances the
tape one place. At unanimous local agreement even the tape stops.

## The price of a hearing

Each reader has said yes or no to *my*. A lead carries this vote to the next
reader. A crossed lead conveys the opposite. If the word received there
contradicts the posted vote, print an exclamation mark at the receiving
chair. The public page shows only these marks.

Choose one objection. H calls on the lowest numbered objector and T the
highest. The letter also supplies the sentence the objector hears.

| TABANRNG | Sentence | Fast state at the period | After one space |
|---|---|---:|---:|
| H | Hold my place. | 7 | 0 |
| T | Take my hand. | 14 | 16 |

Immediately after that space the reader receives the disputed bit. Ask
*my* again. The two contrary votes cancel in the ordinary slow neuron.
Its third vote, feedback from bit 4, decides. After H the reply is no,
after T yes. Both replies leave fast 120, the slow vote just given and
an empty fit. The game stores this complete resting reader as a Boolean.
The [test](../test/ludens/halfway_test.clj) tries all 256 initial fast
states. No fitting or gradient updates occur.

The reader must settle the objection at this chair. It can change its mind.
If it stands by its word, reverse the incoming plug. This is my rule of
order. Before receiving the bit, the reader has committed to turn or leave
alone the **outgoing** plug, using only its old vote and the line. The four
decisions are independent. Each has two possibilities. I tried all sixteen
tables on all eight initial votes times all eight wirings.

| Old vote | H | T |
|---|---|---|
| No | Turn | Leave |
| Yes | Leave | Turn |

This is table 9, the sole table with any game still going at hearing 64 on
the ordinary deal. It had 32. The last of the other tables went out at 44.
The clock uses the repository's 65,536 TABANRNG letters cyclically. They
are deterministic. There is no draw on a quiet page.

## What must persist?

If just one of the vote and the outgoing plug changes, the next reader
receives a different word. A new objection appears there or an old one
disappears. If both change, or neither does, the objection just settled
has no successor. Thus the number of objections can stay put or fall by
one or two. It can never increase during ordinary play.

While at least two objections remain, each H strictly increases the index of
the first one or leaves fewer than two. A run of six H's suffices for both
our sizes of ring. The strip supplies such runs repeatedly. **A history
with neither first nor last hearing has exactly one objection at every
instant** under this caller. Look back to a run of H's. Look forward to
exclude zero.

Consequently the two plugs must turn together or stay put together at
every hearing in that history. The incoming plug turns precisely when the
vote stays put. This gives table 9. With a single objection we visit every
seat in order. After a lap the old vote is given by the letter one lap
back. The strip contains all four pairs at distance three and at distance
six. So all four entries really do come up. For a fixed common table a
single bad entry eventually ends play. The little machine doesn't learn
table 9. The demand for another hearing selects it from a specified family.

The same proof gives a warning about testing. At tape index 56,819 on a
three-seat ring, tables 9 and 13 give identical receipts for 8,269 hearings.
On the next, table 13 leaves nobody to object. I found the appointment by
looking through the whole strip. The two programs were different all along.

## A wedding

The parity of the objections is the parity of the crossed leads. In counting
disagreements around the ring each posted vote enters twice. Table 9
preserves that parity. With odd parity some objection must survive every
turn, under any choice of speaker. With even parity the ordinary caller
eventually brings the number below two and play ends.

Cut two separately live rings just before chair zero and connect them
end to beginning. Leave each plug with its recipient. Both rings had odd
parity. The joined ring has even parity. In 64 ordered pairings with one
objection at zero on each side, 32 joins ended immediately. The other 32
lasted 21 hearings. Crossing just one new lead keeps every pair going.
Cross both and we are back in trouble.

The person who can designate *one* lead has supplied an asymmetry. Here is
a different way of paying.

Give each ring its first H and T. On one side deliver the objection on T
one space early. The feedback is now negative. Whichever way that reader
was voting, the decision about the outgoing plug is wrong. That circle
settles its last objection. Splice the pieces at the same cuts as before.
The clerk has the appointment in advance. No one waits for a silence and
decides that it has lasted long enough.

| Before joining | Separate circles still active | Joined pairs continuing indefinitely out of 64 |
|---|---:|---:|
| Ordinary delivery | 2 | 0 |
| One early pulse on one side | 1 | 64 |
| One early pulse on each side | 0 | 0 |
| Leave the one reader permanently early | 1 | 0 |
| One early pulse, mechanically couple both plugs at every chair | 2 | 0 |

Normal timing resumes at the splice except in the permanent arm, where
every pair stopped after six or nine further hearings. The last arm
allows the outgoing plug to follow the actual incoming one after the
receipt. It removes the need to predict the other plug. Both circles can
now survive the early pulse separately. Together they last two or three
hearings. The very correction that preserves each circle spoils the join.

## Who has the seventh?

The alternative caller begins at chair zero, looks backwards for the
first objection and moves the starting chair one place backwards per
hearing. The tape still supplies every word. For two copies of the
mid-motion position, both callers hear chairs 0, 3, 4, 1, 2, 5. After
six hearings every lead is straight. Three people say no and three say
yes. The two objections are at 0 and 3.

The ordinary caller gives the seventh to 3. The rotating caller gives it
to 0 and the six-chair order repeats forever. Both are fair in the sense
that everyone gets a hearing in those first six turns. On the continuing
orbit everybody speaks once per six turns. No one's exclusion is needed.

Try `silence` too. Two rings, both finished. The two public histories and
every receipt agree. Only chair 2 and its two connections distinguish
them. It never spoke during the run. Connect them under their existing
rotating caller and they go on forever. Join either one to itself and
nobody speaks.

I checked exact returns of complete states, including tape phase, after
196,608 hearings from the sixth hearing in the continuing examples. This
establishes cycles on the finite strip, without any assumption about an
infinite extension of TABANRNG.

We have found a duty that the two ends of a reader owe one another. We
have also found where I put it in the world. The rule that one hearing
must settle one objection came from me. The power to bring two objections
together belonged to the caller. Take the latter away and even the
number of mistakes that eternity requires changes.
