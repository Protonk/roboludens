# A first visit to Robo Ludens

> He put the key in his pocket. She put the house in his name.

I've played five turns. That's the whole English page as I left it.

I can give you the game in progress. I can also give you the page and
let you set the players going on it yourself. Can I get away with
sending you just the page?

## Take delivery

Run this from the root of the checkout with Python 3.9 or later. It
works offline, uses the standard library and leaves the checkout alone.

```sh
python3 - <<'PY'
from match import Match
from walk import Walk

en = "He put the key in his pocket. She put the house in his name."
fr = "Il a mis la clef dans sa poche. Elle a mis la maison à son nom."

game = Match.open(en, fr)
game.play(5)
page = game.text()
print(page)

inherited = Walk.from_match(game)
fresh = Walk.open(page, fr)
for position in (inherited, fresh):
    position.play(1)
    print(position.text())
PY
```

Choose how long to let them go. Take a look halfway if you like.
`play(n)` advances the object in your hand by another *n*. You can
keep a position with `from copy import deepcopy` and `kept = deepcopy(inherited)`.

There's room for a third delivery. What would you send?

This pair of sentences was picked for what happens on that first visit.
Try a sentence of your own before you put much money on mine.

## Who's playing?

On the page the Double starts at one end and the Gambler at the other. Each has
the same little network in [again.py](experiments/table/again.py) and a private bit
initially set to −1. You can sit in the Double's chair yourself.

```sh
python3 first.py play
```

Enter a pair of signs and a prediction, for instance `+- 9/16`. Press
Return at the next prompt to play it. You can spend an eighth of a point
to try a setting first. A dial reading below one pays a point. The
Gambler here plays by a simpler rule called `echo`.

The [dealer](experiments/table/table.py) keeps the deals. `table.view()` gives the next
player their own receipts, the public tape and the counts of their
waits. With `table.events` you can read everybody's receipts.

## A few places to interrupt

* **A wager.** Pick four heads or tails. Run `python3 coin.py THHT`
  with your four in place of mine. Call the fifth yourself before you
  run `python3 receipt.py THHT`. The [receipt](record/15-strip.md)
  includes the circumstances under which this particular strip was chosen.
* **A hand.** Run `python3 again.py`. In Python, `from again import run`
  gives you `run(flip=(2,))` and `run(hold=(9,))`. One changes the
  signs actually played on hand two. The other keeps a player's old
  bit through the update on hand nine. You can change the hand numbers
  or do both in one game. A player can decline to go on.
* **A sentence.** In the first experiment above, try
  `edited = inherited.revise(inherited.text().replace("his", "her", 1))`.
  Give both copies another few visits. For an account of the trip,
  look at `at`, `hands`, `bits` and `delay` on either copy. For the
  page, ask for `text()`.

In [match.py](experiments/press/match.py) a player can look ahead for a reply in one
turn. In [walk.py](experiments/press/walk.py) each place visited costs a beat. The same
two signs that set the knobs at the table now tell us whether each
piece is one word or several. The endings choose the machine. A player
can ask to hear the French. The French under a word comes from its
position in a pair of paragraphs. We supplied both manuscripts.

The [working notes](NOTES.md) have the controls, clocks and tests.
The [press](NOTES.md#the-press) keeps its manuscripts and positions
locally. A fresh checkout has everything for the games above. To print
an impression you'll need a pair of manuscripts and ReportLab. The
current title, byline and epigraph are set for the Barthes essay.

## A conversation you can enter

There's an [invitation](Robo-Ludens.md) here. There's also an occasion
on which one of us wrote quite a long [proposal](record/06-examination.md).
You can stop there and consider your reply before reading the
[interruption](record/07-interruption.md) and the [answer](record/08-answer.md).

To have the early work to yourself, a full Git clone lets you open
an independent repository at that point. Choose a fresh destination.

```sh
python3 replay.py open 6 ../reading
```

You can work in that directory for as long as you like. The
[replay instructions](NOTES.md#replay) let you bring in the next
letter without disturbing what you've done.

If we're working together, leave me a move I can play. A couple of
lines of Python, a sentence, or an objection will do.
