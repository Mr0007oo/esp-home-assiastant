#!/usr/bin/env python3
from pathlib import Path
import re
import sys

import yaml


ROOT = Path(__file__).resolve().parents[1]
WORKFLOW = ROOT / ".github" / "workflows" / "docker-publish.yml"
BUILD_VERIFY_WORKFLOW = (
    ROOT / ".github" / "workflows" / "docker-build-verify.yml"
)


def fail(message: str) -> int:
    print(f"docker-publishing-validation: FAIL - {message}")
    return 1


def main() -> int:
    if not WORKFLOW.is_file():
        return fail("workflow file is missing")

    text = WORKFLOW.read_text(encoding="utf-8")
    try:
        data = yaml.safe_load(text)
    except yaml.YAMLError as error:
        return fail(f"invalid YAML: {error}")

    if "docker-images" not in data.get("jobs", {}):
        return fail("docker-images matrix job is missing")

    job = data["jobs"]["docker-images"]
    include = job.get("strategy", {}).get("matrix", {}).get("include", [])
    if len(include) != 3:
        return fail("expected exactly three application image matrix entries")

    if "linux/amd64,linux/arm64" not in text:
        return fail("required amd64/arm64 platforms are missing")

    for action in re.findall(r"^\s+uses:\s*(.+)$", text, flags=re.MULTILINE):
        action = action.strip()
        if "${{" in action:
            continue
        if "/" not in action or "@" not in action:
            return fail(f"malformed action reference: {action}")

    if "DOCKERHUB_USERNAME" not in text or "DOCKERHUB_TOKEN" not in text:
        return fail("Docker Hub secrets are missing")
    if "tr '[:upper:]' '[:lower:]'" not in text:
        return fail("lowercase namespace normalization is missing")
    if "push: ${{ steps.publish.outputs.publish == 'true' }}" not in text:
        return fail("publish authorization gate is missing")
    if 'elif [[ "$EVENT_NAME" == "push" && "$REF_TYPE" == "branch" && "$REF_NAME" == "main" ]]' not in text:
        return fail("main branch must publish automatically")
    if "username: ${{ steps.publish.outputs.namespace }}" not in text:
        return fail("Docker Hub login must use the normalized lowercase namespace")
    if 'elif [[ "$EVENT_NAME" == "push" && "$REF_TYPE" == "branch" && "$REF_NAME" == "main" ]]' not in text:
        return fail("main branch must publish automatically")
    if "username: ${{ steps.publish.outputs.namespace }}" not in text:
        return fail("Docker Hub login must use the normalized lowercase namespace")
    if "pull_request" in text:
        return fail("unexpected pull_request publication trigger")

    names = {entry["image"] for entry in include}
    expected = {
        "esp-home-assistant-server",
        "esp-home-assistant-web",
        "esp-home-assistant-firmware-builder",
    }
    if names != expected:
        return fail("image matrix names differ from inventory")

    if not BUILD_VERIFY_WORKFLOW.is_file():
        return fail("Docker build-verification workflow is missing")

    verify_text = BUILD_VERIFY_WORKFLOW.read_text(encoding="utf-8")
    try:
        verify_data = yaml.safe_load(verify_text)
    except yaml.YAMLError as error:
        return fail(f"invalid build-verification YAML: {error}")

    verify_job = verify_data.get("jobs", {}).get("build-verify")
    if not verify_job:
        return fail("build-verification job is missing")
    verify_include = (
        verify_job.get("strategy", {}).get("matrix", {}).get("include", [])
    )
    if len(verify_include) != 3:
        return fail("build-verification matrix must contain exactly three images")
    if {entry["image"] for entry in verify_include} != expected:
        return fail("build-verification matrix does not match image inventory")
    if "linux/amd64,linux/arm64" not in verify_text:
        return fail("build-verification platforms are missing")
    if "push: false" not in verify_text:
        return fail("build-verification workflow may publish")
    if "docker/login-action" in verify_text:
        return fail("build-verification workflow contains Docker Hub login")
    if "DOCKERHUB_USERNAME" in verify_text or "DOCKERHUB_TOKEN" in verify_text:
        return fail("build-verification workflow references Docker Hub secrets")
    if "pull_request" not in verify_text or "workflow_dispatch" not in verify_text:
        return fail("build-verification triggers are incomplete")

    print("docker-publishing-validation: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
