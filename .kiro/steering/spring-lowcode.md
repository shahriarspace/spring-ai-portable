---
inclusion: always
---

# Spring low-code rules

Read before changing Java. The goal is less code: let Spring, the JDK, and approved libraries do the work. Write only what is domain-specific. Use `design-patterns.md` for structure.

## Generate or use, do not hand-write

| Artifact | Use |
| --- | --- |
| OpenAPI spec | Springdoc from controllers and request records; no hand-maintained YAML |
| DTO/domain/entity mapping | MapStruct `@Mapper` interfaces; no field-by-field mapper classes |
| Queries | Spring Data JPA derived queries and record projections; `JdbcClient` only for SQL JPA cannot express, with a reason |
| Schema | Flyway SQL migrations; never `ddl-auto` |
| Configuration metadata | `@ConfigurationProperties` records; `spring-boot-configuration-processor` emits metadata |
| Loggers, constructors, accessors | Lombok `@Slf4j`, `@RequiredArgsConstructor`, `@Getter` within the `AGENTS.md` limits |
| Errors | One `@RestControllerAdvice` returning `ProblemDetail` with a stable `code`; no internals in `detail` |
| HTTP calls | `RestClient` or a declarative `@HttpExchange` interface; always set connect and read timeouts |

## Before writing

1. Read `pom.xml` and the nearest existing code. Match the pinned Spring Boot/Spring AI version.
2. For every new class or method, find the built-in first. If one fits, write nothing else.
3. Name the library or pattern each new class uses in the plan or commit description, not in code comments.
4. Do not add infrastructure or a dependency outside the approved list without asking.
5. Use Java records for immutable data. Use Lombok only for loggers, constructor injection, and JPA accessors.

## Task to built-in

| Need | Use, do not hand-write |
| --- | --- |
| Configuration | `@ConfigurationProperties` record, `@Validated`, Jakarta constraints; no scattered `@Value` |
| Request validation | `@Valid` on request records; constraints on `@RequestParam`/`@PathVariable` where supported |
| Errors | `ProblemDetail` from one advice; omit exception messages from responses |
| Outgoing HTTP | `RestClient` with connect and read timeouts |
| SQL | Spring Data derived queries/projections; Flyway; `JdbcClient` for justified SQL |
| Mapping | Records plus MapStruct |
| Transactions | `@Transactional` on short use-case methods; no HTTP or AI call inside a transaction |
| Retry/throttle | Bounded retries only for idempotent calls; client timeouts always |
| Caching | `@Cacheable` with size and expiry; cache immutable records, never entities |
| Scheduling/async | `@Scheduled(fixedDelay...)`, `@Async`, virtual threads for blocking I/O where appropriate |
| Observability | Actuator, Micrometer `@Observed`; no hand-built tracing beans; no `printStackTrace` |
| Time | Inject `Clock`; avoid `Instant.now()` in business logic |
| Boilerplate | Records first; Lombok `@Slf4j` and `@RequiredArgsConstructor`; Jakarta Validation before manual checks |
| Tests | Slice tests plus fake AI beans/WireMock, AssertJ, Testcontainers where needed, ArchUnit for rules |

## AI and provider boundary

- Use `ChatClient`, `EmbeddingModel`, `VectorStore`, and `SessionRepository` in application code.
- Inject `ChatClient.Builder` and build a configured client in a small configuration class.
- Keep base URL, API key, chat model, and embedding model in typed configuration or environment variables.
- Never log prompts, full model responses, API keys, or personal data.
- Do not construct a provider SDK client in a controller or service.
- Model behavior is not fully portable. State this in docs and tests.

## Proxy traps

- `@Transactional`, `@Cacheable`, `@Async`, and `@Retryable` work through proxies. They do nothing on self-invocation or on `private` and `final` methods. Put the annotated method on another bean.
- Put `@EnableCaching`, `@EnableAsync`, `@EnableScheduling`, and similar annotations on small dedicated `@Configuration(proxyBeanMethods = false)` classes, not on the `@SpringBootApplication` class, or slice tests may fail to start.
- Records used as `@ConfigurationProperties` or `@RequestBody` validate only with `@Validated` or `@Valid`.

## Reject on sight

Field injection; beans built with `new`; `ApplicationContext.getBean` as a service locator; controllers calling repositories or returning entities; hand-started threads; more than 7 parameters or collaborators; enums stored by ordinal; eager `@ManyToOne`; mutable static state; a record whose generated `toString` prints a secret; a catch-all handler that returns the exception message; secrets in logs or prompts; AI calls inside database transactions.
