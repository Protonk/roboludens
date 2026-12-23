## Before adding a rule

Try another deal. Change a supply, reorder two moves, or lend a part.
Keep the hands that show why the difference matters. A saved hand
and a question may give the next player everything they need.

Try a reading or a sequence of moves at the REPL. If it earns a place,
keep it with the [example](../examples/). If a player needs the reading,
give it a time of arrival and charge for it.

What could the player do under the proposed rule that no arrangement
of the present moves lets them do? Put that difference in a test. Keep
the old hand playable with the rule switched off.

## Where to put it

Each directory below is a Clojure source root. The name `ludens.table`
still opens [table.clj](hearings/ludens/table.clj).

- [Press](press/ludens/) deals in manuscripts, journeys and the trace of a word.
- [Hearings](hearings/ludens/) follows an objection from a reader to the minutes.
- [Gates](gates/ludens/) follows a switch from Agnesi through lending and the recorded readers.
- [Shared](shared/ludens/) holds the clock, neurons, readers, text and file format.
  Move a part here when two families have a use for it.

Each family draws on its own rules and the shared parts. Try combinations
of games in an example. `./play test architecture` checks the dependencies
declared in the namespaces against [the source roots](../deps.edn).

## In play

Give identical players identical means. Let their circumstances differ.

Keep the clock replaceable. Preserve enough of the order of events to
reconsider how to count them.

If something leaves the page, keep track of where it went.
Give the reader the whole manuscript. Keep the working papers separate.

Where possible, let a new instrument read games already played.
