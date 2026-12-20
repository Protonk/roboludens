"""Pass one paragraph at a time between languages. Keep what went into each leg."""
from experiments.press.match import paragraphs
from experiments.ring.letters import Passage


def journey(french, route, translate, *, early=False, checkpoint=None):
    languages = route.split("-")
    if (languages[0] != "fr" or len(languages) < 2 or not all(languages)
            or not paragraphs(french)):
        raise ValueError("Start with French and name an arrival.")
    game = Passage()
    log = []
    for n, paragraph in enumerate(paragraphs(french)):
        # Start the next paragraph with empty hands. A word on the preceding
        # page still has its letters, and both readers keep their state.
        game.parcel = None
        steps = []
        text = paragraph
        for src, dst in zip(languages, languages[1:]):
            departure, local = game.leave(text, n % 2, early=early)
            hand = game.record()
            translated = translate(departure, src, dst)
            if len(paragraphs(translated)) != 1:
                raise ValueError("Expected one translated paragraph.")
            text, delivered = game.arrive(translated)
            steps.append(dict(src=src, dst=dst, departure=departure, hand=hand, translated=translated,
                              arrival=text, events=local+delivered))
        item = dict(source=paragraph, steps=steps, position=game.record())
        log.append(item)
        if checkpoint:
            checkpoint(n, item)
    return dict(route=route, early=early, log=log)


def manuscript(result):
    return "\n\n".join(p["steps"][-1]["arrival"] for p in result["log"])


def replay(result):
    """Rerun every vote and transfer against the actual translations, offline."""
    arrivals = iter(step for item in result["log"] for step in item["steps"])

    def translated(page, src, dst):
        saved = next(arrivals, None)
        if not saved or (src, dst, page) != (saved["src"], saved["dst"], saved["departure"]):
            raise ValueError("The translator received a different page.")
        return saved["translated"]

    source = "\n\n".join(item["source"] for item in result["log"])
    actual = journey(source, result["route"], translated, early=result["early"])
    if actual != result:
        raise ValueError("The handovers disagree.")
    return manuscript(actual)
