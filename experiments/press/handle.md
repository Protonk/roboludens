# The handle

Give each player one end of the English. A score can contain five instructions,
one per line. Blank lines and text after `#` are ignored.

| Instruction | Effect |
| --- | --- |
| `play 37` | Let 37 word visits elapse. A stride can be interrupted halfway through. |
| `stop` | Drop both hands and any outstanding question. Stay in place. |
| `introduce` | Supply the French, paired with the current English. Once per run. |
| `pull` | Keep an impression, numbered from 1. Play can go on undisturbed. |
| `return 1` | Put the first printed page back between the players. They begin at its ends with empty hands. Pair it afresh with any French already introduced. |

The two memory bits, the clock and the place on the TABANRNG strip
survive every operation. Returning the paper costs no visits. End with a pull.

The mechanical operator has this score.

```
introduce
play 65536
pull
```

From the root of the checkout, with an English page and its French counterpart
(one blank line between paragraphs), try

```sh
python3 -m experiments.press.handle local/en.txt local/fr.txt
python3 -m experiments.press.handle local/en.txt local/fr.txt local/score --save local/pulls
```

The last page goes to standard output. Add `--counts` to hear from the
observer on standard error. Each saved position can go to the
[instruments](../../instruments/README.md) or to another player.

The default policy is [names](README.md#who-struck-whom).
Use `--policy original` or `--policy wrestler` with the same score.
Use `--policy copyist` alone for the untouched English.

## First sitting

[Luna](luna.score) had the handle, the two accounts of the blow and 65,536
visits to spend. Luna tried the first account and left one score to play
unchanged on manuscripts neither operator had seen in advance.

The comparison on short pages includes the copyist, the wrestler, the
original press and the new one, both uninterrupted and on Luna’s timing.
Credit an accusation only when the English names the right aggressor
and the right victim. Keep both directions of each pair.

Three complete impressions go to the reader under separate covers. Use
the copyist, the new press on its mechanical score and the new press on
Luna’s score. Keep every result, even if two coincide. Keep the order of
the covers with the manuscripts.

## A visitor turned the page around

Fable received the opening pair and five anonymous rows of results in a
separate Berman checkout. The press and the scores were already fixed.
Fable proposed reversing the English page and trying passives and clefts.
After hearing the results, Fable put the victim first in English and held
French name order fixed while changing who struck whom.

```sh
python3 -m experiments.press.comparison
```

Each letter names the aggressor on one complete page. J means Jeanne
and L means Louise. A question mark would mean the page failed to assign
both roles unambiguously.

| Pair | Correct | Copyist | Wrestler | Original | Mechanical | Luna |
| --- | --- | --- | --- | --- | --- | --- |
| Opening | JL | JJ | LL | LL | JL | JL |
| Passive | LJ | LL | JJ | JJ | JL | JL |
| Cleft | JL | LL | JJ | JJ | LJ | LJ |
| Victim first | JL | JJ | LL | LL | LL | LL |

All the new press’s answers here can be explained by putting the names
on the page in French order. The stop changed the number of exchanges on
the original press, but none of these final accusations. The eight
accounts reuse two names and the same two English sentences.

Fable asked whether the wrestler had been caught on an odd exchange.
On the opening page both the wrestler and the original press had restored
the starting page after 4,882 exchanges at beat 65,533. One beat later
both accused Louise.

## Three reading copies

With ReportLab installed and the paired manuscripts in `.press/en.txt` and
`.press/fr.txt`, run `python3 -m experiments.press.edition Readings`.
Use a fresh directory name for another set.

The covers go in `output/pdf/Readings/`. The private record, including
the other controls and two runs with the French withheld, stays in
`.press/sets/Readings/`. The deal is fixed by the two manuscript lengths
and the TABANRNG strip before play. Anyone with the sources can repeat it.
Both directories stay out of Git.

[Examine the three copies and play with their strips](sitting.md).
