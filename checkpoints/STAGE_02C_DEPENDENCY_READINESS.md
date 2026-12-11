# Stage 02C - Management API Dependency Readiness

## Dependency Table

| Service | Required version | Host | Port | Database/schema | Environment variables | Password |
|---|---|---|---|---|---|---|
| MySQL | Compose currently uses `mysql:latest`; no pinned local version | Development: `127.0.0.1` | `3306` | `xiaozhi_esp32_server` | `MYSQL_PASSWORD`; Compose also uses `SPRING_DATASOURCE_DRUID_PASSWORD`, `SPRING_DATASOURCE_DRUID_USERNAME`, `SPRING_DATASOURCE_DRUID_URL` | Required |
| Redis | Compose specifies Redis `8.0` | Development: `127.0.0.1` | `6379` | Redis database `0` | `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`, optional `SPRING_DATA_REDIS_PASSWORD` | Optional in existing configuration |
| Management API | Java 21 / Spring Boot 3.4.3 | `127.0.0.1` | `8002` | Uses MySQL and Redis | `MYSQL_PASSWORD`, optional `KNIFE4J_PASSWORD` | MySQL password required |

The Java application also uses the following development properties:

- `spring.datasource.druid.url`
- `spring.datasource.druid.username`
- `spring.datasource.druid.password`
- `spring.data.redis.host`
- `spring.data.redis.port`
- `spring.data.redis.password`

Compose variable names are:

- `MYSQL_PASSWORD`
- `SPRING_DATASOURCE_DRUID_PASSWORD`
- `SPRING_DATASOURCE_DRUID_USERNAME`
- `SPRING_DATASOURCE_DRUID_URL`
- `SPRING_DATA_REDIS_HOST`
- `SPRING_DATA_REDIS_PORT`
- `SPRING_DATA_REDIS_PASSWORD`
- Optional `KNIFE4J_PASSWORD`
- Optional `XIAOZHI_SHARED_MCP_BASE_URL`

No credential values are recorded here.

## Initialization

- Liquibase dependency: `liquibase-core 4.20.0`
- Master changelog:
  `server/main/manager-api/src/main/resources/db/changelog/db.changelog-master.yaml`
- SQL migration files: 114
- The application migration chain is driven by the normal Spring/Liquibase startup.
- Compose creates the `xiaozhi_esp32_server` schema using `MYSQL_DATABASE`.
- The MySQL container volume is only needed for persisted local state.
- Redis database `0` requires no schema initialization.

## Infrastructure Readiness

- Docker daemon: available.
- Docker Compose: available.
- Running MySQL/Redis/API containers: none.
- No `.devcontainer/devcontainer.json` or service-container definition exists.
- The existing `docker-compose_all.yml` can reuse MySQL, Redis, and the combined
  management API/voice-server stack, but it requires `MYSQL_PASSWORD`.
- The compose database is declared with `expose: 3306`, not a public port
  mapping.
- Redis is declared with `expose: 6379`, not a public port mapping.
- The local management API can alternatively run outside Compose against
  loopback MySQL and Redis.

## Least-Invasive Solution

The safest next setup is a temporary local MySQL and Redis pair:

- Use the existing MySQL image definition and Redis `8.0` settings.
- Bind only loopback ports if temporary containers are used.
- Supply `MYSQL_PASSWORD` through the shell or Codespaces secret.
- Do not add a `.env` file or write the password into source or Compose files.
- Start Redis without a password unless an explicit development secret is supplied.
- Let Liquibase create and migrate the MySQL schema.
- Run the management API with JDK 21.

Do not expose MySQL or Redis publicly.

## Full-Suite Test Error

The exact reproducible error is in
`SharedMcpCatalogServiceTest.unauthorizedRoleCannotProbeAConfiguredService`.

The test mocks `AgentService` and calls
`AgentMcpAccessPointController.getSharedMcpCatalog(...)` directly. It deliberately
causes `checkAgentPermission(...)` to return false. The controller then calls:

`new Result<List<String>>().error(ErrorCode.MCP_ACCESS_POINT_TOOLS_LIST_NO_PERMISSION)`

`Result.error(int)` calls `MessageUtils.getMessage(...)`. `MessageUtils` lazily
requests `"messageSource"` from `SpringContextUtils.applicationContext`. This test
does not start a Spring context, so `SpringContextUtils.applicationContext` is
null, and `SpringContextUtils.getBean("messageSource")` throws
`NullPointerException`.

This is evidenced by the reproduced stack trace and is not a database, Redis,
or simulator failure. It is a test-context isolation problem: the test bypasses
Spring but exercises code that depends on the static Spring context.

## Stage 02 Status

- JDK 21: ready.
- Simulator tests: pass 5/5.
- Management API: not started.
- MySQL: unavailable.
- Redis: unavailable.
- Codespaces service-container configuration: absent.
- Complete dashboard/backend lifecycle: blocked.

The smallest next action is to provide `MYSQL_PASSWORD` through a local shell
environment or a Codespaces secret, then start only the temporary MySQL and
Redis dependencies and run the management API with JDK 21. No password needs to
be sent in chat or committed to the repository.
