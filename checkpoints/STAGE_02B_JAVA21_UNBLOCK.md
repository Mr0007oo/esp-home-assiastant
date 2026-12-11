# Stage 02B - Java 21 Backend Environment Unblock

## Environment

- Operating system: Ubuntu 24.04.5 LTS
- Package-manager JDK installation was blocked by apt directory permissions.
- JDK 25 remains installed.
- JDK 21 Temurin `21.0.13.1+2` was downloaded outside the repository into
  session-state storage:
  `/home/codespace/.copilot/session-state/c4ad415f-c1ca-418c-8601-cbe6c4800d21/jdk21`
- Maven 3.10.0 used JDK 21 after setting `JAVA_HOME` and `PATH`.
- Maven reported Java `21.0.13.1`.
- No project Java/toolchain configuration was changed.

## Java Tests

Command:

```sh
mvn -B -Dtest=SimulatorServiceTest test
```

Result: **PASS**

- Tests run: 5
- Failures: 0
- Errors: 0
- Skipped: 0

The management API now compiles under JDK 21.

## Full Java Suite

The existing `mvn -B -q test` suite was attempted.

- The simulator suite passed.
- Most reported unit suites passed.
- The suite exited nonzero because
  `SharedMcpCatalogServiceTest.unauthorizedRoleCannotProbeAConfiguredService`
  encountered a null `SpringContextUtils.applicationContext`.
- This is a separate existing test-context issue, not a simulator failure.

## Runtime Dependencies

The management API development configuration requires:

- `spring.datasource.druid.url`
- `spring.datasource.druid.username`
- `spring.datasource.druid.password`
- `spring.data.redis.host`
- `spring.data.redis.port`
- Optional `spring.data.redis.password`
- Docker Compose environment variable `MYSQL_PASSWORD`

Exact credential values were not printed.

Environment presence check:

- `MYSQL_PASSWORD`: not set
- `KNIFE4J_PASSWORD`: not set
- `SPRING_DATASOURCE_DRUID_PASSWORD`: not set
- `SPRING_DATA_REDIS_PASSWORD`: not set

No MySQL or Redis containers were running. The Docker daemon is available,
but no credentials were invented or committed, so Docker Compose dependencies
and the management API were not started.

## API and Dashboard Lifecycle Status

- Management API startup: **BLOCKED** by missing database/Redis runtime and
  existing credential configuration.
- Dashboard-to-backend lifecycle: **NOT TESTED** because port 8002 and the
  management API were unavailable.
- The Stage 02 complete lifecycle remains **BLOCKED** and cannot be accepted
  based only on unit tests or a dashboard build.

## Files Changed

- No project source or Java toolchain files changed for JDK setup.
- Added this checkpoint document.
- Maven `target/` output will be cleaned after verification.
