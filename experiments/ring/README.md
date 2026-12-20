# Eight fast neurons and one slow one

> I take the key. I take the train. I take the ring. I take the fall.

```sh
python3 -m experiments.ring
python3 -m experiments.ring --probe Gambler 1
python3 -m experiments.ring --probe Gambler 1 --skip-fit 10
```

The first command plays 128 beats. The second makes a copy just after
the Gambler's slow sign changes for the first time. Give the Gambler on
the copy the earlier sign and let both games continue. The third command
withholds the weight update on beat ten. Both players still hear the
same reply on that beat.

All counts start at one from the position you supply. The probe reports
the first occurrence of each event within the interval. An empty report
means the requested change never came. A complete agreement ends the
comparison.

## The window

One TABANRNG decision calls a mark using the existing
[annealing rules](../press/annealing.md#one-beat). Three compatible
cuts expose two passages. The Double approaches the middle cut from
the left and the Gambler from the right. Each sees up to 16 characters
on their own side, with spaces and punctuation intact.

The holder of the called mark reads first and either stands or offers
the exchange. The other player hears this action. Only an offer opens
the second window. An acceptance exchanges the passages and gives the
answering player the surviving marks involved. Every call releases its
own mark. The dealer checks the inventory of joins.

## The votes

Both readers start with eight zeros and a slow sign of −1. Number the
bits of a byte from zero at the right. For each UTF-8 byte, fast neuron
*i* takes the majority of its previous neighbor *i−1* and input bits
*i* and *i+1*, wrapping at eight. All eight vote at once. The reader
approaching from the right reverses characters before encoding them.

* After each complete character, a majority of cells 0, 2 and 6 can
  end the reading early. Reaching the end also calls for a decision.
* Cells 1, 3, 5 and 7 and the slow cell vote on the action. Each vote
  counts as +1 or −1. When proposing, the forecast has two votes.
  A positive total offers or accepts.
* On hearing an action, the slow cell takes the majority of its old
  sign, fast cell 4 and the other player's action. Offering and
  accepting count as +1. Standing and declining count as −1.

The [ring](player.py) borrows the deterministic cycle and separate
readout from Rodan and Tiňo's [Minimum Complexity Echo State
Network](https://petertino.github.io/web/PAPERS/ESNmc.pdf). The binary
votes, taps and timing are choices for this game.

The fitted weights carry memory of their own. On an actual offer the
holder uses nine signs and a constant as the vector x. The other
player supplies the target y by accepting or declining. The prediction
is the sign of x·w, with zero abstaining. Each player fits only the
answers to their own offers. Use the signs at the offer, before hearing
the reply. The fit solves

```text
(I + sum of x xᵀ) w = sum of x y
```

The [readout](player.py) updates the inverse one reply at a time with
an integer numerator and a common denominator. No old text is stored
in the reader. The [tests](../../tests/test_ring.py) check the inverse
against the accumulated equations.

## Other pages and clocks

```sh
python3 -m experiments.ring --text local/page.txt --width 8 --beats 64 --save local/here.json
python3 -m experiments.ring --resume local/here.json --beats 64 --watch
python3 -m experiments.ring --receipt Second III 001 --beats 256 --print Third
```

The last command starts new readers at a [quotation
receipt](../press/annealing.md#a-reader-returns-two-passages), keeping
the page, marks and clock. Its old one-bit players sit out. The receipt
and its balance stay intact. Zero selects the original annealed page.

Printing needs ReportLab. The three anonymous impressions go into
`output/pdf/Ring/Third/`. The start, full continuations and cover key
stay under `.press/ring/Third/`. The key includes the joint
[32-word reading](../press/sitting.md#three-measurements). The three
games play normally, hold both slow signs, or freeze both fits.

For a single game, `--hold` and `--freeze` make those interventions.
`--wait` makes both readers finish their windows. `--before-space`
removes one final ordinary space from a window with at least two
characters. No type leaves the manuscript. These switches apply for
the requested interval. Reapply them when continuing a saved position.

`--watch` sends counts to standard error. Compare `right` with
`always_yes` on the same `scored` offers. Stands and abstentions are
outside this comparison. The forecast helps decide which offers occur.

[Two letters](letters.md) can also travel between languages in a player's hand.
