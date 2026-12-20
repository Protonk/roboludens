# A sitting

Put an English page in `.press/en.txt` and the corresponding French in
`.press/fr.txt`. Separate paragraphs with a blank line. The press needs
Python 3.9 or later and ReportLab for printing. Run from the checkout root.

```sh
python3 -m experiments.press sit First
python3 -m experiments.press read First
```

`read` prints the paths of three anonymous impressions. Leave the other
commands for later if you want to read blind.

The copyist, mechanical operator and Luna have the first three seats.
To take Luna’s place, supply a [score](handle.md) with `--score local/score`
at the sitting. To change the company, use e.g.
`--seats original wrestler visitor` with that score. The other available
seats are `copyist`, `mechanical`, `luna`, `original-luna` and
`wrestler-luna`. The last two use Luna’s timing. The press keeps all
three pages even if they coincide.

## The table

```sh
python3 -m experiments.press examine First
python3 -m experiments.press deal First --beats 2
python3 -m experiments.press deal First
```

Every sitting leaves a cut. Either command can also recover the cut from
an earlier three-copy edition. The Double builds from the left and the
Gambler from the right. H buys one placement and T buys two. A second
`deal` continues the saved game. Omit `--beats` to play until it ends.

If the page closes, print it or put it back with the French for a new
sitting. A repeat can go back too.

```sh
python3 -m experiments.press read First --fourth
python3 -m experiments.press return First Second
```

If the players get stuck, `read First --proof` prints the two hands with
the unplaced strips on separate slips between them. Use `examine First`
again to find when a complete page first became impossible.

[Annealing](annealing.md) lets play continue from either outcome.
The press can take three impressions while the game is still going.

## Three measurements

* **Common strips.** Cut at word boundaries. Each word keeps the space and
  punctuation after it. The three pages must use exactly the same strips,
  including repetitions. The search begins at a lower bound obtained by
  allowing each occurrence to be reused. It tries successively larger cuts
  until all three orders fit. On reaching its search budget it reports
  bounds and deals a verified feasible cut. The two-string problem is
  [minimum common string partition](https://www.cs.ucr.edu/~zjie/publications/MCSP_journal.pdf).
* **Median passage.** Start at every word of every page. Enter the TABANRNG
  strip at that word’s zero-based index. H extends left and T extends right.
  At an edge, extend the other way. Keep the last length for which the
  passage still occurs somewhere on all three pages.
* **Information in 32 words.** Count overlapping passages of 32 words on each
  page. Use [Lin’s generalized Jensen–Shannon divergence](https://pdodds.w3.uvm.edu/research/papers/others/1991/lin1991a.pdf#page=5)
  in bits with equal weight for each page. Shorter pages have no reading.

The last two instruments read the words alone. All three preserve case.

## What the players get

Give them the strips and one copy of the loose joins, including the two
page boundaries. Each join carries a word, the intervening punctuation
and space, and the next word. The dealer checks that every arrangement
leaves the same inventory.

An offered strip must fit and leave room for one more at the same end,
or spend the final join. The players consider eligible strips in opposite
alphabetical orders. Each challenger meets the current choice at the
[table](../table/README.md). The two signs say whether each strip is a
single word. Agreement of the two far word endings gives machine A.
A wager beginning with + takes the challenger. A refusal keeps the
current choice. Each player retains one bit.

An observer can check the remaining joins after a game. Draw an arrow
through each strip and another across each unused join. The counts at
the ends already balance, allowing for the two hands. Once this drawing
falls into separate components, one continuous walk is impossible.

The shelf is in `output/pdf/`. Manuscripts, scores and cover assignments
stay in `.press/sets/`. Cuts, orders, joins and numbered checkpoints
stay in `.press/tables/`. Both the shelf and the working files stay local.
