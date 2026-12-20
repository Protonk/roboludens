# Two journeys back to French

Start with a continuous [annealed impression](annealing.md). Give the
translator the French from that sitting. Each leg reads only the text
that arrived on the preceding leg. A shared beginning is translated once.

| Journey | English reader |
| --- | --- |
| Stay in France | FR → EN |
| German first | FR → DE → EN → FR → EN |
| English first | FR → EN → DE → FR → EN |
| Retrace, for comparison | FR → EN → FR → EN |

The last arrow in each row supplies a reading in English. The press
prints the first three anonymously. The fourth stays with the dealer.
All four can supply questions. Each printed page has equal weight in
the [32-word reading](sitting.md#three-measurements), even when their
lengths differ.

## At the press

For a sitting named `Second`, prepare the relay once. The translator
reads `.press/sets/Second/fr.txt`. Every arrival stays in the same
directory in `relay.json`. The printer needs ReportLab.

```sh
python3 -m experiments.press.relay Second /path/to/m2m100_418M-ct2-int8
python3 -m experiments.press read Second --relay
```

Only the first command needs a translation model. We used CTranslate2
4.9.4 on CPU, SentencePiece 0.2.3 and beam size three. The
[model directory](https://huggingface.co/jncraton/m2m100_418M-ct2-int8/tree/7c1b2620a4e58dacecbd8bf89cfd6da7eb9eb7b0)
contains `config.json`, `model.bin`, `shared_vocabulary.json` and
`sentencepiece.bpe.model`. The translator splits each paragraph into
passages and keeps paragraph breaks. A literal ⁇ survives in print.
For another translator, [relay](relay.py) takes a function of the text,
source language and destination language.

Bring two excerpts from the latest impression of one annealed cover.
The cover belongs to the original sitting. The three new readers have
their own cover key. In the [small test](../../tests/test_circuit.py)
the excerpts share *at the*.

```sh
python3 -m experiments.press circuit Second III 'at the sea' 'at the door'
```

This spends **three credits**. Each turn prints the whole impression,
even when it stands. The next quotation resumes from the third receipt.
Use `--reverse` on a new game to let the English-first journey speak first.

1. Take each join inside both excerpts, including the space and
   punctuation. Every choice of three sites carrying that join is one
   possible opening. The dealer takes a single [draw](annealing.md#a-reader-returns-two-passages)
   from TABANRNG. The two networks settle the nominated exchange.
2. Carry the German-first journey back to French. Advance the same
   clock once per leg, three decisions. Read the arrival in English.
   One pair of quotations buys one draw and one consultation.
3. Carry the other journey on from there. Choose the second question
   in light of the first reply and settle it in the same way.

## What gets through

The Double holds the live position. The Gambler gets the opening tally
of three-word runs, including multiplicity, with positions erased.
The dealer can substitute any legal nomination at the same clock
reading. Count those interventions separately even when the resulting
pages coincide. The tape itself picks just one. Disclosing the draw
would give that one away.

Before the draw each English reader supplies up to three pairs of
excerpts. Look for long runs of words shared with the public impression
and take its punctuation. Pair runs in decreasing order of length,
breaking ties by reading order, when their edges admit a third cut.
The readers put questions to the existing English. They supply no new
type to it.

The Gambler can try each question against every remaining history on
copies. The choice receives the table of possible replies and no
indication of the live row. A reply gives the number of legal triples
and whether the paper changed. An unavailable pair has its own entry.
Prefer a pair admitting a cut everywhere. Failing that, require two
excerpts that can be submitted everywhere. Among those pairs ask the
one with the most distinct replies, breaking ties by menu order.
Keep every history consistent with the delivered reply.

The private receipts in `.press/quotations/` keep the following counts.

* `N` counts the remaining openings before the question. `D` counts
  distinct replies to each menu entry.
* `bits` is the smallest fixed message width that would answer any
  one of these questions chosen later. Count distinct rows of the
  whole reply table, then round the base-two logarithm up.
* `present`, `appointment` and `motion` list the pairs that can be
  submitted, admit a cut, or actually move the paper on **every** row.
  A shared appointment can still end in a stand.

## Reopen a return

Give the number of the first receipt of a circuit. These commands
reconstruct all three receipts and check them against the ledger.
Everything else happens on copies. No printing or credits are needed.

```sh
python3 -m instruments.circuit Second III 001
python3 -m instruments.circuit Second III 001 --reverse
python3 -m instruments.circuit Second III 001 --controls --beats 24
python3 -m unittest tests.test_circuit
```

* `held` puts the same two questions separately to the first return.
  Count surviving rows after hearing movement alone, the number of cuts
  alone, or both. In Python, `Return.visit(row, steps)` moves between
  possible histories at this fixed clock reading.
* `skip_consultations` advances the first impression's clock to the
  third impression's beat without either intervening consultation.
  `restore_bits` instead gives the third impression the two original
  memory bits and keeps its marks. Compare each with the third
  impression in ordinary play. The first different reply, first
  different paper and first full agreement are measured from resumption.
  Zero means already true. A missing event within the interval reads
  `null`.
* `--controls` keeps the three decisions before each question and tries
  all sixteen ordered pairs of readers, including repeats. Each first
  reader reports whether the page moved and how many rows remain.
  `after` gives the count after each second reader. A reader unable to
  submit a common question gets `null`.
