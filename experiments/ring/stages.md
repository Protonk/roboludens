# A split and a gang

Start with three [journeys](letters.md) already on the shelf. The
dealer checks their replays and brings the same French and the three
finished English manuscripts to two fresh readers. No translator runs
during these stages.

```sh
python3 -m experiments.ring.rehearse First --stages 6
python3 -m experiments.ring.rehearse First --stages 6 --keep
python3 -m experiments.ring.rehearse First --target local/other.txt
python3 -m experiments.ring.rehearse First --stages 16 --print First
```

The last command needs ReportLab. The books go to
`output/pdf/Stages/First/`. The deal and the replay stay in
`.press/stages/First/`. The three names in the deal refer to the
starting manuscripts. Type can move between them.

## Play without an archive

```python
from experiments.ring.stages import Stages
from instruments.stages import alternate, play, replay, working, impressions, across_time, probe

game = Stages("La vertu du catch, c'est d'être un spectacle excessif.",
              ["The cat fell into the ring.", "The cat went into the match.",
               "A cat fell on its back."])
first = game.advance("split")
print(game.french[0])
second = game.advance("gang")
print(game.french[0])
here = game.record()
print(game.advance("split")[0]["word"])
```

A position includes the working French, the dealer's original, three
books, both players and the clock. Give `Stages` a replacement strip
with `tape="TTH"` or leave it on TABANRNG. Each paragraph can have
one outstanding delivery or one appointment.

**Split.** Take two ticks per paragraph, even when a loan or an occupied
hand prevents a new offer. Begin with the [two-letter rule](letters.md#one-passage).
Stop at the first delivery and leave the two preceding letters alone.
The giver fits the reply. Keep the signs used in the fit with this
particular pair.

Take as many words from each English paragraph as the two players heard
characters, limited by the shortest paragraph. Count the cursor plus
the French donor's word index modulo the possible starts. A positive
reply counts from the left, a negative one from the right. A positive
proposal sends each strip to the next book, a negative one to the
previous book. Punctuation between words stays on the page.

**Gang.** For each loan, the dealer looks up the missing ending in
the original French. Read the three English paragraphs side by side
from the left, one word per book per tick. Stop at the first row with
that ending, including all ties. Spelling and case count. The dealer
alone sees this evidence.

If the search fails, spend another tick and expose one of the two
missing letters. After one exposure the debt stays open. A match or
a second exposure lets the holder give the actual pair back. The last
word to give and the player who gave it have the next appointment
there. The English stays as it was at the entrance.

On that second receipt the original giver subtracts this answer's
`xxᵀ` and `xy` from the [fit](README.md#the-votes). Leave both readers'
current signs alone. With `forget=False` on a gang, or `--keep` throughout,
the answer stays fitted. An earlier position and the log remain available
to an observer.

## Interruptions

```python
plan = alternate(8)
plan[0]["skip_fit"] = [0]
plan[1]["witnesses"] = [1, 1, 1]
plan[2]["skip_appointment"] = [0]
trial = play(here, plan)
positions = list(replay(trial))
print(working(positions[0]) == working(positions[4]))
print(across_time(impressions(trial), here["number"], 2, width=2))
```

All addresses start at zero. A skipped fit still lets the proposer hear
the reply. A skipped appointment keeps the appointed player and lets
the clock call the word. A gang can hear one book three times, or none
with `witnesses=[]`. Pass `target=text` to one gang to ask for an English
ending instead. Project the French donor's fractional position onto
the target paragraph's words of at least two letters. The target supplies
only the question. The CLI supplies it at stage four.

```python
copies = probe(here, alternate(8),
               dict(seat=0, book=0, paragraph=0, place=1, letters="ch"))
```

The visitor adds two letters to a word. The recipient hears its new
ending. The giver's hand cannot start another loan until the recipient
makes a positive proposal and passes both letters on to the first word
of a newly arrived English strip in the next book. A moving word carries
the pair with it in the meantime. The three games run unassisted, with
this insertion, and with the same hand occupied until the measured
release beat. An unreleased hand stays occupied on both copies.

`working` compares the French, players, appointments, loans and hand.
It leaves out the clock, English and serial numbers. For the English,
`across_time` reads each book at stages m, m+k and m+2k with the
[three-way measure](../press/sitting.md#three-measurements). Its usual
window is 32 words. Neither reading reaches the players.

A [third word](triangle.md) can speak or lend two letters during a single split.

At a return a reader can also [exchange a sign for word order](exchange.md).

## Hearing your own letters

On an ordinary split with `echo=True`, the recipient can reach a letter
the giver sent without hearing it. If the recipient reads on, the giver
hears that letter before the next one is read. If the recipient stops
there, the giver hears the reply first and then the letter. This includes
stopping at the edge of the window. Each letter reaches the giver at most
once. The two players can supply different first letters of their windows.
Only the final pair travels.

The log lists arrivals at the giver in order on the reply beat. Offset
zero means the first letter of the pair. The original offer supplies the
fit. The two original reading lengths still set the width of the cut.
The extra hearing costs no clock tick. Omit `echo` to play without it.

```python
from experiments.ring.stages import Stages
from instruments.appointments import kept, openings, rehear
from instruments.exchange import schedule

g = Stages("combat savoir.", ["at noon."] * 3)
g.next = [[0, 1]]
g.clock.players[0].fast = 115
g.clock.players[1].fast = 251
g.clock.players[1].slow = 1
left, right = openings(g.record(), 0, schedule(3, echo=True, order="walk"))
for game in (right, rehear(right, 0, 0, "reply-first"), rehear(right, 0, 0, "reply-last")):
    print(game["log"][0]["events"][0]["arrivals"], kept(game))
```

These starting signs came from one visit to *combat* in a longer game.
Here each book has two words and both fits start empty. In the second
opening the giver hears *a*, no, *t*. Seat 1 then opens on *savoir*.
Moving the same no to either end gives seat 0 that turn.

`openings` changes only the appointed seat on the chosen paragraph.
`rehear` takes an absolute stage number and a paragraph, starting at zero.
It records the change under `alter_echo` on that split. With `"mute"` it
withholds the returning letters there and keeps the reply. With
`"reply-first"` or `"reply-last"` it preserves the letters and their order.
`kept` records the seat by return stage, opening stage, paragraph, word
index and word. An appointment still waiting at the exit has no entry.
