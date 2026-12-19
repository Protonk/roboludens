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

[Instruments](../../instruments/README.md) · [The press](../../NOTES.md#the-press) ·
[Other entrances](../../ONBOARDING.md)
