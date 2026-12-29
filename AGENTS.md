# Spring AI Portable Sample Repository Instructions

## Mission

Build a small, readable Spring Boot + Spring AI sample for the blog series. Optimize for clarity, correctness, security, and low code volume. Do not maximize generated code.

## Required workflow

1. Read this file, `.kiro/steering/spring-lowcode.md`, `.kiro/steering/design-patterns.md`, and the nearest package README before editing.
2. Inspect existing code and tests first. Check what the JDK, Spring Boot, and approved libraries already provide before writing a helper or new class.
3. For changes spanning more than one package or article part, write a short plan in `docs/plans/`.
4. Make the smallest coherent change that completes a vertical slice.
5. Run `./mvnw test` (or `mvnw.cmd test` on Windows) before claiming completion. Run `./mvnw verify` when integration checks exist.
6. Update README, configuration examples, migrations, and Helm values when affected.
7. Never commit `.env`, API keys, tokens, account IDs, customer data, or generated secrets.
8. Commit completed work with a Conventional Commit message. Stage specific files, not `git add .`. Do not push or amend unless asked.
9. Report commands executed, tests passed, commit SHA, assumptions, and remaining risks briefly.
10. Search before reading. Read logs by marker only. Use short reports.

## Architecture rules

- Keep provider-neutral application code behind Spring AI interfaces: `ChatClient`, `EmbeddingModel`, `VectorStore`, `SessionRepository`.
- Keep provider-specific configuration and SDK usage in a small adapter/configuration boundary. No provider SDK types in controllers, application services, or domain records.
- Organize packages by capability, not global `controller`/`service`/`repository`/`dto`/`util` dumping grounds.
- Controllers call application use cases, never repositories directly.
- Use records for immutable commands, queries, DTOs, and events.
- Use sealed types and exhaustive switches for closed result/state families.
- Constructor injection only. No field injection.
- Use typed `@ConfigurationProperties`; no scattered `@Value`.
- Do not use `Map<String, Object>` for commands, events, or public API bodies.
- Never expose secrets to prompts, logs, traces, responses, or frontend code.
- Default tests use mocks or fake AI beans. Live Ollama or remote calls are manual smoke tests only.
- Kubernetes defaults stay cloud-neutral: no cloud load-balancer annotations, no provider identity CRDs, no committed secrets.
- Do not add a new infrastructure product, broker, cache, or multi-agent framework without a recorded reason.

## Use existing libraries, write less code

Before writing a helper, mapper, validator, logger, retry, cache, HTTP/JSON call, or accessor, use the first option that works:

1. JDK: records, `Objects`, `Optional`, streams, `java.time`, `HexFormat`, `MessageDigest`, `Normalizer`.
2. Spring Boot/Framework/Data/Security: auto-configuration, `@ConfigurationProperties` with Jakarta Validation, `Assert`, `RestClient`, `JdbcClient`, Spring Data repositories, `@Retryable`, `@Cacheable`, `@Scheduled`, `@Observed`, `ProblemDetail`.
3. Approved libraries below.
4. Only then write code, and only the domain-specific part.

Approved libraries:

- **Lombok:** `@Slf4j`, `@RequiredArgsConstructor` on Spring components, `@Getter` and `@NoArgsConstructor(access = PROTECTED)` on JPA entities. Do not use on records or in domain packages. Banned: `@Data`, `@Setter`, `@SneakyThrows`, and Lombok's `@Value`.
- **MapStruct:** mapping between DTOs, domain records, and persistence entities. No hand-written field-by-field mappers.
- **Apache Commons Lang3:** only for what the JDK and Spring do not cover. Domain code may use `Validate`; Spring layers use `Assert`.
- **Jakarta Validation:** request and configuration validation, not manual `if (x == null || x.isBlank()) throw` chains.
- **Jackson and Springdoc:** JSON and OpenAPI generation.
- **Tests:** JUnit, AssertJ, Mockito, Testcontainers, ArchUnit, Awaitility. Use fake AI beans or WireMock for deterministic tests.

Any new dependency needs an MIT, Apache-2.0, or BSD license, a recent release, and a one-line reason in the commit. Prefer versions managed by the Spring Boot or Spring AI BOM.

## AI-slop rejection rules

Reject code with any of these traits:

- speculative abstractions without two concrete uses;
- duplicate DTOs, mappers, or services with no boundary reason;
- hand-written getters, `equals`/`hashCode`/`toString`, loggers, builders, or mappers that records, Lombok, or MapStruct generate;
- hand-rolled string, collection, null-check, date, crypto, retry, cache, validation, or HTTP helpers that exist in the JDK, Spring, or approved libraries;
- the same logic copied into a second place;
- generic `BaseService`, `BaseRepository`, `Manager`, `Helper`, or `Utils` dumping grounds;
- methods or classes named `process`, `handle`, or `execute` without domain meaning;
- broad `catch (Exception)` that hides failure semantics;
- comments that restate code;
- unbounded retries, queues, result sets, prompt context, or concurrency;
- fake tests that only mirror implementation or mock the unit under test;
- disabled security, TLS validation, CSRF, authorization, or migrations for convenience;
- TODOs in production paths without a linked issue and safe failure behavior;
- generated code not formatted, compiled, tested, and reviewed.

## Definition of done

A change is done only when it has applicable tests, observability, failure behavior, local-development support, deployment configuration when relevant, and documentation. No claim of completion without command evidence.
