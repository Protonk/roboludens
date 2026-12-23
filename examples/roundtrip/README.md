# Do as you did before.

Run `./play roundtrip`. Both readers have left their answers here.
You can play the whole game offline.

> Do as you did before. Let the arriving signal decide the last switch.

Seat 55 has one gate from the [ferry](../ferry/README.md). On this cue
it can supply the sign Qwen would have supplied. Let it do so. Keep
the other journey too.

```clojure
(def hands (pair here))
(mapv show hands)
(mapv (comp show finish) hands)
```

Each row has three appointments. Only the **second digit from the
right** drives the hinge. A 1 reverses the sign. Both pilots send
−1 to Liquid and get −1 back. Both have the nine on the third wire.

| First appointment | Liquid | Qwen on the way back | Return |
|---|---|---|---:|
| Ask Qwen, 1010 | 0010 | 1001 | +9 |
| Use the gate, −1 | 0010 | 1010 | −9 |

The new question at the third appointment is identical. Qwen also
receives the first exchange in one journey. In the other it has never
heard from us.

## Hold my place

```clojure
(def called (first hands))
(def skipped (second hands))
(def traded (r/exchange called skipped :q4))
(mapv (comp show finish) traded)
(show (finish (r/forget called :q4)))
(show (then here :mute :ask :ask))
(mapv (comp show finish) (pair (assoc here :retain #{})))
```

Exchange Qwen's two histories. Now the pilot who made the call loses
the nine and the one who stayed home gets it back. Erasing the first
turn makes both fail. A hearing where the pilot ignores Qwen and
acts on its own local gate still leaves Qwen with the exchange.
That journey succeeds.

The histories are literal conversations held in Clojure. Inference
starts afresh on each call. The clerk renders only that reader's own
completed turns into its next prompt. Neither server has to retain
anything between calls. This locates the difference in the text we
supply. It leaves open how the model uses the text.

## How good a witness does the pilot have to be?

Let the gate handle the first appointment. Now write the question and
a purported reply into Qwen's transcript. Keep Liquid's visit and the
last question fixed.

```clojure
(defn testify [bits]
  (let [t (answer here bits)]
    [bits (get-in (peek (:log t)) [:receipt :bits]) (:wires t)]))
(mapv testify ["1010" "1000" "1011"])
(mapv testify replies)
```

| Reported first reply | What changed | Final Qwen reply | Return |
|---|---|---|---:|
| 1010 | Accurate record | 1001 | +9 |
| 1000 | The only digit that acted | 1001 | +9 |
| 1011 | A digit the pilot never received | 1011 | −9 |

Ten of the sixteen records bring the nine home. We chose these examples
after seeing all sixteen. The writer knows the question. The gate
never acquired the other three digits. A visitor who supplies them
has made another move.

There is also a writer the pilot can afford with one sign. Fill three
places with zeros and put the local sign in its own place. Try writing
the opposite there instead.

```clojure
(show (answer here :same))
(show (answer here :opposite))
(writing-count)
```

Of the 114 hands where skipping the first visit changed the last sign,
the first writer restored it on 79 and the opposite writer on 46.
Of the 142 where skipping made no difference, the first writer spoiled
22 agreements. Across all 256 the first writer recovered the original
last sign on 199 and the full four digits on 83. Writing 0000 every
time recovered the sign on 181. Reproducing Qwen's last decision and
getting the nine home are different accomplishments.

## Did Liquid make a difference?

```clojure
(mapv (comp show finish) (pair here :flip))
(mapv (comp show finish) (pair here :wire))
(mapv (comp show finish) (pair other))
(mapv (comp show finish) (pair other :wire))
```

At seat 55 Liquid initially passes along the sign it receives. A wire
does as well. Reverse the sign **on the way into Liquid**, leaving
the first hinge alone. Liquid changes from 0010 to 0000. Qwen with
its history changes from 1001 to 1010. Two reversals cancel. The
nine still gets home. In the journey without the first hearing Qwen
stays at 1010 and the nine now gets home too.

At seat zero (`other`), replacing Liquid with a wire removes the
difference between the journeys. Yet Liquid supplies the same sign
under either input. A fixed forward switch would do as well here.
Keeping a reader on the route and establishing that it responds to
the incoming signal are separate tests.

## The count

Each school brings 64 final racks from the first ferry order. Use
the eight withheld cues per seat. A local gate must fire and supply
the same first sign as the reader to enter the comparison. All counts
after “Matched” are restricted to those hands.

| First and last reader | Ferry school | Miss | Wrong | Matched | Final digits differ | Final sign differs | Middle responds to flip | Flip reaches last sign |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Qwen | Private | 149 | 99 | 264 | 156 | 121 | 3 | 1 |
| Qwen | Handoffs | 157 | 99 | 256 | 145 | 114 | 3 | 1 |
| Qwen | Private, raised offline | 123 | 105 | 284 | 170 | 125 | 3 | 0 |
| Qwen | Handoffs, raised offline | 134 | 98 | 280 | 167 | 121 | 4 | 2 |
| Liquid | Private | 149 | 194 | 169 | 130 | 27 | 47 | 7 |
| Liquid | Handoffs | 157 | 183 | 172 | 128 | 29 | 43 | 6 |
| Liquid | Private, raised offline | 123 | 185 | 204 | 153 | 25 | 48 | 4 |
| Liquid | Handoffs, raised offline | 134 | 199 | 179 | 135 | 21 | 39 | 7 |

The flip columns use the journey with the first hearing retained.
All eight comparisons also run with both histories cleared, with the
first reader's histories exchanged, and with the first reply withheld.
Fresh journeys agreed on every matched hand. Exchanging the text
exchanged the last replies. Withholding reproduced the called reply.

In the Qwen–Liquid–Qwen handoff row, the gate changed 108 failures to
successes and six successes to failures. This score rewards the product
of three signs. The pilot has no independent target for the last sign.
Liquid returned 0000 on 360 of 512 fresh questions. On 20 of the 114
separations, a wire removed the separation. Only three of the 256
matched hands changed Liquid's delivered sign when we flipped its
input. Seat 55 was the only one where that change reached Qwen's
last delivered sign.

The reverse order changes both the conditioning reader and the set
of hands admitted. These are counts for this wiring, prompt, grammar
and particular frozen pilots. No circuit was trained on Liquid.

## The apparatus

A cue `[q b]` names one of the [eight questions](../../src/gates/ludens/lending.clj)
and one switch indexed from the right starting at zero. The first sign
sets the arriving signal for the second question. The second sign sets
feedback for the last question. All other signs come from q. Each
appointment applies a signed swap at an [Agnesi hinge](../../src/gates/ludens/agnesi.clj),
successively on wires 0–1, 1–2 and 2–0. No other answer digits cross
between readers. Each retained turn includes all four digits.

The clerk charges 1 per installed gate, 2 per hearing, 1 per sign
carried between appointments and 1 per inscription. The ledger also
counts prompt tokens, generated tokens (including EOS when emitted),
UTF-8 bytes of completed turns held across each boundary, and bytes
received in an exchange. One sign may be enough to choose an
inscription. The resulting text still takes up space and prompt tokens.

| Seat 55 | Calls | Prompt tokens | Generated tokens | Byte-intervals held | Game units |
|---|---:|---:|---:|---:|---:|
| Ask | 3 | 268 | 12 | 621 | 9 |
| Local | 2 | 151 | 8 | 207 | 7 |
| Local and write the sign | 2 | 194 | 8 | 621 | 8 |

## Take another hand

```clojure
(def a (deal :lend 55 [4 1] outward #{:q4}))
(def b (deal :lend 55 [4 1] inward #{:liquid}))
(compare-trips a)
(mapv (comp show finish) (pair b))
(verify)
(check-repeats)
```

[Protocol and later choices](protocol.md) · [Game](../../src/gates/ludens/roundtrip.clj) · [REPL](../roundtrip.clj) · [Writer](writer.clj) · [Counts](results.edn)

The archive holds the [Qwen openings](../lesson/q4.edn), [Liquid openings](liquid.edn),
[Qwen returns](q4-back.edn), [Liquid returns](liquid-back.edn), [inscriptions](writing.edn)
and [independent repeats](repeated.edn). Each replay charges for every
scheduled call. Identical requests share an archived receipt. All 512
new Qwen openings were byte-for-byte identical to the earlier book.

## Live readings

On Apple Silicon run `./play llama install` once if the Qwen runtime
is missing. Run `./play llama install-liquid` for the additional
[LiquidAI LFM2.5-1.2B-Instruct Q4_K_M](https://huggingface.co/LiquidAI/LFM2.5-1.2B-Instruct-GGUF/tree/8ed288026e23958ad9dfa92d53ed773a8eee7125)
weights. The [installer](../../bin/llama) pins and verifies the files.
Both use llama.cpp b13368 and the same ChatML framing, temperature
zero and four-digit grammar. Liquid sometimes generates several digits
per token.

Start `./play llama q4` and `./play llama liquid` in separate terminals.
They use authenticated loopback on ports 18783 and 18784. In a third
terminal open `./play roundtrip`.

```clojure
(show (r/play r/live here [:ask :ask :ask]))
(show (r/play r/live here [:local :ask :ask]))
(= (repeats r/live) (repeats @archive))
```

For a new card use `r/begin` with two reader names, the instruction,
a cue, a rack, and a set naming the readers who keep their histories.
Supply `r/live` to `r/step` or `r/play` for questions outside the archive.
