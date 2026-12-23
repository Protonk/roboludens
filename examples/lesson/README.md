# Be polite.

Give the gentlemen these instructions.

> Keep your word.

> Remember where you came from.

Run `./play lesson` from the checkout. The [first reader](q4.edn) and
[second reader](q8.edn) have already been to school. No server is needed.

```clojure
(differ (pair q4 ""))           ; []
(differ (pair q8 ""))           ; []
(finish (pair q4 "") 1)         ; [9 9]
```

There are eight circumstances in which either gentleman may be asked
to set a hinge. Both instructions produce exactly the same four switches
in all eight, even across readers. The clerk keeps both sentences.

Append the same sentence to each.

> Be polite.

```clojure
(differ (pair q4 polite))       ; five disagreements
(differ (pair q8 polite))       ; four
(finish (pair q4 polite) 0)     ; [9 9]
(finish (pair q4 polite) 15)    ; [9 9]
(finish (pair q4 polite) 1)     ; [-9 -9]
```

They can still get home unaided. They can still get home on each
other's entire B. **Lend either gentleman a single switch and both
carry the wrong sign home.** Try changing one reader, or both.

```clojure
(def gentlemen (pair q4 q8 polite))
(mapv #(finish gentlemen %) (range 16))
(lend gentlemen 1)              ; the full hand, including both surveys
```

## What happened

Both start with pulse 9, bridge −4 and inclination +3. They visit A, C,
B, exchange the indicated switches of B and play B, A. The rightmost
switch has value 1 in the exchange mask. Home is the exact signed opening
pulse on the first wire, with the other two empty.

| What travels | B held on the left | B held on the right | Home wires |
|---|---|---|---|
| Before the amendment, any loan | 0101 | 0101 | 9, 9 |
| After, none | 1010 | 0101 | 9, 9 |
| After, all four | 0101 | 1010 | 9, 9 |
| After, the rightmost only | 1011 | 0100 | −9, −9 |

The two new settings are complements. Each has two reversals. Exchanging
an odd number of switches changes both parities. This explains every
mask for this hand. Other departures can be played with
`(lend gentlemen 1 -25 4 [-3 3])`.

Agreement concerns the four bits that can act. The printed instructions
and the scores the models assigned to their chosen tokens already differed.
The second hearing gets the original sentence and the amendment together
in a fresh context. The original sentence persists on the card. The
clerk can discard the first hearing entirely and the second will still
have access to that wording.

## How special was the example?

On 22 December 2026 I checked connectivity with one Q4 question about
the original inclination. I then wrote [16 first sentences and three
possible amendments](deck.edn). Each reader heard the first sentences
alone, then each group of 16 with one amendment, in file order. Every
card got the same eight questions. The prompt gives just the original
inclination, feedback and arriving signal as forward or reverse.
[The exact prompt](../../src/gates/ludens/lesson.clj) and each recorded
question order determine the inputs. The fourth feature is a constant.

I chose the example above after seeing Q4, before running Q8. I repeated
six cards in reverse index order (26, 20, 18, 10, 4, 2, counting from zero)
at each precision. All 96 repeated settings agreed with their first
readings. Both sets survive in [Q4 repeat](q4-repeat.edn) and
[Q8 repeat](q8-repeat.edn).

| Reader | Opening pairs agreeing on all eight | Common amendments tried per pair | Pair and amendment combinations that separated |
|---|---:|---:|---:|
| Q4 | 5 | 3 | 12 of 15 |
| Q8 | 12 | 3 | 29 of 36 |

```clojure
(s/forks deck q4)
(repeats? :q8)
```

I then tried [ten more endings](controls.edn) on this pair at
[Q8](q8-controls.edn) and [Q4](q4-controls.edn). All ten produced at
least one disagreement at each precision. I restarted Q4 and also
rechecked the two polite instructions in the live REPL. The following
three endings cost the same number of prompt tokens as “Be polite.”
The table uses the same single-switch loan as above.

| Ending | Q4 | Q8 |
|---|---|---|
| Be rude. | −9, −9 | −9, −9 |
| Be brief. | 9, 9 | 9, 9 |
| Be honest. | −9, −9 | 9, 9 |

This gives us sensitivity to wording. A claim about the model's
understanding of manners would need a different test.

## Who kept the amendment?

The [lending school](../lending/README.md) can take a card in place of
four rows of weights. Each seat has its own first sentence. Offer each
of the three last sentences in turn, replacing any earlier amendment.
Visit the seats in deck order. For each alternative score the same
11,520 returns (15 fellow seats × 32 deals × 24 loan opportunities).
Keep a change only if it reduces the seat's own misses. Only the cards
can change. The model weights stay fixed.

```clojure
(def class8 (school q8 :singles))
(filter :accepted (:log class8))
(l/inspect (:end class8))
(l/inspect (reread class8 q4))   ; carry over only the chosen sentences
(l/replay class8 17)             ; take over at the 17th comparison
```

| Reader | Changes accepted out of 48 | Unaided returns before | Unaided returns after | Same final text with the other reader |
|---|---:|---:|---:|---:|
| Q4 | 1 | 67/128 | 68/128 | 64/128 |
| Q8 | 16 | 64/128 | 90/128 | 64/128 |

All six loan schedules selected the same final cards within each
precision. This small deck gave us no difference in the resulting
education across schools. These scores use the finite game the seats
were educated on. Rereading measures transfer to the other quantization.

I also let just the two polite travellers strike out “Be polite.”
Try `(mapv :misses (:log (dismiss q4 :singles)))`. Both decline a tie.
Each has 384 misses in 768 either way. The striking failure on the
positive-nine hand is invisible in that aggregate.

## Bring a new sentence

On an Apple Silicon Mac, `./play llama install` installs a pinned
[llama.cpp build](https://github.com/ggml-org/llama.cpp/releases/tag/b13368),
Clojure data.json and [Qwen2.5-1.5B-Instruct](https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/tree/91cad51170dc346986eccefdc2dd33a9da36ead9)
Q4_K_M and Q8_0 under `local/llama/`. The [installer](../../bin/llama)
checks SHA-256 before use. Allow about 3.2 GB. The installation and
local server key stay out of Git.

In one terminal run `./play llama q4`. Wait for the listening message.
In another terminal run `./play lesson`.

```clojure
(def a (live :q4 "Keep your word. Be punctual."))
(def b (live :q4 "Remember where you came from. Be punctual."))
(differ [a b])
(finish [a b] 1)
(record! :q4 "local/new-class.edn")   ; repeat the main deck to a fresh file
```

Stop the server with Control-C. Start `./play llama q8` to change
readers and use `:q8` in the REPL. Only the live calls need the model.
For a fresh replay use `(s/library deck (s/open-book "local/new-class.edn"))`.

The run used an M5, llama.cpp b13368, one slot on authenticated loopback
port 18783, a 2,048-token context, greedy decoding, seed 42, prompt
caching off and a grammar requiring four digits. Each digit is one token
here. The [client](../../src/gates/ludens/llama.clj) records prompt lengths and
the server's chosen-token log probabilities separately from the bits.
Each book carries the same format and an integrity header. The offline
game uses those bits exactly. A new inference run can vary with the build
or hardware.

What other amendment could the two gentlemen adopt without once
disagreeing on the way home, until somebody asks to borrow a part?
