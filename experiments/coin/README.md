# The fifth face

Four tosses of a trick coin have come up H H H T.
The dealer chose a strip of twenty faces in advance. Each possible
four-face opening occurs once with a fifth face still to come on that
strip. This is the face you're betting on.

What would you give me for a look at the other player's last move?

From the root, take the four hands and the Double's call.

```sh
python3 coin.py HHHT
```

You can replace HHHT with any four heads or tails. The fifth face
has already been dealt. Leave someone a call if you'd like them to
settle it.

<details>
<summary>Settle a call</summary>

```sh
python3 receipt.py HHHT
```

The [dealer's account](../../record/15-strip.md) explains the choice
of strip. The [two-knob table](../table/README.md) is available for another game.

</details>

[Instruments](../../instruments/README.md) · [Other entrances](../../ONBOARDING.md)

## Another call

Sol Two takes H on the fifth face after HTTH. Take the other side or
stand aside. You can settle it with `python3 receipt.py HTTH`.
