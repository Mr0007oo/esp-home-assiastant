# Stage 07 - Deployment Readiness and Docker Publishing

## Status Summary

| Readiness category | Status |
|---|---|
| Local software readiness | IMPLEMENTED / partially verified |
| Container build readiness | IMPLEMENTED; amd64/arm64 validation pending full local Buildx results |
| Multi-architecture build readiness | CONFIGURED in workflow; not yet published or inspected |
| Docker Hub publishing readiness | NOT READY - repository secrets and explicit authorization required |
| Production deployment readiness | NOT READY - real credentials, infrastructure, health, and production configuration absent |
| Physical hardware readiness | NOT READY - Stage 06 hardware blockers remain |

## Component Classification

- Software simulator: implemented and locally/browser tested
- Home Assistant mock adapter: implemented and locally/browser tested
- Real Home Assistant integration: mock only; real service untested
- OpenClaw mock adapter and routing: implemented and locally/browser tested
- Real OpenClaw integration: mock only; real gateway untested
- Xiaozhi voice server: implemented upstream source; container build not fully verified end to end
- Management API: implemented and locally started with temporary MySQL/Redis
- Vue dashboard: implemented, built, and browser tested
- ESP32 firmware: upstream source preserved; no hardware-ready board configuration
- Physical audio: hardware-dependent and untested

## Docker Image Inventory

| Image suffix | Dockerfile | Context | Architecture |
|---|---|---|---|
| `esp-home-assistant-server` | `server/Dockerfile-server` | `server/` | amd64 and arm64 |
| `esp-home-assistant-web` | `server/Dockerfile-web` | `server/` | amd64 and arm64 |
| `esp-home-assistant-firmware-builder` | `firmware/docker/firmware-builder/Dockerfile` | `firmware/` | amd64 and arm64 |

The server Dockerfile uses a verified upstream server-base manifest with amd64
and arm64 entries. The management image uses verified amd64/arm64 builder and
runtime base manifests. The ESP-IDF base also has amd64 and arm64 manifests.

Not published as standalone application images:

- `server/Dockerfile-server-base`
- MySQL
- Redis

## Docker Runtime Requirements

### Voice server

- Ports: 8000 (WebSocket), 8003 (OTA/HTTP/vision)
- Runtime data: `data/`
- Model mount: as required by the upstream deployment
- Dependencies: optional local/provider services and management API
- Health check: OTA URL probe

### Management API and web

- Port: 8002
- Persistent `/uploadfile`
- Required environment:
  - `SPRING_DATASOURCE_DRUID_URL`
  - `SPRING_DATASOURCE_DRUID_USERNAME`
  - `SPRING_DATASOURCE_DRUID_PASSWORD`
  - `SPRING_DATA_REDIS_HOST`
  - `SPRING_DATA_REDIS_PORT`
  - optional Redis and Knife4j settings
- Dependencies: MySQL and Redis
- Health check: OTA URL probe plus orchestrator database/Redis health

### Firmware builder

- No network port or runtime deployment
- ESP-IDF build utility
- Hardware is not flashed or deployed by this image

## Publishing Workflow

`.github/workflows/docker-publish.yml`

The workflow:

- Builds the three image matrix entries in parallel
- Configures QEMU and Docker Buildx
- Targets `linux/amd64,linux/arm64`
- Pushes only for release tags or explicit manual publishing
- Publishes immutable version/SHA tags
- Publishes `latest` on release or explicit manual latest selection
- Uses GitHub Actions cache
- Requires `DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`
- Normalizes the Docker Hub namespace to lowercase
- Never executes deployment or destructive operations

The image name and namespace are not hardcoded to an account. Pull requests and
ordinary main pushes build but do not publish.

## Validation Results

- Workflow YAML: parsed successfully
- Dockerfile syntax/check: all three Dockerfiles passed `docker build --check`
- Base architecture manifests:
  - voice server base: amd64 and arm64
  - Maven/Java runtime: amd64 and arm64
  - ESP-IDF base: amd64 and arm64
- Local Docker/Buildx: available
- QEMU/Buildx multi-platform execution: attempted separately only when required
- Docker Hub publication: not attempted and not authorized
- Local actual image builds:
  - Voice server build: BLOCKED locally by disk exhaustion while exporting the
    upstream 3.27 GB base/PyTorch layers
  - Management/web build: passed locally for amd64, including Node build,
    Maven package build, and final image export
  - Firmware builder build: not completed locally
  - Dockerfile `docker build --check`: passed for all three Dockerfiles

The exact voice-server failure was:
`failed to extract layer ... write ... libtorch_cuda.so: no space left on device`.

## Remaining Blockers

1. Docker Hub account and access token not configured.
2. No explicit publishing authorization or release decision.
3. Real Home Assistant credentials/service unverified.
4. Real OpenClaw gateway and credentials unverified.
5. Management API production MySQL/Redis credentials absent.
6. MySQL/Redis production backups, retention, TLS, and health policy absent.
7. Production domains, reverse proxy/TLS, ingress, firewall, and secrets absent.
8. No real container deployment evidence exists.
9. ESP32 hardware/components remain unverified.
10. Complete arm64 runtime tests and real orchestrated startup remain required.

## Final Verdict

- **READY TO BUILD:** PARTIAL - Dockerfile syntax and base architecture
  validation pass; the management image built successfully on amd64, while the
  voice-server build is blocked by disk exhaustion and the firmware image
  remains locally unverified.
- **READY TO PUBLISH:** NOT YET - secrets and explicit authorization remain.
- **READY TO DEPLOY:** NO - infrastructure and real service configuration remain.
- **NOT READY — BLOCKERS REMAIN:** YES for physical hardware and production deployment.

## Continuation Storage and Workflow Repair

### Storage recovery

Before cleanup:

- `df -h`: 15 GiB available
- `df -i`: 16% inodes used
- Docker BuildKit cache: 71.91 MB
- Docker images: 1.26 GB
- Retained containers: MySQL and Redis

Temporary upstream clones and `/tmp/node-compile-cache` were removed. No
Copilot session-state file was removed or truncated. `events.jsonl` remained
present throughout.

`scripts/codespace-cleanup.sh` was created with `--dry-run` and
`--docker-cache`. It preserves Copilot session state, source, checkpoints,
Git metadata, Docker volumes, and running containers. npm and Maven download
caches are not removed automatically.

Cleanup reclaimed 68.75 MiB by reported capacity and pruned 71.91 MB of
Docker BuildKit cache.

### Workflow repair

The complete workflow was re-read and corrected. Verified action references:

- `actions/checkout@v4.2.2`
- `docker/setup-qemu-action@v3.7.0`
- `docker/setup-buildx-action@v3.11.1`
- `docker/login-action@v3.5.0`
- `docker/build-push-action@v7.4.0`

The workflow now has a three-image parallel matrix, amd64/arm64 platforms,
release/manual publish gates, Docker Hub lowercase normalization, and no
publication path for ordinary pull requests or unapproved manual dispatch.

### Architecture evidence

- Voice server base: verified amd64 and arm64 manifests
- Maven, Node, and Liberica runtime bases: verified multi-architecture manifests
- ESP-IDF base: verified amd64 and arm64 manifests
- No ARM64 application image was actually built or published

### Final continuation verdict

- **READY TO BUILD:** PARTIAL - the management image built successfully on
  amd64; the voice and firmware images remain locally unverified
- **READY TO PUBLISH:** NOT YET - Docker Hub secrets and successful ARM64
  application build/manifests remain required
- **READY TO DEPLOY:** NO - real infrastructure and service configuration
  remain unverified
