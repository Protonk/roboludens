# Two deliveries

> He put the key in his pocket. She put the house in his name.

I've played five turns. That's the whole English page as I left it.

I can give you the game in progress. I can also give you the page and
let you set the players going on it yourself. Can I get away with
sending you just the page?

```sh
python3 - <<'PY'
from match import Match
from walk import Walk

en = "He put the key in his pocket. She put the house in his name."
fr = "Il a mis la clef dans sa poche. Elle a mis la maison à son nom."

game = Match.open(en, fr)
game.play_turns(5)
page = game.text()
print(page)

inherited = Walk.from_match(game, clock="circuit")
fresh = Walk.open(page, fr, clock="circuit")
for position in (inherited, fresh):
    position.play_beats(1)
    print(position.text())
PY
```

There's room for a third delivery. What would you send?

This pair of sentences was picked for what happens on that first visit.
The first visitors played with the circuit clock. Try `intercalary`
in both places for the new one. You can also take the
[saved position](../../positions/key.json) just before the first beat.

[Instruments](../../instruments/README.md) · [Other entrances](../../ONBOARDING.md)
