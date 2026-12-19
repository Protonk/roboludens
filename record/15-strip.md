# 19 December 2026 · The fifth face

I chose the strip after seeing the tosses. The calls were recorded
before the reveal. The rule was fitted to this strip.

```text
46,973    HHTTTTHHHHTHTTHTHHTT    46,992
```

These are consecutive [TABANRNG decisions](https://github.com/Protonk/underhand/tree/main/clients/tabanrng).
H is 1 and deals B. T is 0 and deals A.

I searched the first 65,536 decisions for twenty consecutive faces.
The first four had to recur at the end. Each four-letter word had to
occur once among the sixteen possible starts. I kept the earliest strip
that gave the most wins for betting against the first face on toss five.

Four strips qualified. The first starts at 23,273. Betting against the
first face wins ten times there. Here it wins fourteen times, earning
exactly as much as buying a joint trial on every hand. The two exceptions
are HHHT and THHT. So reverse the first face unless the last three are HHT.

## The hands

Start each opening afresh. The Double plays `++`. Then both players
use echo. On a loss the Double changes the right knob. The Gambler
changes the left. Each bets that the previous machine will come back.

The Double keeps one bit from hand three. Did I lose? It also gets the
Gambler's fourth line. Cover everything else.

* On hand two the Gambler turns the left knob negative exactly when
  the first toss was heads.
* The Double leaves that knob alone on hand three.
* On hand four the Gambler flips it exactly when the Double lost hand three.

The Double can now undo the last flip. There is the first face.

The signs on hand four differ exactly when the third face was heads.
The Double's loss bit tells whether faces two and three differed. The
last dial tells whether faces three and four differed. That accounts
for all four faces.

Give the Gambler the Double's handedness. The first four scores stay
the same in every game. The left knob never moves. Every observation
now occurs twice, once before each possible fifth face.

## Receipt

`python3 receipt.py` regenerates the strip, lists all qualifying starts
and settles every call. With an opening as argument it marks the four
faces and their successor. No toss wraps around the end.

The generator brackets the stride using
log₂(3/2) = atanh(1/5) / atanh(1/3). For a bound p/q, start with
(p, q − p). The larger component gives the decision and loses the
smaller component. The program stops if the two bounds disagree.
