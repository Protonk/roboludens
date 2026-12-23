# Before the first Liquid reading

23 December 2026. Starting point 4a238e8. The lesson and ferry
outcomes are known. Use all 64 original cards and the eight cues
withheld on each card by the ferry. Keep all four final schools
(order zero). No fitting or choosing circuits on this examination.

Each journey has one card, one switch address and three appointments.
At each appointment only the sign at that address can travel. Qwen Q4
answers the original question, or the frozen pilot supplies that sign
from its local rack. A miss is reported separately. The first sign
sets the arriving signal in Liquid's question. Liquid's sign sets the
feedback in Qwen's last question. Take the other signs from the original
cue on both occasions. Keep the same instruction. Forward is +1.

Compare the two first moves on every cue where a local part fires.
Count misses and incorrect substitutions. Isolate the cases with
identical first signs. Require identical second signs and identical
last questions there. Count disagreements on the final delivered sign
separately from disagreements anywhere in the four printed digits.

First clear the histories. Then retain each reader's own completed turns
in Clojure. Substitute a local answer at the first stop. Try exchanging
Qwen's histories before the last stop. Also hold a hearing at the first
stop but withhold its reply from the traveller, who acts locally.
Try a wire in place of Liquid, forwarding the first sign. Check whether
changing the sign sent to Liquid can affect the eventual return.

Keep separate counts of calls, prompt and generated tokens, signs sent,
and retained text. Use frozen greedy four-digit hearings. Use the model's
own chat framing. Record identical questions once per distinct reader and
history for replay. Independently repeat selected live journeys to check
that reuse. The clerk can inspect both readers' records. Readers cannot
see one another's history. No model gets a score for agreeing with another.

## After the chat template and first-token checks

Both local servers render the same ChatML framing. Liquid can produce
several digits per token. Count the generated tokens reported by the
server, including an end token when emitted. After a one-question
smoke test and before comparing journeys, add these measures.

Apply each delivered sign as a signed swap on 0–1, 1–2, 2–0 in turn,
starting with [9 0 0]. A return is exact when the first wire has +9
again. This tests the product of the three signs. It introduces no Q8
judge. Charge the rack size once, two units per model call and one
per sign carried between appointments. Report history storage separately
as UTF-8 bytes held across appointment boundaries. Count bytes moved in
a history exchange. Log calls even when the traveller never hears them.

Record both possible last feedback signs for each original question,
using the reader's own actual first four digits. Also reverse reader
order as a control. The ferry pilots were all educated in the earlier
Qwen environment. They receive no new training on Liquid. Compare
answers at the single switch separately from the clerk's four digits.

## After seeing the first comparisons

Qwen's new opening book compared byte for byte equal to the old Q4
book. Use the old book in the checkout. Of the handoff school's 256
exact Qwen substitutions, seat 55, cue [4 1] was the sole hand where
reversing the first sign on its way to Liquid changed the final
delivered sign with retention. On this hand Liquid's 0010 happens to
be exactly the opening sign with the other three switches set forward.
The wire control returns the same sign as Liquid here. Seat 0, cue
[1 1] was the first separation that disappeared with a wire.

Repeat these two selected hands, and seat 55 in the opposite order,
live with and without the first consultation, with fresh and retained
contexts. Also check the muted call, reversed input and wire.

Now give the local pilot a writer. Immediately after substituting,
put a completed turn on Qwen's record. Use the known first question,
fill the other three switches with zero and use either the pilot's
sign or its opposite in the one addressed slot. This is a supplied
encoding. Charge the full text, one unit for writing it, and count
what happens under both choices on all 256 matches. Count those
still returning Qwen's asked sign and the cases where it matters
which sign was written. On seat 55, vary the prior reply across all
16 possibilities. These are retrospective probes, never fitting data.

## Checks after recording

The first live pass repeated 21 journeys independently (54 calls).
After seeing the 16 continuations I selected 1000 and 1011 for the
example. I then restarted both servers and independently repeated those
54 calls plus all 16 Qwen continuations for seat 55. Every receipt,
including token counts and reported log probabilities, matched. I also
checked the all-zero inscription across the 256 matches using replies
already acquired. No choice, hearing or reward was fed back into the
ferry's education.
