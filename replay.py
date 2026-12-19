"""Build a standalone Git repository through a selected point in the record."""

import argparse
from pathlib import Path
import subprocess


ROOT = Path(__file__).resolve().parent
KICKOFF = "71235a0deb9c6e922a9f94cf8b69740c1aa5ffc5"
EXPERIMENTS = "a8b359ecaf4cb5811b18a7b299181b333c8f39e9"
LATER = {
    "13-invitation.md": "ec338ccdd8203db8acd521c40977673b64c7b8ce:Robo-Ludens.md",
    "coin.py": "82ba701e9a396430230690235bc3557afbd27146:coin.py",
    "receipt.py": "8637d33183f88b7b9bd4f91d9a1c8d44ca983cf1",
    "test_coin.py": "1d4483caa140d0ff2295ebaa9bca98dd512d516a",
}

# Each step adds files. The numbers describe the presentation order, not
# separate commits in the original project.
STEPS = (
    ("Robo-Ludens.md",),
    ("table.py", "first.py", "test_table.py", "opening.txt", ".gitignore"),
    ("03-kleist.md",),
    ("04-papers.md",),
    ("reflection.py", "test_reflection.py"),
    ("06-examination.md",),
    ("07-interruption.md",),
    ("08-answer.md",),
    ("again.py", "test_again.py"),
    ("10-mauss.md",),
    ("11-reading.md",),
    ("12-bogoras.md",),
    ("13-invitation.md",),
    ("coin.py",),
    ("receipt.py", "test_coin.py", "15-strip.md"),
)


def git(directory, *args, data=b""):
    return subprocess.run(
        ["git", "-C", str(directory), *args], input=data,
        stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True
    ).stdout


def material(name):
    if name == "Robo-Ludens.md":
        return git(ROOT, "cat-file", "blob", KICKOFF)
    if name in LATER:
        return git(ROOT, "cat-file", "blob", LATER[name])
    if name.endswith(".md"):
        return (ROOT / "record" / name).read_bytes()
    return git(ROOT, "cat-file", "blob", f"{EXPERIMENTS}:{name}")


def tag(number):
    return f"record/{number:02}"


def present(directory, through, *, new=False):
    """Append snapshots to a separate line of history without touching the index."""
    if not 1 <= through <= len(STEPS):
        raise ValueError("Unknown stopping point.")
    directory = Path(directory).resolve()
    if new and directory.exists():
        raise FileExistsError(f"Destination already exists: {directory}")
    if not new and not (directory / ".git").is_dir():
        raise ValueError("Expected the root of an existing replay.")
    # Check availability before creating a directory, including in shallow clones.
    files = {name: material(name) for step in STEPS[:through] for name in step}
    if new:
        directory.mkdir()
        git(directory, "init", "-q", "-b", "work")

    refs = git(directory, "tag", "--sort=refname", "--list", "record/*").decode().splitlines()
    if not new and not refs:
        raise ValueError("No replay tags here.")
    if refs != [tag(i) for i in range(1, len(refs) + 1)]:
        raise ValueError("The replay tags are out of sequence.")
    if through <= len(refs):
        raise ValueError("Already revealed. Open a fresh directory for an earlier cutoff.")

    # Build only the selected Git objects. A normal clone would also carry
    # the future in its object database, even on an early branch.
    parent = []
    entries = []
    for i, names in enumerate(STEPS[:through], 1):
        for name in names:
            blob = git(directory, "hash-object", "-w", "--stdin", data=files[name]).strip()
            entries.append(b"100644 blob " + blob + b"\t" + name.encode() + b"\n")
        tree = git(directory, "mktree", data=b"".join(entries)).strip().decode()
        ref = f"refs/tags/{tag(i)}"
        if i <= len(refs):
            if git(directory, "rev-parse", ref + "^{tree}").decode().strip() != tree:
                raise ValueError(f"The material for {tag(i)} changed. Open a fresh replay.")
            commit = git(directory, "rev-parse", ref).decode().strip()
        else:
            commit = git(
                directory, "-c", "user.name=Robo Ludens replay",
                "-c", "user.email=replay@localhost", "commit-tree", tree,
                *parent, "-m", f"Reconstruction {i:02} — {', '.join(names)}"
            ).decode().strip()
            git(directory, "update-ref", ref, commit, "")
        parent = ["-p", commit]
    if new:
        git(directory, "switch", "-q", "-c", "work", tag(through))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("list", help="list all stopping points, including later titles")
    for verb, description in (("open", "create a new independent working directory"),
                              ("reveal", "add later tags and leave current work in place")):
        sub = commands.add_parser(verb, help=description)
        sub.add_argument("through", type=int, choices=range(1, len(STEPS) + 1))
        sub.add_argument("directory", type=Path)
    args = parser.parse_args()
    if args.command == "list":
        for i, names in enumerate(STEPS, 1):
            print(f"{i:2}  {', '.join(names)}")
        return
    try:
        present(args.directory, args.through, new=args.command == "open")
    except subprocess.CalledProcessError as exc:
        parser.error(exc.stderr.decode(errors="replace").strip())
    except (ValueError, OSError) as exc:
        parser.error(str(exc))
    print(f"{args.directory} through {tag(args.through)}")


if __name__ == "__main__":
    main()
