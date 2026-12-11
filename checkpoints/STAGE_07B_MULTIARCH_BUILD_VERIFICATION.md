# Stage 07B - GitHub Multi-Architecture Build Verification

## Status

**LOCAL WORKFLOW VALIDATION PASSED**

GitHub-hosted execution has not been performed. This checkpoint does not claim
that an ARM64 application image has passed GitHub or published a manifest.

## Build-Verification Workflow

Created:

- `.github/workflows/docker-build-verify.yml`

Triggers:

- `workflow_dispatch`
- `pull_request` targeting `main`

The workflow is build-only:

- no Docker Hub login
- `push: false`
- no Docker Hub tags
- no deployment
- no publishing credentials

It uses three parallel matrix entries:

1. Voice server
2. Management API and web
3. Firmware builder

Target platforms:

- `linux/amd64`
- `linux/arm64`

## Publishing Workflow Consistency

The existing `.github/workflows/docker-publish.yml` was re-read.

Confirmed:

- Docker Hub username normalization uses lowercase conversion
- Docker Hub credentials are only read in the publish path
- Release tags and explicit manual publish authorization are the publish gates
- Ordinary pull requests do not publish
- QEMU, Buildx, and `build-push-action` are configured
- Published tags include immutable version/SHA tags and optional latest

Verified action tags:

- `actions/checkout@v4.2.2`
- `docker/setup-qemu-action@v3.7.0`
- `docker/setup-buildx-action@v3.11.1`
- `docker/login-action@v3.5.0`
- `docker/build-push-action@v7.4.0`

## Architecture Evidence

The following base manifests provide amd64 and arm64 support evidence:

- Voice server base: amd64 and arm64
- Maven 3.9.4 Temurin 21: amd64 and arm64
- Liberica JRE 21 glibc: amd64 and arm64
- ESP-IDF release-v6.1: amd64 and arm64
- Node 18: amd64 and arm64 (including arm/v7 entries, but not required)

This proves base-image architecture availability only. It does not prove each
application image completed native builds or runtime tests.

Per-image local status:

- Voice server: not locally built beyond failed disk-exhausted attempt
- Management API/web: locally built successfully for amd64
- Firmware builder: not locally built to completion

Per-image GitHub status:

- Not run on GitHub-hosted runners
- No ARM64 application build result has been observed

## Native Dependency and Runtime Review

- Voice server: Python/PyTorch/native dependencies must be available for the
  runner architecture. The upstream server-base base is multi-architecture, but
  the full dependency set, especially PyTorch CUDA/non-CUDA wheels and native
  audio libraries, still requires GitHub ARM64 verification.
- Management API/web: Maven and Temurin 21 plus Node 18 and Liberica runtime
  both have amd64/arm64 base support. Native Java dependencies require no
  separate cross-compile, but runtime smoke tests remain required.
- Firmware builder: Espressif IDF has amd64/arm64 base support. It must build
  on the GitHub runner architecture and then cross-compile the ESP32 firmware
  target. No application behavior is altered merely to force a pass.

## Local Validation

Passed:

- Workflow YAML parsing
- Build-verification workflow matrix validation
- Publishing workflow validator
- Docker Compose config validation
- Dockerfile `docker build --check`
- Cleanup script syntax
- Cleanup script dry-run
- Disk and inode check
- Copilot `events.jsonl` existence
- Running MySQL/Redis containers remain untouched

Local build policy:

- No three-image local build was run
- No Docker Hub login was used
- No image was published
- No services were deployed
- No local MySQL/Redis volume was removed

## Per-Image Findings

### Voice server

- Multi-architecture base evidence: available
- Local actual build: blocked by disk
- GitHub ARM64 build: not run
- Remaining action: run the build-only workflow on GitHub

### Management API and web

- Multi-architecture base evidence: available
- Local amd64 actual build: passed
- GitHub ARM64 build: not run
- Remaining action: run the build-only workflow on GitHub

### Firmware builder

- Multi-architecture base evidence: available
- Local actual build: not completed
- GitHub ARM64 build: not run
- Remaining action: run the build-only workflow on GitHub

## Storage State

- `df -h`: 15 GiB available
- `df -i`: 16% inodes used
- Temporary clones removed
- Docker BuildKit cache pruned
- Copilot session state and `events.jsonl` preserved
- MySQL/Redis containers and volume preserved

## Final Verdicts

- **Local workflow validation:** PASS
- **GitHub-hosted build verification:** NOT RUN
- **Docker Hub publishing readiness:** NOT YET - GitHub ARM64 builds and Docker
  Hub secrets/publishing authorization remain required
- **Production deployment readiness:** NO
