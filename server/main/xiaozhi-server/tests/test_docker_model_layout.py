from pathlib import Path

import pytest
import yaml

from scripts.migrate_voice_models import migrate_legacy_model_directory


REPOSITORY_ROOT = None
for parent in Path(__file__).resolve().parents:
    compose_path = parent / "docker-compose.yml"
    if compose_path.is_file():
        compose_data = yaml.safe_load(compose_path.read_text(encoding="utf-8")) or {}
        if "voice-server" in compose_data.get("services", {}):
            REPOSITORY_ROOT = parent
            break


def test_voice_models_volume_does_not_mask_packaged_vad():
    if REPOSITORY_ROOT is None:
        pytest.skip("Compose file is only present in the repository checkout")
    compose = yaml.safe_load(
        (REPOSITORY_ROOT / "docker-compose.yml").read_text(encoding="utf-8")
    )
    voice_server = compose["services"]["voice-server"]
    model_mounts = [
        mount
        for mount in voice_server["volumes"]
        if mount.startswith("voice_models:")
    ]

    assert model_mounts == [
        "voice_models:/opt/xiaozhi-esp32-server/models/SenseVoiceSmall"
    ]
    assert "voice_models" in compose["volumes"]


def test_legacy_volume_migration_moves_only_non_conflicting_files(tmp_path):
    model_dir = tmp_path / "SenseVoiceSmall"
    legacy_dir = model_dir / "SenseVoiceSmall"
    legacy_dir.mkdir(parents=True)
    (legacy_dir / "model.pt").write_bytes(b"existing model")
    (legacy_dir / "config.yaml").write_text("legacy", encoding="utf-8")
    (model_dir / "config.yaml").write_text("current", encoding="utf-8")

    moved, conflicts = migrate_legacy_model_directory(model_dir)

    assert moved == ["model.pt"]
    assert conflicts == ["config.yaml"]
    assert (model_dir / "model.pt").read_bytes() == b"existing model"
    assert (model_dir / "config.yaml").read_text(encoding="utf-8") == "current"
    assert (legacy_dir / "config.yaml").read_text(encoding="utf-8") == "legacy"
