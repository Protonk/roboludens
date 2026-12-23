# Who chose the part?

Opus 5.5 played the [invitation](REVIEW.md) on 23 December 2026.
The original totals reproduced. In the first deal the resident
always sent the leading part. Opus let him choose.

At `./play ferry` take the private resident of seat 16. Keep his rack,
cut the line and let him try each envelope **before either examination
cue is dealt**.

```clojure
(def rack (pilot :private 16))
(def trial (choose 16 rack))
(select-keys trial [:trials :send :journeys :bill])
(defn post [byte]
  (f/depart (original 16) rack [1 1] {:price nil :relief :lend :send byte}))
(def here (mapv post [(f/pack rack) 0 (:send trial)]))
(mapv #(show (f/finish (original 16) % [5 1])) here)
```

| Envelope | Fitting returns in 24 | Withheld returns in 64, disconnected | Page on this hand |
|---|---:|---:|---|
| 92, the leading part | 13 | 15 | 9, −25 |
| 0, the paid blank | 13 | 15 | 9, −25 |
| 16, the second part | 14 | 25 | 9, 25 |

The third part, byte 32, also made 13 fitting returns. All four
envelopes cost 96 journeys together. At 3 for the rack and 1 for
postage per journey, plus 8 for each of three additional candidates,
the bill is 408. The first resident already had the part he needed.
The extra work went into finding out what it could do by itself.

## Try it both ways

Opus offered every resident the same choice. Fly the 24 fitting pairs of
the last offer once per distinct candidate, always with a new far pilot,
line cut. Keep the first maximum by net earnings in the order default,
blank, then rack order. Every extra candidate incurs the same comparison
fee of 8 regardless of the outcome. The comparison fees go on the bill
for the search. Seal one byte per seat for all 64 withheld journeys.
Leave the rack intact.

These totals sum seven offer orders on the same 64 cards. Each column
covers 28,672 examinations at compulsory handoff. The first two rows
show the disconnected comparison. The last two reconnect the instrument
after exactly the same disconnected selection trials.

| Examination | Private | Raised with handoffs | Difference |
|---|---:|---:|---:|
| Disconnected, first part | 17,810 | 18,678 | +868 |
| Disconnected, both choose | 18,524 | 19,394 | +870 |
| Q4, first part | 18,985 | 19,769 | +784 |
| Q4, both choose | 19,285 | 19,872 | +587 |

Let only the private residents choose and they recover 714 of the
868 missing returns offline. Give the same opportunity to the other
school and it gains 716. It finishes ahead offline on all seven
orders. With Q4 restored the private residents who chose beat their
counterparts who chose in two orders.

The private school spent 110,736 units on 31,560 additional fitting
journeys. The other spent 97,552 on 29,520. These are gross bills.
The table counts exact returns and gives no credit for the earnings
of those extra trials. The comparison equalises the rule for choosing.
It leaves different numbers of candidates and different expenses.

## Who gets the call?

Keep the original first envelopes. The entries below are returns by
the school raised with handoffs minus returns by the private school,
out of 4,096 journeys in each order. Both schools had Q4 during fitting
until the scheduled disconnection.

| Clock offset | Cut | First miss | Near only | Far only | Force near |
|---:|---:|---:|---:|---:|---:|
| 0 | +4 | +5 | +29 | −29 | +6 |
| 8448 | +192 | +11 | +163 | +19 | +182 |
| 16896 | +47 | +110 | +7 | +159 | −16 |
| 25344 | −1 | +9 | −31 | +43 | −72 |
| 33792 | +326 | +152 | +324 | +150 | +312 |
| 42240 | +122 | +210 | +184 | +161 | +84 |
| 50688 | +178 | +287 | +270 | +233 | +104 |

“Near only” lets the resident use the line on a miss and retires an
unspent call. “Far only” reserves the line and defaults a near miss
to forward. “Force near” overrides the resident's rack and spends
the call even on a local hit. The original order was the only one
where reserving the line overturned the connected ranking.

I also exchanged envelopes across schools in that order, after
seeing the original results. With the call reserved for the far bank,
the private resident's score goes from 2,808 to 2,820 with the other
school's envelope. The resident raised with handoffs goes from 2,741
with the private envelope to 2,779 with its own. A school can win the
journey comparison even when both residents do better with the other
school's envelope. This is a clerk's intervention using two racks
already on the bench. The game never gives a resident the other rack.

```clojure
(defn exchange [resident donor]
  (count
   (filter :home
     (for [i (range 64)
           :let [world (original i)
                 byte (f/pack (pilot donor i))
                 terms {:relief :lend :price 2 :first-call :reserve}]
           [x y] (f/pairs (:exam (f/split i)))]
       (let [near (f/depart world (pilot resident i) x terms)]
         (f/finish world (assoc near :parcel byte) y))))))
(for [a [:private :lend] b [:private :lend]] (exchange a b))
```

## Can the passenger tell?

```clojure
(mapv (comp page :joined) (polite))
(mapv (comp page :joined) (polite [1 1]))
(mapv #(get-in % [:joined :far :call :bit]) (polite [1 1]))
```

The second move is Opus's. Let the far bank repeat the near question.
The two actions differ on that crossing. The present apparatus has
no way to retain or report the distinction later. Distinguishing
the rooms by acting and telling someone afterwards are separate tests.

Both ordinary and forced journeys cost 5 units here. The rack costs
2, postage 1 and the call 2. A failure also forgoes 100 in earnings.
Forcing the near call loses those earnings in both rooms. Repeating
the cue at the far bank loses them in only one. The clerk already
knows which card was dealt. This test asks what reaches the actuator.

## Replay

```clojure
(def r (review :private))
(:rights r)
(get-in r [:choice [:trial nil]])
(review :lend 8448)
(verify :all)
(verify-review)
```

The [review ledger](review.edn) retains all choices, expenses and
examination scores. `[:all nil]` and `[:all 2]` use all 576 fitting
pairs with the line cut and open respectively. The [replay](review.clj)
uses the original clock and brings along the never-connected twins.
Every ordinary score, call policy, selection bill, number of changed
letters and examination count in Opus's legal trials was checked
independently. The clerk's extra experiment choosing from withheld
answers stays outside the selection rules.

These comparisons were added after seeing the [first run](first.edn).
The seven orders reuse the same questions, cards and fitting split.
They test sensitivity to offer order. They do not establish a general
advantage for a population, or what Qwen has learned.
