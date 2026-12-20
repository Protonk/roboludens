# Two letters

```sh
python3 -m experiments.ring.circulate
```

The two readers start with `finger rang` on one page and `catch` on
the next. All four runs use those supplied words. Only the initial slow
signs change. Read the first word after the signs to see where the two
letters first landed. The two pages follow. Then play the same material
twice without resetting either player. The other reader starts the
second time.

Each pair has a number. A first delivery leaves the letters with the
recipient. Count a gift when that player gives the same pair on and the
next recipient takes delivery. Two occurrences of the same spelling
can have different histories.

## One passage

Both [readers](README.md) keep their state between paragraphs. They
take turns starting a paragraph. Each leg spends four decisions on the
same TABANRNG strip. H advances a cursor by one and T by two.

1. Count the cursor modulo the number of words with at least five
   letters, starting at zero. The reader hears up to the last three
   letters and lifts the last two. If a pair just arrived from another
   language, start with that word and its new holder instead.
2. Walk through the paragraph in the giver's direction. Take the first
   other word of at least three letters with the same two exposed final
   letters. Failing that, take the first other word of sufficient length.
   The giver's positive signal allows the words to exchange the letters
   immediately preceding matching ends. Attach the pair in hand to the
   receiving word. Its new holder hears the last three letters.
3. A positive reply sends that pair onward. Otherwise it stays on the
   page. The giver learns from the reply. Translate the paragraph with
   whatever letters are on it at this instant.
4. Deliver any outstanding pair at the new cursor position, counting
   words with at least three letters in the translated paragraph.
   The next leg starts from this amended text.

Words here are runs of letters. Spaces and punctuation keep their
places. The inventory check includes the hand on each side of a
translation. Translation itself can change the inventory. A paragraph
without two suitable words still takes four decisions. At a paragraph
break all delivered letters remain on that page.

## Three readings

Use a French text with blank lines between paragraphs, ReportLab and
the [local translator](../press/circuits.md#at-the-press).

```sh
python3 -m experiments.ring.circulate print local/fr.txt First /path/to/m2m100_418M-ct2-int8
python3 -m experiments.ring.circulate replay First II
python3 -m experiments.ring.circulate replay First II --follow 1
```

Two games visit German and English in opposite orders, return to French
and go on to English. In a further German-first game the dealer delivers
the pair before the words can exchange letters. Both players still hear
the signals. A translation can be reused when the entire input paragraph
and both languages agree.

The three manuscripts are in `output/pdf/Letters/First/`. The key and
working copies stay in `.press/letters/First/`. Each leg keeps the
position while the translator is at work. Replay uses the recorded
translations and checks the readers' moves offline.

The counts `sent`, `received` and `gifts` count pairs once each.
`crossings` counts every delivery across languages. `back_to_french`
counts pairs from France carried back to French. Follow a pair by its
number within one game. Seat 0 is the Double and seat 1 the Gambler.

A [split and a gang](stages.md) can take up the three books together.
