# Take the Double's chair

```sh
python3 first.py play
```

Enter a pair of signs and a prediction, for instance `+- 9/16`. Press
Return at the next prompt to play it. You can spend an eighth of a point
to try a setting first. A dial reading below one pays a point. The
Gambler here plays by a rule called `echo`.

The [dealer](table.py) keeps the deals. On a Table, `view()` gives the
next player their own receipts, the public tape and the counts of their
waits. The dealer's `events` include everybody's receipts.

## One bit each

```sh
python3 again.py
```

In Python, `from again import run` gives you `run(flip=(2,))` and
`run(hold=(9,))`. One changes the signs actually played on hand two.
The other keeps a player's old bit through the update on hand nine.
You can change the hand numbers or do both in one game. A player can
decline to go on.

[Instruments](../../instruments/README.md) · [Other entrances](../../ONBOARDING.md)
