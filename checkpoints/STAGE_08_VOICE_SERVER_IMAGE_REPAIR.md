# Stage 08 - Voice Server Image Repair

## Status

**LOCAL IMPLEMENTATION AND AMD64 IMAGE VALIDATION PASSED.**

No image was pushed or published, no GitHub Actions workflow was triggered, and
no deployment or hardware test was performed. The GHCR image currently
published to users is unchanged until a future authorized release.

## Root Cause

The configured provider in `server/main/xiaozhi-server/config.yaml` selects
`SileroVAD` with `model_dir: models/snakers4_silero-vad`. The implementation in
`core/providers/vad/silero.py` loads:

`models/snakers4_silero-vad/src/silero_vad/data/silero_vad.onnx`

The repository and resulting image contained the Silero Python implementation
but not this ONNX asset. The voice-server Dockerfile copied the application
tree without obtaining the model. In addition, the root Compose file mounted
the entire `voice_models` volume at `/opt/xiaozhi-esp32-server/models`,
obscuring any model files shipped in that image directory.

## Model Provenance and Compatibility

- Upstream: `snakers4/silero-vad`, release tag `v6.2.3`
- Immutable commit resolved from the tag:
  `5cd7945676eb32225748052e2e6a0580e4686a08`
- Source URL:
  `https://raw.githubusercontent.com/snakers4/silero-vad/5cd7945676eb32225748052e2e6a0580e4686a08/src/silero_vad/data/silero_vad.onnx`
- SHA-256:
  `1a153a22f4509e292a94e67d6f9b85e8deb25b4988682b7e174c65279d8788e3`
- Model selected by the bundled loader: `silero_vad.onnx`, the default
  opset-16 ONNX model (`hubconf.py` defaults to opset 16 and accepts opsets 15
  and 16).
- Redistribution: upstream MIT license, copyright Silero Team. The upstream
  license notice is included at
  `server/main/xiaozhi-server/models/snakers4_silero-vad/LICENSE`.

The build downloads from the immutable commit, rejects an empty response or
checksum mismatch, verifies the final on-disk checksum, checks the ONNX input
names expected by the provider, loads the model through the installed ONNX
Runtime, initializes the actual `VADProvider`, and runs a 512-sample 16 kHz
PCM inference.

## Changes

- `server/Dockerfile-server`
  - Runs the pinned model installer and smoke validator during image build.
  - A missing, empty, changed, unloadable, or incompatible model fails the
    build. The model is not downloaded at container start.
- `server/main/xiaozhi-server/scripts/verify_silero_vad_image.py`
  - Downloads/verifies the model and validates the real VAD provider.
  - Runs the application startup path with only VAD selected and checks that
    both WebSocket and HTTP listeners open. No LLM/ASR provider or external
    inference API is called.
- `server/main/xiaozhi-server/models/snakers4_silero-vad/LICENSE`
  - Preserves upstream MIT attribution in the image.
- `docker-compose.yml`
  - Keeps the existing `voice_models` named volume but scopes its mount to
    `models/SenseVoiceSmall`, the default ASR model cache. It no longer masks
    the image's `models/snakers4_silero-vad` directory.
  - Runs a no-overwrite migration helper before application startup.
- `server/main/xiaozhi-server/scripts/migrate_voice_models.py`
  - Moves non-conflicting files from the legacy nested
    `SenseVoiceSmall/SenseVoiceSmall` layout using same-volume renames.
  - Existing conflicting files are left untouched in the legacy nested
    directory.
- `server/main/xiaozhi-server/tests/test_docker_model_layout.py`
  - Checks the scoped Compose volume and safe migration behavior.
- `README.md`
  - Documents the scoped mount, upgrade/recreate steps, provider configuration,
    and model limitations.

### Existing-volume and deployment migration

The named `voice_models` volume is retained; the change does not remove it or
require `docker compose down -v`. The Compose startup helper moves the default
ASR model files from the old nested location only when their destination does
not already exist. Conflicting files remain preserved. Other custom model
directories in the old volume remain stored, but are no longer available at
their former `models/<name>` paths through this scoped mount; back them up and
provide an explicit mount/configuration if a custom provider uses them.

For a standalone deployment, the operator must update that deployment's
Compose file to use the scoped mount and, only after an authorized corrected
image is published, pull and recreate the voice-server service. The hosting
machine was not accessed or changed.

## Validation Results

### Silero model and voice startup

- Local image build:
  `docker build -f server/Dockerfile-server -t esp-home-assistant-server:vad-verification server`
  — **PASS**, native `linux/amd64`.
- Image size/platform inspected: `linux/amd64`, approximately 10.8 GB.
- Required file exists in the built image at the configured path — **PASS**.
- SHA-256 in the built image matches the pinned value — **PASS**.
- ONNX Runtime session/provider initialization — **PASS**.
- Input signature (`input`, `state`, `sr`) and 16 kHz PCM inference — **PASS**.
- VAD-only `app.py` startup opened both WebSocket and HTTP listeners — **PASS**.
- No real ASR, LLM, TTS, speech recognition, Home Assistant, OpenClaw, ESP32,
  microphone, or speaker functionality was exercised.

### Software and configuration checks

- Python `compileall` over the voice-server application/tests — **PASS**.
- Voice-server Python suite in the final built image:
  **383 passed, 6 skipped, 1 deselected**. The Edge TTS network test was
  deselected as in the repository CI workflow; skipped tests include tests
  that require setup-time configuration, workspace Compose files, or live LLM
  credentials.
- Focused Compose/model migration pytest tests — **2 passed**.
- Dockerfile `docker build --check` — **PASS**.
- `docker compose config --quiet` — **PASS**.
- Compose publishing/build workflow validator
  (`scripts/validate-docker-publishing.py`) — **PASS**.
- Java focused tests under the project's Java 21 toolchain —
  **28 passed, 0 failures**. A first attempt under the Codespace default Java
  25 failed in the compiler; rerunning with Java 21 passed.
- Frontend contract tests — **10 test files passed**.
- Frontend unit tests — **84 passed**.
- Frontend production build — **PASS**, with 68 existing compiler warnings.
  The manager-web checkout has no `package-lock.json`; dependencies were
  installed using `npm install --package-lock=false` without changing
  manifests.

The existing multi-platform build workflow was validated, but no
GitHub-hosted or ARM64 application build was run. The Java checks above are
focused mock/unit tests; live MySQL/Redis service integration was not run.

## Provider Configuration and Remaining Startup Dependencies

- The default selected LLM is `ChatGLMLLM`, an OpenAI-compatible provider using
  `glm-4-flash` at `https://open.bigmodel.cn/api/paas/v4/`.
- The default `api_key` is a placeholder. The provider logs a missing-key
  message but can construct the client with that non-empty placeholder; actual
  inference requires a valid key. No API call was made.
- Configure credentials in the mounted private
  `docker-data/xiaozhi/.config.yaml` by overriding
  `LLM.ChatGLMLLM.api_key` and, as appropriate, its `url`/`model_name`. Other
  providers with `type: openai` can be selected with their API key, URL/base
  URL, and model name. The YAML loader does not expand environment-variable
  placeholders inside provider settings; the documented mounted config is the
  supported approach in this Compose setup. Restrict its host permissions and
  never commit secrets.
- The default local FunASR/SenseVoice weights (notably the model weights under
  `models/SenseVoiceSmall`) are not present in the tracked model directory or
  supplied by this change. `FunASR` is configured to resolve that model via
  its model hub; cold/offline startup or ASR initialization may therefore
  require model-hub access/cache. The VAD-only startup check deliberately does
  not claim that ASR model is available.

## Limitations and Release Gate

- The local image build and runtime smoke test cover `linux/amd64` only.
- Actual ARM64 builds, a full default-provider startup with real ASR model
  weights, provider inference, database/Redis service integration, and real
  external integrations remain untested.
- The new image is local only. Do not deploy it or assume the published GHCR
  image is repaired until a future explicitly authorized publication.
