"""Carry one French text around both oriented triangles, one leg at a time."""
import argparse
import json
from pathlib import Path
import re

from experiments.press.edition import check_label, deal
from experiments.press.examine import information
from experiments.press.match import WORD, paragraphs
from experiments.press.press import read, write_new


# The final English leg puts all the readers on the same footing. The
# out-and-back journey is also what remains if the German stops are skipped.
DIRECT = "fr-en"
VIA_GERMAN = "fr-de-en-fr-en"
VIA_ENGLISH = "fr-en-de-fr-en"
RETRACE = "fr-en-fr-en"
READERS = (DIRECT, VIA_GERMAN, VIA_ENGLISH)
ROUTES = (*READERS, RETRACE)


def legs():
    for route in ROUTES:
        edges = route.split("-")
        for stop in range(2, len(edges)+1):
            yield "-".join(edges[:stop])


def relay(french, translate):
    """Keep the actual arrivals. A common prefix is travelled only once."""
    pages = {"fr": french}
    for path in legs():
        if path in pages:
            continue
        parent, target = path.rsplit("-", 1)
        source = parent.rsplit("-", 1)[-1]
        pages[path] = translate(pages[parent], source, target)
        if len(paragraphs(pages[path])) != len(paragraphs(french)):
            raise ValueError(f"A paragraph went missing on the leg to {path}.")
    return pages


def load_relay(home, label):
    check_label(label)
    vault = home / ".press" / "sets" / label
    pages = json.loads(read(vault / "relay.json"))["pages"]
    if pages["fr"] != read(vault / "fr.txt"):
        raise ValueError("This circuit started from a different French manuscript.")
    n = len(paragraphs(pages["fr"]))
    if not n or any(len(paragraphs(pages[path])) != n for path in legs()):
        raise ValueError("Incomplete relay.")
    return pages


def readings(home, label, compositor):
    """Print the direct English and the two English readings of returned French."""
    pages = load_relay(home, label)
    covers = deal(pages[DIRECT], pages["fr"], READERS)
    shelf = home / "output" / "pdf" / "Circuits" / label
    key = home / ".press" / "sets" / label / "circuits.json"
    paths = [shelf / (c+".pdf") for c in covers]
    if key.exists() and all(path.is_file() for path in paths):
        return paths
    if key.exists() or shelf.exists():
        raise FileExistsError("An incomplete set is already on the shelf.")
    copies = [compositor(pages[r]) for r in covers.values()]
    tapes = [tuple(WORD.findall(pages[r])) for r in READERS]
    info = dict(covers=covers, bits32=information(tapes))
    for path, copy in zip(paths, copies):
        write_new(path, copy)
    write_new(key, json.dumps(info, indent=2).encode())
    return paths


class LocalTranslator:
    """Run M2M100 locally. Only the translator needs the optional packages."""

    def __init__(self, folder):
        import ctranslate2
        import sentencepiece
        self.encoder = sentencepiece.SentencePieceProcessor(
            model_file=str(folder / "sentencepiece.bpe.model"))
        self.engine = ctranslate2.Translator(str(folder), device="cpu", compute_type="int8",
                                           inter_threads=1, intra_threads=4)
        self.details = dict(model=folder.name, ctranslate2=ctranslate2.__version__,
                            sentencepiece=sentencepiece.__version__, beam=3)

    def translate(self, sentences, source, target):
        encode = self.encoder.encode
        inputs = [[f"__{source}__"] + encode(s, out_type=str) + ["</s>"] for s in sentences]
        if max(map(len, inputs)) > 1024:
            raise ValueError("A passage is too long for the translator.")
        prefix = f"__{target}__"
        replies = self.engine.translate_batch(
            inputs, target_prefix=[[prefix] for _ in inputs],
            beam_size=self.details["beam"], max_batch_size=12, max_input_length=1024,
            max_decoding_length=512, return_end_token=True)
        for reply in replies:
            tokens = reply.hypotheses[0]
            if tokens[0] != prefix or tokens[-1] != "</s>":
                raise ValueError(f"Unfinished translation from {source} to {target}.")
            text = self.encoder.decode(tokens[1:-1]).strip()
            if not text:
                raise ValueError("Empty translation.")
            yield text

    def __call__(self, text, source, target):
        print(f"{source} → {target}", flush=True)
        paragraphs_in = [re.split(r"(?<=[.!?])\s+(?=[A-ZÀ-Þ])", p) for p in paragraphs(text)]
        parts = [s for p in paragraphs_in for s in p]
        translated = self.translate(parts, source, target)
        return "\n\n".join(" ".join(next(translated) for _ in para) for para in paragraphs_in)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("label")
    parser.add_argument("model", type=Path)
    args = parser.parse_args()
    check_label(args.label)
    vault = Path(".press/sets") / args.label
    out = vault / "relay.json"
    if out.exists():
        parser.error("That sitting already has a relay.")
    translator = LocalTranslator(args.model)
    pages = relay(read(vault / "fr.txt"), translator)
    data = dict(translator=translator.details, pages=pages)
    print(write_new(out, json.dumps(data, ensure_ascii=False, indent=2).encode()))


if __name__ == "__main__":
    main()
