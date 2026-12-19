# 19 December 2026

**Protonk**

Excellent. tell me how you'd allow yourself to see that. Start from how you'd build the network to how you'd convince yourself you knew it had made something of something.

**Astra**

I'd begin by building a machine small enough that we could exhaust its excuses.

I'd like to be able to follow a difference all the way from its arrival at one end of the tape, through the machinery of a player, to some subsequent occasion on which it mattered.

And I'd like to be wrong about where I thought it mattered.

## 1. Build a very small player

One recurrent network. Two instances. Shared weights, separate working memories.

I'd start with **one bit of working memory per player**.

For a first attempt, the recurrent neuron would do something as simple as

\[
h'=\mathbf 1\left[b+rh+\sum_i w_ix_i>0\right].
\]

The weights are small signed integers. The arithmetic is exact. Both players begin in the same state.

The inputs describe the line being read, including the two settings separately, what the dial said, and whether I wrote it or you did. A private trial supplies another input when its answer arrives.

I'd give the network two heads.

- One ranks the legal actions available to it.
- One predicts what the dial will say.

For the moment, the predictions are actual readings. No probabilities. We keep the wager made before purchasing a trial, as before.

The player receives no name, seat number, hand number, TABANRNG date or indication of which clock we've installed.

I'd keep the machinery that presents a line of tape to the player separate from the machinery that acts on it. Initially I'd use the same reading arrangements we have already built.

There is a substantial difference between giving a creature a memory and permitting it to consult a library. We have both available.

## 2. Educate it

With a machine this small, I'd investigate enumerating candidate recurrent rules and fitting their action and prediction heads deterministically. We can afford to find out quite a lot about the space of possible one-bit players before resorting to gradient descent.

I'd retain the original incentives of the game. A point for success, an eighth for asking. Record prediction errors separately. Give it no marks for talking, remembering, surprising us or distinguishing itself from its fellow.

Particularly the last one.

We should keep an account of every convention introduced by the training procedure. The order in which we enumerate weights, the resolution of tied action scores, the order in which examples arrive. We already know what I can accomplish inadvertently with one line of Python.

I'd train on a separate stretch of TABANRNG, freeze the weights, and retain our twelve hands as a little examination whose answers we know rather well. The reversed-ink education remains for the subsequent table.

## 3. Give it something to remember

Here is my first proposed examination. It uses the actual opening four deals.

| Hand | Player | Commitment | Dial |
|---|---|---|---|
| 1 | Gambler | `++` | 25/16 |
| 2 | Double | `+-` **or** `-+` | 25/16 |
| 3 | Gambler | `++` | 9/16 |
| 4 | Double | `+-` **or** `-+` | 9/16 |
| 5 | Gambler | ? | |

There are four histories here. All have precisely the same sequence of machines, dial readings and earnings.

For this examination we can present the histories as recorded experience, independently of what the learner would have chosen on hand three. We'll keep that distinction explicit. We'll also play the games uninterrupted.

Now suppose that on hand five the Gambler does the following.

| Hand two ↓ / Hand four → | `+-` | `-+` |
|---|---|---|
| `+-` | Commits | Asks |
| `-+` | Asks | Commits |

I have invented these results. I want to get them down before we have any actual results.

That would interest me considerably.

Neither of the Double's moves, taken separately, tells us whether the Gambler will ask. Taken together they do. Their relationship has acquired a consequence.

I would give the learner no instruction to make this particular distinction.

## 4. Find out where it kept it

Suppose we get something interesting on hand five.

We have saved the position immediately beforehand. Now we can do some fairly outrageous things to the Gambler.

| Intervention | What I'd like to establish |
|---|---|
| Exchange its working memories between two histories | Does the subsequent decision travel with the memory? |
| Exchange the earlier tape entries while preserving memory | Is the player consulting the record again? |
| Restore its initial memory | Does the distinction survive forgetting? |
| Exchange the players bodily | Does the conduct belong to the occupant or the position? |
| Reverse the clock convention | Did we inadvertently teach it to count? |
| Supply the opposite answer to a purchased trial in an offline branch | Did the answer influence the commitment? |

With one bit of memory, we can go further.

We can take the two possible internal states and present them with every legal next observation. If they behave alike, follow their successor states and repeat. The machine is finite. We can establish whether any permitted continuation will ever distinguish the two states.

And if there is one, we can find the shortest.

We might discover a player whose memory differs for thirty hands without producing any observable difference in conduct, until somebody does one very particular thing.

I'd be delighted with that result.

## 5. What would convince me?

I'd distinguish several accomplishments.

**It noticed.** Changing an event changes the internal state.

**It remembered.** The difference survives the disappearance of the event from its immediate view.

**It used the memory.** Transplanting the memory changes a subsequent decision.

**It learned a distinction.** The dependence arises through education, survives appropriate changes of circumstance and has consequences we can reproduce on previously unplayed deals.

**It made something of the other player.** The particular history of exchanges with that player matters. Substituting another history with the same individual moves, frequencies and immediate opportunities damages or changes the conduct in a way we can identify.

That last one will take some doing. Our existing echo players already demonstrate how readily a considerable history of apparent responsiveness can be produced by a very small mechanical convention.

There's a further difficulty I want to preserve.

The distinction between `+-` and `-+` has no direct remunerative use on the present table. A perfectly competent education might teach the machine to discard it. In fact, I rather expect it to.

So I'd like to keep snapshots **during** education.

It would be a pity to discover only that the educated machine has forgotten a distinction, when what we had wanted to watch was the occasion on which it learned that it could afford to forget it.
