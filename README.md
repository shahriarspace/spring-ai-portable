# Spring AI Portable Sample

Sample application for the **Spring AI for Java Developers** blog series.

Status: Phase 0 baseline, Part 2 sessions, and Part 3 RAG verified. The repository contains a small support assistant with Spring Boot `4.2.1`, Spring AI `2.1.1`, Java `21`, a deterministic mock profile, a manual local Ollama path, a container image, a minimal kind deployment, Spring AI Session API chat endpoints, and pgvector-backed RAG endpoints. Later article tasks add Helm and supply-chain checks.

## What this repository contains

- One evolving support-assistant sample built with Spring Boot and Spring AI.
- Provider-neutral application code using Spring AI interfaces such as `ChatClient`, `SessionService`, and later `EmbeddingModel` and `VectorStore`.
- Stateful chat with Spring AI Session API (`SessionAdvisors`, JDBC repository, compaction) plus a streaming endpoint.
- RAG with `VectorStore`: Markdown and plain-text ingestion, deterministic chunk ids, idempotent reindex, embedding-model lock, topK/threshold/source filter retrieval, citations, and a fixed no-context reply.
- Deterministic mock AI tests for CI and local verification (H2, `SimpleVectorStore`, hashing embeddings, fake `ChatModel`).
- A manual local Ollama smoke path with PostgreSQL/pgvector.
- A minimal container image and kind manifest using the mock profile.
- Planned for later parts: Helm chart, SBOM, and image scanning.

## Verified baseline

- Java `21` LTS
- Spring Boot `4.2.1`
- Spring AI `2.1.1`
- Maven wrapper `3.9.11`
- Mock tests: 17 passed
- Manual Ollama smoke, Docker build, and kind deployment: see `docs/verification/phase-0.md`
- Part 2 session tests and packaged mock smoke: see `docs/verification/part-2-sessions.md`
- Part 3 RAG tests, pgvector setup, and local Ollama smoke: see `docs/verification/part-3-rag.md`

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

The mock profile disables Spring AI OpenAI and pgvector auto-configuration, uses H2 for sessions and `RAG_SOURCE`/`RAG_INDEX_LOCK`, and supplies a fake `ChatModel`, `SimpleVectorStore`, and deterministic hashing embeddings. Tests and Kubernetes use this profile.

The default profile needs PostgreSQL with the `vector` extension:

```powershell
docker run -d --name spring-ai-pgvector -p 55432:5432 `
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=springai `
  pgvector/pgvector:pg17
```

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:55432/springai"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "postgres"
```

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

Stateful chat keeps history in a Spring AI session. The default profile uses PostgreSQL; the mock profile uses embedded H2 with the same JDBC session repository:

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

The conversation ID is required in the path. The same ID continues a conversation; a different ID starts an isolated history. The sample keeps the last two turns in the active view after four turns or 500 estimated tokens, while the append-only session log keeps all events. Run multiple replicas on a shared JDBC database.

RAG indexes `src/main/resources/rag/corpus/*.md` and `*.txt`. Reindex and ask with the default profile plus PostgreSQL/pgvector and Ollama:

```powershell
curl.exe -sS -X POST "http://localhost:8080/api/rag/reindex?force=true"

curl.exe -sS -X POST http://localhost:8080/api/rag/answer `
  -H "Content-Type: application/json" `
  -d '{"question":"How many API requests per minute are allowed?","source":"api-rate-limits.txt"}'
```

Reindex is idempotent for unchanged content. A different `AI_EMBEDDING_MODEL` or dimension set returns HTTP 409 unless you call `?force=true`, which removes known source chunks and rebuilds the index. The answer response includes citations; an empty retrieval returns a fixed no-context reply without calling the chat model. Citations show provenance, not truth; RAG does not prevent hallucination.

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

The kind manifest sets `SPRING_PROFILES_ACTIVE=mock`. It uses H2 and in-memory vectors, does not route pods to Ollama or PostgreSQL on the host, and does not persist sessions or vectors. Delete the cluster with `kind delete cluster --name spring-ai-portable`.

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
