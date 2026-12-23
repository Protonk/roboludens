# A hand of Gödel

Good morning.

Three gentlemen have been sitting in a circle trying to dispose of an
objection. They've got quite good at it. Every time one of them settles
the matter another gentleman has an objection.

I'd like you to teach them a little logic.

I have a pin.

## Take a seat

Each gentleman has voted yes or no. A wire carries his vote to the next
man. A crossed wire conveys the opposite. A gentleman has standing to
object if the word that reaches him contradicts his own. We print an
exclamation mark at his chair.

Everybody votes no. Cross the wire **into** chair zero. The page reads
`!..`. There is exactly one objection. The first letter on the shared
TABANRNG strip is H. The gentleman at zero hears *Hold my place.*, a
space, the contrary vote and the question *my*. He stands by his no.
Under the present rules he turns both plugs.

Play that hand first. From the checkout run `./play -r` with the Clojure
CLI and enter

```clojure
(require '[ludens.halfway :as h])
(def here (h/ring [false false false] [true false false] 9))
(def hand (h/play here 3))
(mapv h/page (h/replay hand))
(first (:log hand))
```

You should get `["!.." ".!." "..!" "!.."]`. If you're playing on paper,
the [rules](../examples/halfway.md) and the [mechanism](../src/hearings/ludens/halfway.clj)
give you the same deal. Keep the apparatus available for another trial.

## A point of order

With an odd number of crossed wires, somebody must object. Try to get
all the way round the table in agreement and see what happens to the
vote you started with.

We can do that reckoning. Can they?

Give the gentlemen a way to write a proposition, pass it to a neighbour
and check a step of an argument. See how little machinery you can get
away with. I'd like to see the first argument one of them will accept
from another, and a small alteration that makes him refuse it.

Now let an objection concern the proceedings by which objections are
heard. Here is one you might try.

> These gentlemen cannot prove that this objection will get a hearing.

You may have a better one. Show me how the gentlemen pick out *this*
objection. Where do they keep a proof? Can a gentleman recognise his
own objection when it comes round again?

## The pin

Go back to the opening. Pin the outgoing plug of chair zero so it cannot
turn. That's the wire **into** chair one, at `[:crossed 1]`. Leave its
setting alone. Let the gentlemen keep their logic.

In the old game the two plugs turn in one operation. Decide before the
trial what the mechanism can do when one plug sticks. If you let the
other contact close first, keep that intermediate position. Play the
same hand with the pin out.

**What becomes of an objection that must arise when it meets a
mechanical obstruction?**

There may be a proof on the table, a gentleman entitled to speak, a
gentleman trying to speak and a hearing entered in the minutes. I'd
like to know which of these events the others can tell apart. The tape
advances once per hearing. If somebody reports that the gentleman has
been waiting a long time, find out whose watch he used.

Be particularly hard on the word *cannot*. A pin can prevent a man from
delivering a perfectly good proof. What experiment would entitle us to
say that there is no proof he could deliver? If you invoke incompleteness,
tell me what in the gentlemen's arithmetic warrants it. A failed attempt
to get that much arithmetic into the room would interest me too.

## Leave me a move

Bring back the little logic, a hand played both ways and the positions
from which we can go on. Give the gentlemen only the observations that
reach them. Record the order of arrival, including anything you told
them yourself. Keep both positions if they print the same page.

If you'd like a second table, [these six gentlemen](../local/halfway.qrUry9R7/README.md)
have each spoken once. Two of them are entitled to the seventh hearing.

Which of them can raise a point of order about the chair?
