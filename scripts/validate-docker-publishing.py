#!/usr/bin/env python3
from pathlib import Path
import re
import sys
import yaml

ROOT = Path(__file__).resolve().parents[1]
WORKFLOW = ROOT / ".github/workflows/docker-publish.yml"
BUILD_VERIFY_WORKFLOW = ROOT / ".github/workflows/docker-build-verify.yml"
EXPECTED = {
    "esp-home-assistant-server",
    "esp-home-assistant-web",
    "esp-home-assistant-firmware-builder",
}


def fail(message):
    print(f"container-publishing-validation: FAIL - {message}")
    return 1


def read_yaml(path):
    try:
        return yaml.safe_load(path.read_text(encoding="utf-8"))
    except yaml.YAMLError as error:
        raise ValueError(f"invalid YAML in {path.name}: {error}") from error


def main():
    if not WORKFLOW.is_file() or not BUILD_VERIFY_WORKFLOW.is_file():
        return fail("one or more container workflows are missing")
    try:
        data = read_yaml(WORKFLOW)
        verify = read_yaml(BUILD_VERIFY_WORKFLOW)
    except ValueError as error:
        return fail(str(error))

    text = WORKFLOW.read_text(encoding="utf-8")
    job = data.get("jobs", {}).get("docker-images")
    if not job:
        return fail("GHCR publishing matrix job is missing")
    images = job.get("strategy", {}).get("matrix", {}).get("include", [])
    if len(images) != 3 or {x.get("image") for x in images} != EXPECTED:
        return fail("publishing matrix does not match expected images")
    required = [
        "ghcr.io", "packages: write", "secrets.GITHUB_TOKEN",
        "tr '[:upper:]' '[:lower:]'", "linux/amd64,linux/arm64",
        "push: ${{ steps.meta.outputs.publish == 'true' }}",
        "username: ${{ github.actor }}",
    ]
    for item in required:
        if item not in text:
            return fail(f"GHCR publishing requirement missing: {item}")
    if "DOCKERHUB_USERNAME" in text or "DOCKERHUB_TOKEN" in text:
        return fail("Docker Hub credentials must not be used")
    if "pull_request" in text:
        return fail("publishing workflow must not publish pull requests")
    for action in re.findall(r"^\s+uses:\s*(.+)$", text, re.MULTILINE):
        action = action.strip()
        if "/" not in action or "@" not in action:
            return fail(f"malformed action reference: {action}")

    verify_job = verify.get("jobs", {}).get("build-verify")
    verify_images = (
        verify_job.get("strategy", {}).get("matrix", {}).get("include", [])
        if verify_job else []
    )
    if len(verify_images) != 3 or {x.get("image") for x in verify_images} != EXPECTED:
        return fail("build-verification matrix differs from publishing matrix")
    verify_text = BUILD_VERIFY_WORKFLOW.read_text(encoding="utf-8")
    if "linux/amd64,linux/arm64" not in verify_text or "push: false" not in verify_text:
        return fail("build-verification must target both platforms without publishing")
    if "docker/login-action" in verify_text or "DOCKERHUB_" in verify_text:
        return fail("build-verification must not authenticate to a registry")

    print("container-publishing-validation: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
