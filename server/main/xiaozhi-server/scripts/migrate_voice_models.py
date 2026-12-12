#!/usr/bin/env python3
"""Preserve model files from the legacy root-mounted Docker volume layout."""

from __future__ import annotations

from pathlib import Path

PROJECT_ROOT = Path(__file__).resolve().parents[1]
MODEL_DIR = PROJECT_ROOT / "models" / "SenseVoiceSmall"


def migrate_legacy_model_directory(
    model_dir: Path = MODEL_DIR,
) -> tuple[list[str], list[str]]:
    nested_dir = model_dir / "SenseVoiceSmall"
    if not nested_dir.is_dir():
        return [], []

    moved: list[str] = []
    conflicts: list[str] = []
    for source in sorted(nested_dir.iterdir()):
        destination = model_dir / source.name
        if destination.exists() or destination.is_symlink():
            conflicts.append(source.name)
            continue
        source.rename(destination)
        moved.append(source.name)
    return moved, conflicts


def main() -> None:
    moved, conflicts = migrate_legacy_model_directory()
    if moved:
        print(f"Migrated legacy voice model entries: {', '.join(moved)}")
    if conflicts:
        print(
            "Preserved legacy entries that conflict with existing files: "
            + ", ".join(conflicts)
        )


if __name__ == "__main__":
    main()
