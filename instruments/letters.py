"""Follow particular letters from hand to hand, even when spellings coincide."""
from collections import Counter, defaultdict


def paths(result):
    """Keep the identity of a pair, the hands involved and the words at receipt."""
    chains = defaultdict(list)
    for paragraph, item in enumerate(result["log"], 1):
        for leg, step in enumerate(item["steps"], 1):
            for event in step["events"]:
                language = step["dst"] if event["beat"] > step["hand"]["beat"] else step["src"]
                chain = chains[event["number"]]
                if event["action"] != ("receive" if len(chain) % 2 else "give"):
                    raise ValueError("A delivery is out of order.")
                if not event["word"].endswith(event["letters"]):
                    raise ValueError("The word does not carry these letters.")
                if chain:
                    previous = chain[-1]
                    next_seat = (1-previous["seat"] if event["action"] == "receive"
                                 else previous["seat"])
                    if (event["seat"] != next_seat or event["letters"] != previous["letters"]
                            or paragraph != previous["paragraph"] or event["beat"] <= previous["beat"]):
                        raise ValueError("Broken chain of custody.")
                    if event["action"] == "give" and (
                            language, event["place"], event["word"]) != (
                            previous["language"], previous["place"], previous["word"]):
                        raise ValueError("The gift left from a different word.")
                chain.append(dict(event, paragraph=paragraph, leg=leg, language=language))
    return dict(chains)


def report(result):
    routes = paths(result)
    counts = Counter(sent=0, received=0, gifts=0, exchanges=0, crossings=0, back_to_french=0)
    for chain in routes.values():
        receipts = chain[1::2]
        counts["sent"] += 1
        counts["received"] += bool(receipts)
        counts["gifts"] += len(receipts) >= 2
        counts["exchanges"] += sum(r.get("exchanged", False) for r in receipts)
        crossed = [b["language"] for a, b in zip(chain[::2], receipts)
                   if a["language"] != b["language"]]
        counts["crossings"] += len(crossed)
        counts["back_to_french"] += (chain[0]["language"] == "fr" and "fr" in crossed)
    return dict(counts)
