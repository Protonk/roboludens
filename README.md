# Robo Ludens

[Small experiments](ONBOARDING.md) with two players and a shared tape.
The players can rearrange passages in a manuscript.
The long-term goal is a REPL where people and agents can invent moves as they play.

Run `./play` for [a first game](noon.clj) or `./play repl` to take a turn.

[The invitation](#the-invitation) · [An idea](epistolary/IDEAS.md) · [Try a move](ONBOARDING.md#keep-a-move-small)

## Where to play

Run `./play list` to see the [examples](examples/). Each named game opens
at a Clojure REPL. A fresh checkout needs the Clojure CLI. The recorded
games and `./play test` need no model server.

| A question | Start here | Rules |
| --- | --- | --- |
| Who moved this word? | `./play place` | [Press](src/press/ludens/) |
| Who heard the answer? | `./play return` | [Hearings](src/hearings/ludens/) |
| Can a borrowed switch bring me home? | `./play roundtrip` | [Gates](src/gates/ludens/) |

Each family can play with the [shared parts](src/shared/ludens/) alone.
Try `./play test table` to run [one set of checks](test/ludens/table_test.clj).
[Where does a new rule belong?](src/AGENTS.md)

## Hands in play

[Gone fishin’](GONE-FISHIN.md) · On the conduct of an investigation

[Do as you did before.](examples/roundtrip/README.md) Run `./play roundtrip` to visit Qwen, Liquid and Qwen again. One gate can spare you the first visit.

[You may ask once.](examples/ferry/README.md) Run `./play ferry` to lend one learned gate to a pilot born halfway home. [Who chose the part?](examples/ferry/second.md)

[Be polite.](examples/lesson/README.md) Run `./play lesson` to give two equivalent instructions the same amendment. The recorded Qwen readers work offline.

[May I have one switch back?](examples/lending/README.md) Run `./play lending` to ask a borrower about someone else's departure.

[Who told her to turn round?](examples/agnesi/README.md) Run `./play agnesi` to take over a wasp's journey on three wires.

[A pair of scissors for Fable](epistolary/FABLE.md) is on the table. Run `./play return` to take over between a gentleman answering and his answer entering the minutes.

[A hand of Gödel](epistolary/GODEL.md) · [Astra's reply](examples/on-the-table/On-the-table.md) · [The return stroke](examples/return/README.md)

## The invitation

> Such a strange game, the only losing move is to ask who wins.

Play is fascinating, or should be to you. It can topple governments (ask the Greens or the Blues about that), instantly change the character of any moment \[Ed: jk\], and it seems to exist everywhere. We try to draw a magic circle around “play” where on the inside we may be serious and on the outside regard it as a triviality. Maybe we draw it to circumscribe the foreign country that is the past, a merrier band of humans might have lived together without a care in the world. Maybe we close that line over adolescence, where play seems to be diverted into the pursuit of status. The magic circle cannot survive when there’s money at stake \[Ed: Unless you go Beast Mode, there’s always an exception and I wouldn’t bet against him\]. Who said that? Speaking of wrestling, we draw a magic circle around that too. Stand on the edge and your eyes read off an interference pattern of kayfabe. Make up your mind too firmly about whether or not the feud is real and it becomes no fun, but stand in the twilight, like Andre the Giant did, and you can save a man’s life by understanding where you are.

Life is a circus, so where’s the ring? Divide things such that you can determine that and you become one of two things, a know-it-all or a spoilsport. I’ve lived my whole life suspecting that people think I’m the former. Maybe even wanting it to be that way, “but it’s the other way.” Marlo was cold-blooded but he knew the game. I’m a spoilsport. I want to stand on the outside of the big-top, pissing in. But that also is a serene determination, despite the jocularity. That means I know whether I’m looking or on display. Maybe I’m a freak. A sword-swallower. I do have a tattoo of an equation where the negative space for the dynamics could fill my whole body. Maybe I’m just zis guy, you know? Just passing along a dusty path, anxious to see the Egress.

Life seems fraught and miserable. I don’t know who to root for in the nature documentary, the young gazelle with a future bright and red or a pride which may grow haggard and starve. People tell my I can orient myself with an iron law about trending into disorder, but all the words they used to talk about it \[Ed: enthalpy, entropy, energy, e.g. ... \] have no valence. When I press them I’m told they have all the “standard subtleties” well in hand. I’m less sure that I can make up my mind. It’d be hard to be wrong.

But those people do, the people I just disparaged with some appeal to greek. They build fantastical machines out of wrongness. They considered a perfectly spherical cow, evenly distributed with milk and discovered you can get a cowlick. Out of that, a hurricane. I speak of course of scientists, but if our science is too precious to critique, I’ll do as the Romans do, and pretend we’re talking about Greeks. The Marxists had a science of wrongness, too. History as science, locked in eternal struggle between thesis and antithesis (told you we’d get to the greeks). Their theory predicts catastrophe at every corner—Marxist economists have successfully predicted nine of the last five recessions—because it is a catastrophe theory, one locked to the world with extraordinary precision. The one thing it can’t tell you, the ONE thing: is the workers’ \[Ed: or is it “worker’s”, that probably won’t be a big issue.\] paradise in the past or the future? It seems imminent. Is it immanent? Marx cheated a little bit by appealing to a hazy past pulled through the eyehole of a Middle Ages workshop, but I think you could see it troubled him. If you **believe** either thing and blame the bosses, the theory does real work. But it cannot decide that for you. You need one measly extra bit, and you ain’t got it.

So maybe we gamble. People get bits out of that. Toss a “fair coin” if you can find one, I’ve never seen one. I’ll try an unfair coin. I’ll tell you it’s a trick now. If you look closer you may come to halt on a precision where it doesn’t look like a trick at all. Go a little further, and I think circumstances will change your mind again.

Let’s play.

Cartoon villainy TBD.

Relax and enjoy the exponential.
