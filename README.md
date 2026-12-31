# Spring AI Portable Sample

[![CI](https://github.com/shahriarspace/spring-ai-portable/actions/workflows/ci.yml/badge.svg)](https://github.com/shahriarspace/spring-ai-portable/actions/workflows/ci.yml)

One Spring Boot `4.2.1` + Spring AI `2.1.1` support assistant for the **Spring AI for Java Developers** blog series. The same codebase runs with two profiles:

| Profile | What runs | External requirements | Used for |
| --- | --- | --- | --- |
| `mock` | H2, `SimpleVectorStore`, hashing embeddings, `MockChatModel` | None | Tests, CI, local demo, kind smoke |
| `default` | PostgreSQL + pgvector, real OpenAI-compatible chat and embedding models | Database, model endpoint, environment variables | Real provider path |

**`mock` is a deterministic test profile, not a fake demo.** The `default` profile uses the same controllers and services to call a real model endpoint. See the verification evidence and limits below.

## Architecture

[![Architecture diagram: HTTP client, SupportController, SupportAssistant with ChatClient, MockChatModel for tests and kind, and the OpenAI-compatible API for the default profile](docs/diagrams/spring-ai-portable-boundary.svg)](docs/diagrams/spring-ai-portable-boundary.svg)

The HTTP client calls `SupportController`, which calls `SupportAssistant` through `ChatClient`. The `mock` profile routes `ChatClient` to `MockChatModel` for tests and kind. The `default` profile routes it to an OpenAI-compatible endpoint configured through the `AI_*` environment variables. The [editable diagram source](docs/diagrams/spring-ai-portable-boundary.html) is in `docs/diagrams/`; click the image for the full-size SVG.

## Verified evidence

Recorded on 2026-12-29. Details are in [`docs/verification/`](docs/verification/).

- **Mock tests:** `17` passed with JDK `21`, Spring Boot `4.2.1`, Spring AI `2.1.1`, Maven Wrapper `3.9.11`. Tests start the real HTTP server and use the `mock` profile. No API key, network model call, or external database is needed.
- **Default profile + local Ollama:** returned `{"answer":"portable ready"}` for the Phase 0 smoke prompt. See [`phase-0.md`](docs/verification/phase-0.md).
- **Default profile + PostgreSQL 17 + pgvector + Ollama:** with `mistral:7b` chat and `bge-m3` embeddings, indexed `7` chunks and returned cited answers. See [`part-3-rag.md`](docs/verification/part-3-rag.md).
- **Sessions and RAG behavior:** tested with the `mock` profile, including conversation history, isolation, compaction, streaming, idempotent reindex, source filters, embedding-model lock, and no-context replies. See [`part-2-sessions.md`](docs/verification/part-2-sessions.md) and [`part-3-rag.md`](docs/verification/part-3-rag.md).
- **Container and Kubernetes:** multi-stage image runs as non-root UID/GID `10001`; Helm lint/template passed; the chart deployed to kind with `profile: mock` and healthy probes. See [`part-4-kubernetes.md`](docs/verification/part-4-kubernetes.md).
- **Application SBOM:** `./mvnw -B package` writes CycloneDX JSON to `target/bom.json` (`163` components in the recorded build).

## What this does not prove

- The default profile is not verified against every provider or API key. An API key alone is not enough: you also need a reachable PostgreSQL database with pgvector, a compatible OpenAI-style endpoint, available chat and embedding models, and matching embedding dimensions (`rag.embedding-dimensions` defaults to `1024`; change it when your embedding model differs).
- The `default` profile was smoke-tested on the host. It was not deployed with Helm in kind; the kind verification used `profile: mock`.
- Metric values are not a retrieval-quality evaluation. Mock tests check behavior, not whether real embeddings rank the best paragraph first.
- The image was not scanned locally with Syft or Trivy. Commands are documented below; run them in CI with current databases and record tool version, database date, and image digest. No zero-vulnerability claim is made.
- This is a sample, not a production security, scale, or availability claim. The chart omits Ingress, TLS, HPA, PDB, NetworkPolicy, and ServiceMonitor.

## Quick start: mock profile

Prerequisites: JDK `21`.

```bash
./mvnw -B test
./mvnw -B package
java -jar target/spring-ai-portable-0.1.0-SNAPSHOT.jar --spring.profiles.active=mock
```

On Windows:

```powershell
.\mvnw.cmd -B test
.\mvnw.cmd -B package
java -jar target\spring-ai-portable-0.1.0-SNAPSHOT.jar --spring.profiles.active=mock
```

The mock profile needs no AI service, API key, or PostgreSQL. It disables Spring AI OpenAI and pgvector auto-configuration and supplies H2, `SimpleVectorStore`, deterministic hashing embeddings, and a fake `ChatModel`.

Test the mock endpoint:

```powershell
curl.exe -sS -X POST http://localhost:8080/api/support/answer `
  -H "Content-Type: application/json" `
  -d '{"question":"How do I reset my password?"}'
```

## Run against a real model: default profile

The default profile reads process environment variables. It does not load `.env` files automatically. Never commit real credentials.

### 1. Start PostgreSQL with pgvector

```powershell
docker run -d --name spring-ai-pgvector -p 55432:5432 `
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=springai `
  pgvector/pgvector:pg17
```

### 2. Set the environment variables

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:55432/springai"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "postgres"
$env:AI_BASE_URL = "http://localhost:11434/v1"
$env:AI_API_KEY = "ollama"
$env:AI_CHAT_MODEL = "mistral:7b"
$env:AI_EMBEDDING_MODEL = "bge-m3"
```

These are local Ollama examples. Spring Boot maps the `AI_*` values to `ai.base-url`, `ai.api-key`, `ai.chat-model`, and `ai.embedding-model`, then to the OpenAI-compatible Spring AI properties. `DB_*` configures PostgreSQL for sessions and vectors. For a cloud provider with an OpenAI-compatible API, use its base URL, API key, and model names, and adjust `rag.embedding-dimensions` if its embedding dimensions differ from `1024`.

### 3. Start the default profile

```powershell
java -jar target\spring-ai-portable-0.1.0-SNAPSHOT.jar
```

```powershell
curl.exe -sS -X POST http://localhost:8080/api/support/answer `
  -H "Content-Type: application/json" `
  -d '{"question":"How do I reset my password?"}'
```

### 4. Test sessions and RAG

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

curl.exe -sS -X POST "http://localhost:8080/api/rag/reindex?force=true"

curl.exe -sS -X POST http://localhost:8080/api/rag/answer `
  -H "Content-Type: application/json" `
  -d '{"question":"How many API requests per minute are allowed?","source":"api-rate-limits.txt"}'
```

The conversation ID is required in the path. The same ID continues a conversation; a different ID starts an isolated history. The sample keeps the last two turns in the active view after four turns or 500 estimated tokens, while the append-only session log keeps all events. Multiple replicas must share a JDBC database.

RAG indexes `src/main/resources/rag/corpus/*.md` and `*.txt`. Reindex is idempotent for unchanged content. A different embedding model or dimension set returns HTTP `409` unless you call `?force=true`, which removes known source chunks and rebuilds the index. An empty retrieval returns a fixed no-context reply without calling the chat model. Citations show provenance, not truth; RAG does not prevent hallucination.

## Endpoints and configuration

| Endpoint | Purpose |
| --- | --- |
| `POST /api/support/answer` | Stateless support answer |
| `POST /api/support/conversations/{conversationId}/messages` | Stateful chat turn |
| `POST /api/support/conversations/{conversationId}/messages/stream` | SSE streaming chat turn |
| `POST /api/rag/reindex` | Ingest and index corpus files; add `?force=true` to rebuild |
| `POST /api/rag/answer` | Retrieve chunks and return an answer with citations |
| `GET /actuator/health` | Health check |
| `GET /actuator/health/readiness` | Readiness probe |
| `GET /actuator/health/liveness` | Liveness probe |

| Variable | Purpose | Example |
| --- | --- | --- |
| `DB_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:55432/springai` |
| `DB_USERNAME` | Database user | `postgres` |
| `DB_PASSWORD` | Database password | `postgres` |
| `AI_BASE_URL` | OpenAI-compatible model endpoint | `http://localhost:11434/v1` |
| `AI_API_KEY` | Model endpoint key | `ollama` |
| `AI_CHAT_MODEL` | Chat model name | `mistral:7b` |
| `AI_EMBEDDING_MODEL` | Embedding model name | `bge-m3` |

`rag.embedding-dimensions` defaults to `1024` to match `bge-m3` in the local example. Change it in `application.yml` or override it when your embedding model returns a different dimension.

## Container, Helm, and kind

The Dockerfile is multi-stage: `eclipse-temurin:21-jdk` builds the jar with the Maven wrapper, then `eclipse-temurin:21-jre` runs as non-root UID/GID `10001`. The optional BuildKit secret mount supplies a Maven `settings.xml` for environments that need a proxy; a normal build works without it.

```bash
docker build -t spring-ai-portable:local .
docker run --rm --entrypoint id spring-ai-portable:local
helm lint deploy/helm/spring-ai-portable
helm template spring-ai-portable deploy/helm/spring-ai-portable
```

Deploy to kind with the default `mock` profile:

```bash
kind create cluster --name spring-ai-portable --wait 180s
kind load docker-image spring-ai-portable:local --name spring-ai-portable
kubectl create namespace spring-ai --dry-run=client -o yaml | kubectl apply -f -
helm install spring-ai-portable deploy/helm/spring-ai-portable --namespace spring-ai --wait --timeout 120s
kubectl -n spring-ai rollout status deployment/spring-ai-portable --timeout=120s
kubectl -n spring-ai port-forward svc/spring-ai-portable 18084:8080
```

The chart defaults to `profile: mock`, one replica, a ClusterIP Service, Actuator probes, and no cloud provider annotations. Mock pods use in-process H2 and `SimpleVectorStore`; data is lost on restart and not shared across replicas. Delete the cluster with `kind delete cluster --name spring-ai-portable`.

For the `default` profile in a cluster, create a Secret out of band and reference it with `existingSecret`; do not put secret values in `values.yaml`:

```bash
kubectl -n spring-ai create secret generic spring-ai-portable-secrets \
  --from-literal=DB_URL=jdbc:postgresql://postgres:5432/springai \
  --from-literal=DB_USERNAME=postgres \
  --from-literal=DB_PASSWORD='change-me' \
  --from-literal=AI_BASE_URL=http://ollama:11434/v1 \
  --from-literal=AI_API_KEY=ollama \
  --from-literal=AI_CHAT_MODEL=mistral:7b \
  --from-literal=AI_EMBEDDING_MODEL=bge-m3
helm upgrade --install spring-ai-portable deploy/helm/spring-ai-portable \
  --namespace spring-ai --set profile=default --set existingSecret=spring-ai-portable-secrets
```

The default profile needs a shared PostgreSQL with pgvector for sessions and vectors, plus a reachable model endpoint. Multiple replicas share state only through that database; serialize calls per conversation ID.

## Application SBOM and scan steps

`./mvnw -B package` writes a CycloneDX 1.6 application SBOM to `target/bom.json`. Image SBOM and vulnerability scan steps are documented for CI; run them with current tool databases:

```bash
syft spring-ai-portable:local -o cyclonedx-json=image-sbom.cdx.json
trivy image --severity HIGH,CRITICAL --ignore-unfixed spring-ai-portable:local
```

A scan result is a snapshot with a tool version, database date, and image digest. It is not a zero-vulnerability promise.

## CI

GitHub Actions runs `./mvnw -B verify` on pushes and pull requests, then uploads `target/bom.json` as the `cyclonedx-sbom` artifact. Tests use the `mock` profile; CI does not call Ollama or a remote model.

## Repository map

```text
src/main/java/com/shahriarrobbani/springai/
  ai/        AiProperties
  support/   SupportController, SupportAssistant, SupportChatService, mock AI config
  rag/       RAG ingestion, retrieval, citations, mock RAG config
src/main/resources/
  application.yml
  application-mock.yml
  rag/corpus/
deploy/
  kind/app.yaml
  helm/spring-ai-portable/
docs/verification/
```

## Blog series

This repository is the companion sample for the series:

- Hub: [Spring AI for Java Developers](https://shahriarrobbani.com/topics/spring-ai) | [Deutsch](https://shahriarrobbani.com/de/topics/spring-ai)
- Part 1: [Portable setup](https://shahriarrobbani.com/blog/spring-ai-for-java-developers) | [Deutsch](https://shahriarrobbani.com/de/blog/spring-ai-for-java-developers)
- Part 2: [Chat sessions](https://shahriarrobbani.com/blog/spring-ai-chat-sessions) | [Deutsch](https://shahriarrobbani.com/de/blog/spring-ai-chat-sessions)
- Part 3: [RAG with pgvector](https://shahriarrobbani.com/blog/spring-ai-rag-spring-boot) | [Deutsch](https://shahriarrobbani.com/de/blog/spring-ai-rag-spring-boot)
- Part 4: [Kubernetes deployment](https://shahriarrobbani.com/blog/spring-ai-kubernetes-deployment) | [Deutsch](https://shahriarrobbani.com/de/blog/spring-ai-kubernetes-deployment)

## License and attribution

MIT. See [`LICENSE`](LICENSE) and [`NOTICE.md`](NOTICE.md). Inspired by Microsoft's MIT-licensed [Spring-AI-for-Beginners](https://github.com/microsoft/Spring-AI-for-Beginners) curriculum at commit `26dfb7623f0ec19d96869bae923f40152aac0016`; this repository's code, prose, and diagrams are original unless a file states otherwise.
