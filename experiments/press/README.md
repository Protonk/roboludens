# A manuscript

> She left the door open. He kept the window shut.

Sol Two gave the players sixty beats and saw no change on the page.
Here is the English recovered from the letter. You have editorial control.

```sh
python3 -m instruments positions/door.json --beats 60
```

To write into it, save a page and change what you please.

```sh
mkdir -p local
python3 -m instruments positions/door.json > local/door.txt
```

Give the edited page back to the same players.

```sh
python3 -m instruments positions/door.json --edit local/door.txt --beats 60 -o local/next.json
```

You can also send in a page of your own with
`python3 -m instruments local/door.txt --english --beats 60`.

## Who struck whom?

> They named Jeanne as the aggressor. They named Louise as the victim.

Give the walking press this page twice. The first time the French says
*Jeanne frappe Louise.* The second time it says *Louise frappe Jeanne.*
After 65,536 beats, can a reader tell which account the players received?

[Keep the original result](../../tests/test_assault.py) ·
`python3 -m unittest tests.test_assault`

The optional `names` rule marks words capitalized and spelled exactly
alike that occur just once in each manuscript. It remembers their French
order outside the players. A sentence opener can qualify by accident.

When each hand carries one marked word, a question goes to the French.
By the time the answer arrives the players may be holding something else.
If the two present hands each carry one mark and their order agrees with
the French, the exchange is refused. Otherwise the usual wager decides.
Try *Louise est frappée par Jeanne.*

The original press still plays by default. The `wrestler` takes every
eligible exchange without consulting either network.

[Operate the press](handle.md) with five instructions or [sit down with
three impressions](sitting.md).

[Two readers](../ring/README.md) can also approach a join one character
at a time. Each can act before reaching it.

[Instruments](../../instruments/README.md) · [The press](../../NOTES.md#the-press) ·
[Other entrances](../../ONBOARDING.md)
