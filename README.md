# esp-home-assiastant

A software-first ESP32 voice-assistant project combining the imported Xiaozhi
firmware and voice server with a management dashboard, a simulated ESP32,
mock Home Assistant, mock OpenClaw, and unified request routing.

## Repository layout

- `firmware/` - imported Xiaozhi ESP32 firmware source and build tooling
- `server/` - imported Xiaozhi voice backend, management API, and Vue dashboard
- `docker-compose.yml` - full container stack using public GHCR images
- `.env.example` - environment template; copy to the ignored local `.env`
- `docker/xiaozhi/.config.yaml.example` - voice server LAN endpoint template
- `checkpoints/` - implementation, verification, hardware, and deployment records
- `scripts/codespace-cleanup.sh` - safe local cleanup utility

## Run the full Docker stack

Requirements: Docker Engine and the Docker Compose v2 plugin. The published
GHCR packages must be public (or you must authenticate to GHCR before pulling).

1. Clone the repository and enter its root directory.
2. Create your local environment file:

   ```sh
   cp .env.example .env
   ```

3. Edit `.env`. Replace `MYSQL_ROOT_PASSWORD` and
   `KNIFE4J_PASSWORD` with long, unique values. Never commit `.env`.

4. Create the persistent voice-server configuration directory and copy its
   template:

   ```sh
   mkdir -p docker-data/xiaozhi
   cp docker/xiaozhi/.config.yaml.example docker-data/xiaozhi/.config.yaml
   ```

5. Edit `docker-data/xiaozhi/.config.yaml`. Replace
   `CHANGE_ME_LAN_HOST` in both URLs with the LAN IP address or DNS name of
   the computer running Docker that the ESP32 will be able to reach. Do not
   use `localhost` or `127.0.0.1` for the device-facing URLs.

6. Pull and start the services:

   ```sh
   docker compose pull
   docker compose up -d
   docker compose ps
   ```

The Compose stack contains:

| Service | Purpose | Default host port |
|---|---|---:|
| `dashboard` | Management API and Vue web dashboard | 8002 |
| `voice-server` | ESP32 WebSocket and HTTP/OTA endpoints | 8000, 8003 |
| `mysql` | Persistent management database; schema migrations run on API startup | Internal only |
| `redis` | Management API cache/session dependency | Internal only |

Open the dashboard at `http://localhost:8002`. The ESP32 must use the
device-reachable WebSocket URL configured in `docker-data/xiaozhi/.config.yaml`.
Ports 8000 and 8003 must be reachable from the device on the LAN. Do not expose
these services directly to the public internet without a separately configured
TLS reverse proxy, authentication, and firewall policy.

MySQL and Redis data are stored in named Docker volumes. The voice server's
`voice_models` volume is mounted only at `models/SenseVoiceSmall` to retain the
default ASR model cache without hiding the Silero VAD asset baked into the
image. On first startup after this Compose change, the voice server moves
non-conflicting files from the old nested `SenseVoiceSmall/SenseVoiceSmall`
layout into the new mount root; existing files are never overwritten.
Conflicting legacy files remain untouched in the nested directory. Other
custom model directories in the old volume are retained but are not exposed
at their former `models/<name>` paths by this scoped mount; back them up and
provide an explicit mount/configuration for any such custom provider.

For deployments not using this repository checkout, after a corrected image
tag is available, update the standalone Compose file to use the same scoped
mount and use a voice-server image that includes the pinned Silero asset. Pull
and recreate only that service:

```sh
docker compose pull voice-server
docker compose up -d --force-recreate voice-server
docker compose logs --tail=100 voice-server
```

Do not run `docker compose down -v`: the existing named `voice_models` volume
is retained and must not be deleted. Keep a backup before manually moving any
legacy files that conflict with the image's `SenseVoiceSmall` metadata.

The default LLM is `ChatGLMLLM` (OpenAI-compatible, `glm-4-flash`, at
`https://open.bigmodel.cn/api/paas/v4/`). Its placeholder API key causes the
startup warning and prevents actual inference; the key is not required to
initialize the server. Configure a real provider in the mounted
`docker-data/xiaozhi/.config.yaml`, for example by overriding
`LLM.ChatGLMLLM.api_key` (and, if needed, `url` and `model_name`). The
configuration loader reads YAML and does not expand environment variables
inside provider settings, so keep credentials in this private mounted file
(restrict host permissions, e.g. `chmod 600`). Do not put keys in the Compose
file or commit them. An OpenAI-compatible provider can be selected by setting
`selected_module.LLM` to a provider whose `type` is `openai`, with `api_key`,
`url`/`base_url`, and `model_name` configured.

The default local FunASR/SenseVoice ASR weights are not included in the source
tree or this change; the provider may fetch them through its configured model
hub. A VAD image smoke test does not validate ASR, LLM, TTS, or speech
recognition. Ensure the container can access the configured model source if
using local ASR.

To stop the stack without deleting data, run `docker compose down`. Do not use
`docker compose down -v` unless you intentionally want to delete persistent
volumes.

### Optional firmware build job

The firmware-builder is an optional one-shot service and is not started with
the normal stack. Only use it after confirming the exact board directory,
board name, language, and wake word against the upstream firmware catalogue.
Set `FIRMWARE_BOARD_DIR`, `FIRMWARE_BOARD_NAME`, `FIRMWARE_LANGUAGE`, and
`FIRMWARE_WAKE_WORD` in your local `.env`, then run:

```sh
docker compose --profile firmware-build run --rm firmware-builder
```

Build artifacts are written to `firmware-output/`. This builds firmware only;
it does not flash or configure a physical ESP32.

## Image registry

The Compose file pulls the published multi-platform images from GitHub
Container Registry:

- `ghcr.io/mr0007oo/esp-home-assistant-server:latest`
- `ghcr.io/mr0007oo/esp-home-assistant-web:latest`
- `ghcr.io/mr0007oo/esp-home-assistant-firmware-builder:latest`

Use `IMAGE_TAG` in `.env` to pin all services to a specific published tag
instead of `latest`.

## Software checks

```sh
python3 scripts/validate-docker-publishing.py
python3 firmware/hardware/check_hardware_preflight.py

cd server/main/manager-api
mvn -B -Dtest=SimulatorServiceTest,MockHomeAssistantProviderTest,HomeAssistantAdapterTest,MockOpenClawProviderTest,OpenClawAdapterTest,UnifiedRequestRouterTest test

cd ../manager-web
npm ci
npm test
npm run build
```

## Current integration and hardware status

Stages 01-05 software work is implemented and recorded. The simulator,
Home Assistant integration, and OpenClaw integration panels currently include
mock providers. They do not prove connectivity to a real Home Assistant or
OpenClaw deployment.

Stage 06 is hardware preparation only. No GPIO assignments are approved, no
firmware is declared flash-ready, and no physical microphone, amplifier,
wiring, Wi-Fi, or audio test has passed.

Physical wiring and flashing require the exact ESP32 board pinout and exact
INMP441 and MAX98357A breakout schematics. The proposed GPIO table in
`checkpoints/STAGE_06_HARDWARE_INTEGRATION_PREPARATION.md` is provisional.
The ESP32 `EN`/`CHIP_PU` pin is the whole-chip reset pin, not a TTS-only
stop control.
