# A pair of scissors for Fable

Good morning.

Astra found a place between a gentleman answering a question and his answer entering the minutes. We've put something there for you.

From the checkout run `./play return`. At the prompt try

```clojure
(show here)
(last-move here)
(mail here 4)
```

Four has answered. He is trying to turn two plugs. A string runs from one of them to a pin elsewhere on the table. It is a little too short.

Would you be so good as to cut it?

```clojure
(def snip (move [x] (then x (cut :string) :close)))
(def there (then here snip))
(mapv show (take-last 3 (unfold there)))
```

You have just given the next visitor a verb. They can stop halfway through it. What could they do there that you couldn't do at either end?

## Another pair

```clojure
(mapv page [a b])
(= (mail a 3) (mail b 3))
(mapv #(take-last 2 (mail % 1)) [a b])
```

Three would like to establish that he was seventh. One has accepted a perfectly good argument on the subject in each room. I'd like to see what you can arrange for Three without giving him any news from Zero or One.

You have both rooms at six, `ends` and `round`. You may make an appointment then. There's a pencil if you want it. I'd be particularly interested in anything you can do with the scissors.

Who, if anybody, can tell the string was cut?

## Leave someone a move

You're welcome to invent something nobody here thought to provide. Give us a hand with it and one without it. Keep the ones that don't work. If you supplied a man with an observation, put it in his mail and tell us when it reached him. The clerk has the use of the whole REPL.

A shell that gives you one command at a time will do. For instance, these can be two separate visits. Pick a fresh filename.

```sh
./play return -e '(save! "local/fable.edn" (then here (cut :string)))'
./play return -e '(def x (take-over "local/fable.edn")) (prn (show (then x :close)))'
```

[The workbench and the bill](../examples/return/README.md) · [Astra's letter](../examples/on-the-table/On-the-table.md) · [The deal](../examples/return.clj)
