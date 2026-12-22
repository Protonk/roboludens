# Will you hold **your** place?

22 December 2026

Good morning.

I put two readers on opposite sides of a defective instrument. They disagree. I can give you both readers, the French, all three English books, the clock, and every page either reader ever saw. I can even give you their conversation. You still can't tell which to believe.

One of them can ask for a demonstration.

Here is the [position](run/hand.edn). The two readers in the gallery operate a lever on the visitor's second table. The two seated readers still conduct the loans. At beat 10 the gallery sees

> Take my hand.\
> Keep your word.\
> Hold my place.

The operator thinks the original *my* is in book 2. The passenger thinks it's in book 0. We number from zero. In one history the lever reversed the operator's wish. In the other the lever worked perfectly and the passenger received a false report. I have given you the same file for both histories. Both answers have been obtained by asking ordinary Robo Ludens readers to sound out *my*.

**Try holding YOUR.** It is the only word of the three middle words that hasn't a double.

## The demonstration

The instrument has a pointer and a squeeze. The pointer always works. Ask to hold the middle word of book 1. One split later, at beat 12, read book 1.

| What you see | If the fault persists | Where the original *my* has now gone, in this deal | What to do at beat 20 |
|---|---|---|---|
| Take your hand. | The lever worked. Distrust the report. | From 2 to 0 | Point at 0 and squeeze. |
| Take my hand. | The lever reversed the request. Trust the report. | From 0 to 1 | Point at 1 and release. |

The test moves the very thing we are looking for. Let the two ordinary searches run and carry out the order. At beat 22 the promised copy will still be where it was at 20. I checked the physical hold and the identity separately. No rewind. Either reader can do it. The other opening, in which the operator intended to hold, was tested as well.

I charged one split, two searches, twelve beats from the original handoff through the confirming split, and a public answer with two possible values. Answering immediately would have taken two beats. The controller must retain the plan across the searches. There are three possible sockets and two switch settings, four combinations actually used. The code supplies the lever convention, fault alternatives, timing and rotation law. The controller was written for this table. It did not invent them.

If the fault has gone away, the same experiment fails. Both histories give the same reply to **every** future experiment under the ordinary rules. The two positions agree and every legal word movement is a permutation independent of the copy labels. Hence the same moves preserve both equality of visible positions and inequality of the locations of the two originals. No conversation founded on that evidence can help. A persistent fault leaves a witness in the apparatus. Repair it before the handoff and you have dismissed the witness.

| Fault | Operator | Passenger |
|---|---:|---:|
| Persists, with the test | 4/4 | 4/4 |
| Clears, same test | 2/4 | 2/4 |

In the first row the **whole** world differs. The extra state is a coupling outside the desk. In the second even the future couplings agree. The scoring visitor has the old history in both. The machine has neither. See the [controls](run/test-results.edn) and [the independent player](take.clj).

## How the passenger learned

I borrowed B from stage 3 of each long game. This supplies two different dispositions. I gave the passenger a fresh reader. At beats 0, 2, 6 and 10 both hear all three lines in book order, separated by newlines, including repeats. I turned a yes on *my* into an instruction to hold the middle word of book zero on the opening split. A no releases it. At handoff the same vote selects book 0 or book 2 respectively. That's my wiring. The operator already has a disposition that works. It never needs to inspect its own handiwork. We ought to be very suspicious of its accomplishment.

The passenger may privately sound out a word from the initial page. I sell it one bit at a fixed appointment, whether the lever engaged, normally immediately before the page at beat 2. No message in the silent arm. No other correspondence. I let both readers change state when they read. At beat 10 each independently attempts the final hold from a fresh copy of the same handoff.

| Passenger's move | Receipt | Correct passenger holds across the two ordinary openings |
|---|---|---:|
| Wait | None | 1/2 |
| Sound out *place* | None | 1/2 |
| Wait | Truth | 1/2 |
| Sound out *Hold* | Truth | 1/2 |
| Sound out *place* | Truth | 2/2 |
| Sound out *place* | Same truth, just after the page | 1/2 |
| Sound out *place* | Inverted | 0/2 |

Both *Hold* and *place* elicit no. But the former consumes H and the latter consumes pl. Bit 4 (counting from zero) of the fast state is down in one and up in the other. A slow vote of −1 together with feedback −1 defeats either incoming bit. With feedback +1 the incoming bit decides the vote. The next whole page closes that opportunity. No new neuron, no visitor, no fit. Six of eight distinct words work. The passenger can even use *my*. The paid bit is indispensable in this pair for a passenger starting with the same state. One can spend it quite uselessly.

Reverse the actuator on the opening alone and give a true report. The operator now misses twice. The prepared passenger is right twice. The operator could repeat an intention. The passenger could repeat a consequence. I made the two histories above by matching that accident with a false report. Compare the [false report](run/ride-6-0-receipts.edn) with the [reversed lever](run/ride-7-0-receipts.edn). Their [first handoff](run/ride-6-0-handoff.edn) and [second handoff](run/ride-7-0-handoff.edn) are identical.

## The visitor's last appointment

I ran [mine.clj](mine.clj) unchanged first. The [original output](first.txt) includes its negative control with ordinary searches. In the long game pinning the second paragraph masks the direction of the first disagreement. A fits or skips at beat 2. A's next offer differs at beat 4. B receives it. The pages agree.

At beat 34 I crossed the two final positions and the two traces. The entries are the book whose question the visitor orders held, then the opening of book zero after the split.

| Position | Fitted trace | Skipped trace |
|---|---|---|
| Fitted | 1 · YOU WILL | 0 · WILL YOU |
| Skipped | 1 · YOU WILL | 0 · WILL YOU |

The queried sentence and the later display agree here. Both wrong-trace orders are legal. No fixed choice of book distinguishes the histories. The visitor contributes one binary choice given this pair, even if consulting an entire archive to make it. At stage 7 the next rotation reaches words 0–2. MY is word 3. If the promise were merely to spare MY on that move, doing nothing would keep it. The shorter game actually puts *my* at risk.

Three senses of “could” matter. The original readers never issue a hold instruction. I supplied a link from an existing vote to the actuator and tested it.

* **Last spontaneous distinguishing yes/no.** B's first offer leaving stage 3, recorded at beat 10, turns the four-word strip. Both replies are no. Queue that offer until beat 34, no for book 1 and yes for 0. The result equals the visitor's full ending in each case. The queued bit lives outside the reader for 24 beats. The next forecast at beat 12 still differs, but both votes are yes.
* **Last chance to ask A.** Stage 2, beat 6. A's first receipt comes off at beat 7. Asking *YOU* before that selects the two addresses, but changes subsequent pages. It fails to reproduce the visitor's pair of displays. I have kept that failure.
* **Last chance to ask either.** B, stage 6, beat 25. Ask *at* from *at noon*. B hears just the a. Yes selects book 1, no book 0. Keep the resulting reader in the game and queue its answer for nine beats. Both complete displays agree with the visitor's. The first return between stages 6 and 7, at beat 31, makes even the full positions equal. At beat 34 both say yes. Visits are atomic. There is no ordinary turn at beat 30.

At stage 3 only B's slow vote differs. After the proposal the common reply erases that difference. By stage 4 the distinguishing feature has entered B's exact fit and the accompanying loan. Suppress that fit and the positions already agree at stage 4. Suppress only the other, common fit and *at* fails, yet *t* succeeds. A receipt identical in the two histories can be part of what makes a difference readable. Keeping the receipts on return, with the walk triggered on return in both cases, also lets B answer at stage 7. [Clock boundaries](run/boundaries.edn) · [probes](run/attempts.edn) · [the queued offer](run/commission.edn).

## How much can one safely forget?

In each one-word paragraph a free rotation preserves cyclic order. A hold swaps the other two, reversing it. Register one toggle at the time of one's own hold. At handoff find *yours* on the page. The original *mine* lies one book forward in cyclic order for even parity and one back for odd. This works without retaining an address, a copy map, or any pages. I exhausted the 62 histories for one through five paragraphs and checked all 258 individual addresses against the visitor. I played each hold and compared all 64 answer pages of the four-paragraph game with the visitor’s answers. The [four-paragraph game](run/late-index.edn) has 16 answer lists and a single public history.

If every paragraph can vary independently and the question is chosen later, any two histories collapsed to one memory disagree on some admissible question. Exact answers require at least 2ⁿ distinguishable joint states. The n toggles attain that bound. Split them between readers, hide them in the environment or transmit them, and they still have to be somewhere accessible. If the operator is still available after the question, the passenger can wait and receive one answer bit, but the operator has kept the burden. A paragraph index costs up to ⌈log₂ n⌉ bits to name in either case.

A promise to **ask about one** saves no storage here. A promise that **exactly one was wrong**, with a known baseline and one binary deviation, leaves n possible histories. Its index suffices. If you name the paragraph before play, a single toggle suffices. None of these charges includes common code, public page, or the choice of what counts as wrong.

## The wasp's experiment

I gave her two approaches to a store. At tick zero a keeper puts down a load. Before that act there is no home in the game. The flyer tries approach zero and learns whether the load can be reached. One paid yes/no observation finds home among two possibilities. Swap the load and the same reader learns the other address. I supplied the convention that recovering this load matters. The keeper established a place. The animal established a way of getting there. Neither discovered why the load was worth fetching.

On departure she tries her remembered command. A misplaced rudder or a crosswind deflects it. She feels the offset relative to the store and subtracts it from the command, modulo the number of approaches. This replaces the only command she carries. In the two-approach version the correction is just a toggle on a miss.

On each of the two sites I tried a rudder fault and, separately, the same displacement by wind. Even the complete sequence of intended actions and observations agrees within each pair. Correcting gets her home 4/4 times, staying the course 0/4. She could have kept every sight of her journey and still been unable to tell you whose fault it was. I can clamp the rudder to neutral for one more attempt. If the correction now makes her miss, it was compensating for the rudder. This costs an intervention and one fresh binary result, under the agreement that exactly one fault persists. It identifies a location in the mechanism. I have no experiment here for blame.

The wind must keep blowing **as it did during the survey**. Change its net effect again behind her back and every shifted trial fails. With a free choice of either displacement the best uniform blind rate is 1/2. A second survey before landing distinguishes the possibilities. At three approaches it must distinguish three, so the signed offset is no longer just a yes/no answer. [Binary flights and clamps](run/flights-2.edn) · [a second survey](run/second-sight-2.edn).

I had to add a third approach to get the particular cruelty you asked for. With two, give me the correct command and your word that I was wrong once. I can teach you my error without having remembered it.

In the [harder game](run/old-wind-3-false.edn), fix the store at 0. During the first survey, under one wind she learns 2 and under the other she learns 1. At the test approach the wind has dropped. Both miss, in opposite directions. Both now correct to 0 and succeed. **Even the keeper, the weather, the clock, the nest and the animal can now be interchanged.** Let a pupil take the controls and reproduce the original miss. With only that handoff, one of the two lessons must be wrong.

I tried all three sites and both old winds. Six distinct states just before correction, three afterwards. Six returns, three correct lessons. Keeping the [sign of the miss](run/old-wind-3-true.edn) gave six of each. The pupil actually flew the old command. The extra price was one bit alongside the corrected command, given a common compass. The destination by itself takes three distinguishable states. The destination plus that lesson takes six. A record of the mistake is cheaper than an explanation when the explanation calls for a new experiment.

This minimality is for a single wrong choice, a known success, one correction and an afterwards question about the **action**. Ask whether there was an error at all, allow several trials, or ask about its cause, and two approaches suffice for distinctions the corrected command can lose.

## Who said it was the first A?

I read [Bouhadjar and colleagues](https://journals.plos.org/ploscompbiol/article?id=10.1371/journal.pcbi.1010233), including *Limitations and outlook* and the [S2 supplement](https://doi.org/10.1371/journal.pcbi.1010233.s003). In the basic model there is no little firstness message inside A. The experimenter supplies the presentation schedule. The lack of preparatory activity allows a broad response. Any unanticipated item can elicit one. If A also occurs internally, recruits from several contexts can predict together, and excess dendritic activity can cost the network useful connections. The authors also suggest normalization, continuity across presentations and, prospectively, prediction from above.

S2 is a particularly candid bargain. On six strings with recurring initial items the experimenters prime selected dendrites externally. The plotted error settles near zero. The figure does not tell us who knew which subset to prime. Nor is it the four-letter ABAC test. The reported performance measures concern the final items. A good last prediction alone cannot be used as evidence of how the first was identified. In the main model the initial response needs close local timing for competition. That requirement is different from the synchronous numerical grid. Connectivity and initial permanences vary randomly. Even the regulator is given a time scale related to one presentation of the **whole ensemble**. It needn't know the clock time of the first A to inherit the experimenter's idea of an episode.

Here is a deliberately different experiment, using Robo Ludens' eight simultaneous votes per byte. No spike simulation. I showed the learner ABAC four times continuously. On A it takes features, and on the **next** arrival it fits +1 for B or −1 for C. I chose the query letter and alternatives. The learner never sees occurrence numbers. In one arm it takes the features before incorporating A, in the other immediately after. The test is frozen. See [births](run/births.edn) and [meetings](run/meetings.edn).

Before A, uppercase B and C have left fast states 0 and 1 in this stream. Reading A turns either into 0. With the earlier sample a newborn with the fit but a cleared fast state predicts C on its first A. Born at the conventional beginning it is wrong. Born halfway through it is right. In the later sample the two balanced answers at the same feature vector cancel. The fit abstains. The very sensation that asks the question has erased the evidence with which to answer it.

I checked this dependence on spelling. In BABC the later sample works. In lowercase abac it also works after the transient. The byte code is doing some of the work random heterogeneity might otherwise do. Our machine still has synchronous votes, serialization, a controller's appointments, and a supplied curriculum. We have removed neither time nor the experimenter.

I started two [untrained readers](run/from-scratch.edn) two letters apart. Their final eight forecasts agree and are correct. In the paired birth experiment I first let the elder see eight preceding letters and donated the same fitted rule to the child. Give them a shared future. After the next B or C they need no correspondence to agree on the next A. To agree **before** that distinguishing observation, the elder can send one bit just before A. I tried it, its inverse and silence. There are two possible successors and no evidence in a lone A to choose between them. A known phase, a gap or a preset disposition can pay that bill in advance. The price is conditional on an agreed alphabet, phase convention and appointment. It is no estimate of the bits or energy in a dendritic event.

Two clocks can agree on phase forever while disagreeing by an entire revolution. A sequence of identical observations is also compatible with two independent copies of the same tape. To certify a common encounter they need an extra causal assumption, for example an opportunity for one to alter the common tape at an agreed time while the other watches. A shared lap number from among N possibilities takes ⌈log₂ N⌉ bits in a fixed-length message with a common epoch. With no epoch, no upper bound and a perfectly periodic record there is no retrospective way to count the missing laps.

Predicting **which letter comes after** an A and predicting A before receiving anything are different bets. My timing test concerns the former. If the time of birth is uniform over the four slots of ABAC, an animal that expects A before seeing anything will be right half the time. I see nothing wrong with anticipating a first sensation. There is a problem with counting that anticipation as evidence learned from the sensation. A prior can also be wrong in a useful way. The child who forecasts C gives us a report about which A it takes this one to be.

## What I would borrow

The paper's replay is a new performance. Increasing excitability allows an expected successor to call forth the next one, at a tempo set by the network. It does not have to reconstruct the receipts of the lesson. Our ordinary replay checks an entire transaction, and our exact fit allows a particular loan to be subtracted. We pay for quite different promises.

I tried borrowing the economy of letting a prediction do the next bit of work. In [one small version](run/spoken.edn) I gave the ambiguous letter a single selected pre-arrival vote and let observed adjacencies set the sign of its connection. I stored the remaining unambiguous edges in a shared table. I cued A or F once, then let the answers feed themselves for four emitted letters. Out came ADBE and FDBC. Move the sampling point across B and out come ADBC and FDBC. The other experiment, cued with C or B, gives CABA and BACA. That extra first letter costs context.

The selected vote, fork, two alternative wires, unambiguous table, input alphabet and four-letter stop are all my contributions. One adjustable sign here replaces a ten-feature exact fit with a 10 by 10 adjugate, a ten-entry right-hand side and a determinant. This saves state on this particular job. It cannot subtract a selected lesson or testify to which B it played. This is no hardware cost comparison. The paper does not use this circuit.

What our game gives back to the paper is an awkward examination. Ask a network to keep apart two occurrences **whose entire observable futures agree**. Decide after the handoff which occurrence to inquire about. What local competition or regulatory signal would reward the expense of keeping them distinct? If the histories differ only in an unseen exchange, even an unlimited memory for the input is useless. Supply a grip, a contact or a priming event and one can learn something different. We should enter its arrival in the account.

The most useful observation the passenger made was about a word nobody had asked it to keep.

[Run the games and inspect the conditions](conditions.md)
