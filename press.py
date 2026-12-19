#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.9"
# dependencies = ["reportlab==4.4.9"]
# ///
"""Public entry point for experiments/press/press.py."""

from experiments.press.press import (
    INTERVAL, OPENING, Press, read, write_new, main,
)


if __name__ == "__main__":
    main()
