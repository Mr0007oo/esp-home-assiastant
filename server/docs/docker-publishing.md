# Docker images and publishing

## Application images

The GitHub Actions matrix publishes three application/tool images:

| Docker Hub image suffix | Dockerfile | Build context | Platforms |
|---|---|---|---|
| `esp-home-assistant-server` | `server/Dockerfile-server` | `server/` | `linux/amd64`, `linux/arm64` |
| `esp-home-assistant-web` | `server/Dockerfile-web` | `server/` | `linux/amd64`, `linux/arm64` |
| `esp-home-assistant-firmware-builder` | `firmware/docker/firmware-builder/Dockerfile` | `firmware/` | `linux/amd64`, `linux/arm64` |

The namespace is normalized from `DOCKERHUB_USERNAME`:

```sh
namespace="$(printf '%s' "$DOCKERHUB_USERNAME" | tr '[:upper:]' '[:lower:]')"
```

Example: `<dockerhub-username>/esp-home-assistant-web`.

## Not published as application images

`server/Dockerfile-server-base` is a reusable upstream/Python base build. It is
not a standalone deployed application and is not published by the current
workflow. The voice-server application continues to use the verified upstream
`server-base` image until a separately versioned base is intentionally adopted.

MySQL and Redis are runtime dependencies, not application images in this
repository. They are not published by the project workflow.

## Workflow behavior

Workflow: `.github/workflows/docker-publish.yml`

- A push to `main` builds both architectures but does not publish.
- A push of a `v*.*.*` tag publishes immutable version tags and `latest`.
- Manual `workflow_dispatch` can publish or build-only.
- Manual publishing accepts an optional immutable version tag.
- Manual publishing can optionally publish `latest`.
- Pull requests do not trigger publication.

The workflow uses Docker Buildx, QEMU, GitHub Actions cache, Docker Hub login,
and one parallel matrix job per image.

## Required GitHub secrets

Configure these repository secrets before publishing:

- `DOCKERHUB_USERNAME`
- `DOCKERHUB_TOKEN`

`DOCKERHUB_TOKEN` must be a Docker Hub access token or supported credential.
Never place credentials in source, workflow YAML, logs, or commit history.

The workflow fails clearly before login if either publish secret is missing.
It never prints secret values.

The existing Compose file can use published images through environment
variables:

```sh
XIAOZHI_SERVER_IMAGE=<namespace>/esp-home-assistant-server:<tag>
XIAOZHI_WEB_IMAGE=<namespace>/esp-home-assistant-web:<tag>
```

## Runtime requirements

### Voice server

Exposes ports:

- `8000/tcp`: WebSocket
- `8003/tcp`: OTA/HTTP/vision services

Runtime state:

- `data/` for runtime configuration and persistence
- model files mounted as required
- external MySQL/Redis are not required by every voice-server mode but may be
  required for management-api integration

### Management API and web

Exposes port:

- `8002/tcp`: Nginx and API gateway

Required environment variables:

- `SPRING_DATASOURCE_DRUID_URL`
- `SPRING_DATASOURCE_DRUID_USERNAME`
- `SPRING_DATASOURCE_DRUID_PASSWORD`
- `SPRING_DATA_REDIS_HOST`
- `SPRING_DATA_REDIS_PORT`
- Optional `SPRING_DATA_REDIS_PASSWORD`
- Optional `KNIFE4J_PASSWORD`

Persistent volumes:

- `/uploadfile`
- Managed database storage outside the application container

Health behavior:

- Nginx serves the dashboard on port 8002.
- The container includes a Docker health check for `/xiaozhi/ota/`.
- MySQL and Redis health must be established by an orchestrator or Compose.

### Firmware builder

Exposes no application port.

Required inputs:

- Board/build selection through the existing entrypoint
- Optional firmware source revision metadata
- ESP-IDF base image matching the upstream builder

It is a build utility, not a runtime production service.
