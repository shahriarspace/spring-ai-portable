# Spring AI Portable Sample

Sample application for the **Spring AI for Java Developers** blog series.

Status: Phase 0 baseline and Part 2 sessions verified. The repository contains a small support assistant with Spring Boot `4.2.1`, Spring AI `2.1.1`, Java `21`, a deterministic mock profile, a manual local Ollama path, a container image, a minimal kind deployment, and Spring AI Session API chat endpoints. Later article tasks add RAG, Helm, and supply-chain checks.

## What this repository contains

- One evolving support-assistant sample built with Spring Boot and Spring AI.
- Provider-neutral application code using Spring AI interfaces such as `ChatClient`, `SessionService`, and later `EmbeddingModel` and `VectorStore`.
- Stateful chat with Spring AI Session API (`SessionAdvisors`, JDBC repository, compaction) plus a streaming endpoint.
- Deterministic mock AI tests for CI and local verification.
- A manual local Ollama smoke path.
- A minimal container image and kind manifest using the mock profile.
- Planned for later parts: pgvector-backed RAG, Helm chart, SBOM, and image scanning.

## Verified baseline

- Java `21` LTS
- Spring Boot `4.2.1`
- Spring AI `2.1.1`
- Maven wrapper `3.9.11`
- Mock tests: 10 passed
- Manual Ollama smoke, Docker build, and kind deployment: see `docs/verification/phase-0.md`
- Part 2 session tests and packaged mock smoke: see `docs/verification/part-2-sessions.md`

## Run locally

All commands below need JDK 21. On Windows, make sure `JAVA_HOME` and `PATH` point to JDK 21, or set them for the current shell.

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

Run the mock profile without any AI service:

```powershell
java -jar target\spring-ai-portable-0.1.0-SNAPSHOT.jar --spring.profiles.active=mock
```

The mock profile disables Spring AI OpenAI auto-configuration and supplies a fake `ChatModel`. Tests and Kubernetes use this profile.

## Environment contract

The default profile reads process environment variables. The application does not load `.env` files automatically.

```text
AI_BASE_URL=http://localhost:11434/v1
AI_API_KEY=ollama
AI_CHAT_MODEL=qwen3.5:4b
AI_EMBEDDING_MODEL=bge-m3
```

These are local Ollama examples for manual smoke testing. Spring Boot maps them to `ai.base-url`, `ai.api-key`, `ai.chat-model`, and `ai.embedding-model`, then maps those to the OpenAI-compatible Spring AI properties. Never commit real credentials.

Start the default profile with the variables set in the shell, then check the manual Ollama path:

```powershell
$env:AI_BASE_URL = "http://localhost:11434/v1"
$env:AI_API_KEY = "ollama"
$env:AI_CHAT_MODEL = "qwen3.5:4b"
$env:AI_EMBEDDING_MODEL = "bge-m3"
java -jar target\spring-ai-portable-0.1.0-SNAPSHOT.jar
```

Example request:

```powershell
curl.exe -sS -X POST http://localhost:8080/api/support/answer `
  -H "Content-Type: application/json" `
  -d '{"question":"How do I reset my password?"}'
```

Stateful chat keeps history in a Spring AI session. The sample uses embedded H2 with the JDBC session repository:

```powershell
curl.exe -sS -X POST http://localhost:8080/api/support/conversations/demo-1/messages `
  -H "Content-Type: application/json" `
  -d '{"question":"My invoice shows the wrong plan."}'

curl.exe -sS -X POST http://localhost:8080/api/support/conversations/demo-1/messages `
  -H "Content-Type: application/json" `
  -d '{"question":"Can you repeat that?"}'

curl.exe -sS -N -X POST http://localhost:8080/api/support/conversations/demo-1/messages/stream `
  -H "Content-Type: application/json" `
  -H "Accept: text/event-stream" `
  -d '{"question":"Stream one reply."}'
```

The conversation ID is required in the path. The same ID continues a conversation; a different ID starts an isolated history. The sample keeps the last two turns in the active view after four turns or 500 estimated tokens, while the append-only session log keeps all events. Replace embedded H2 with a shared JDBC database before running multiple replicas.

Health endpoints: `/actuator/health`, `/actuator/health/readiness`, and `/actuator/health/liveness`.

## Container and kind

Build the jar first with `.\mvnw.cmd package`. The current Dockerfile copies the packaged jar; it does not run Maven inside Docker.

From WSL Ubuntu:

```bash
docker build -t spring-ai-portable:local /mnt/c/workspaces/spring-ai-portable
kind create cluster --name spring-ai-portable --wait 180s
kind load docker-image spring-ai-portable:local --name spring-ai-portable
kubectl --context kind-spring-ai-portable apply -f /mnt/c/workspaces/spring-ai-portable/deploy/kind/app.yaml
kubectl --context kind-spring-ai-portable rollout status deployment/spring-ai-portable --timeout=180s
kubectl --context kind-spring-ai-portable port-forward svc/spring-ai-portable 18080:8080
```

The kind manifest sets `SPRING_PROFILES_ACTIVE=mock`. It does not route pods to Ollama on the Windows host. Delete the cluster with `kind delete cluster --name spring-ai-portable`.

## Low-code rules

Read `AGENTS.md`, `.kiro/steering/spring-lowcode.md`, and `.kiro/steering/design-patterns.md` before changing Java.

Short version:

- Use JDK records, Spring Boot features, and approved libraries before writing helpers.
- Use Lombok `@Slf4j` and `@RequiredArgsConstructor`; no `@Data`, `@Setter`, `@SneakyThrows`, or Lombok `@Value`.
- Map with MapStruct; validate with Jakarta Validation; use typed `@ConfigurationProperties`.
- Keep provider SDK types out of application code.
- No speculative abstractions, duplicate services, or generic `Utils`/`Helper` dumping grounds.
- No completion claim without compile/test evidence.

## Attribution

Inspired by Microsoft's MIT-licensed [Spring-AI-for-Beginners](https://github.com/microsoft/Spring-AI-for-Beginners) curriculum, pinned at commit `26dfb7623f0ec19d96869bae923f40152aac0016`. This repository contains original code, prose, and diagrams; it does not copy upstream prose, screenshots, presentation files, or branding. See `NOTICE.md`.
