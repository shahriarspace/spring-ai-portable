# Phase 0 verification record

Date: 2026-12-29. Environment: Windows host plus WSL Ubuntu. All results below were observed in this environment; they are not performance claims.

## Pinned versions

| Component | Version |
| --- | --- |
| Java | 21 LTS (`21.0.13.1`) |
| Maven wrapper | `3.9.11` |
| Spring Boot | `4.2.1` |
| Spring AI BOM | `2.1.1` |
| Ollama (Windows, manual smoke only) | `0.40.25` |
| Docker Engine in WSL | `29.8.1` |
| kind | `v0.33.0` |
| kind node image | `kindest/node:v1.37.0` |
| kubectl | `v1.38.0` |
| Helm | `v4.3.3+gcd79a89` |

Upstream reference pin: `microsoft/Spring-AI-for-Beginners` at `26dfb7623f0ec19d96869bae923f40152aac0016`. The local reference clone was behind `origin/main` and had untracked work, so it was not synced or copied. No upstream code, prose, screenshots, presentation files, or images were used.

## Build and mock tests

Commands on the Windows host, with JDK 21 first on `PATH`:

```powershell
.\mvnw.cmd -B test
.\mvnw.cmd -B package
```

Observed result:

- `BUILD SUCCESS`.
- Tests run: 4, failures: 0, errors: 0, skipped: 0.
- `SupportApiIntegrationTest` starts the real HTTP server with the `mock` profile.
- Tests cover a valid answer, a blank-question `400` `ProblemDetail` response, `/actuator/health`, and API-key masking in `AiProperties.toString()`.

## Manual local Ollama smoke

Ollama was already running on the Windows host. The packaged jar ran with the default profile and these process environment variables:

```text
AI_BASE_URL=http://localhost:11434/v1
AI_API_KEY=ollama
AI_CHAT_MODEL=qwen3.5:4b
AI_EMBEDDING_MODEL=bge-m3
```

Request:

```text
POST http://localhost:8080/api/support/answer
{"question":"Reply with exactly: portable ready"}
```

Observed response:

```json
{"answer":"portable ready"}
```

HTTP status: `200`. `GET /actuator/health` reported `"status":"UP"`. This is a manual smoke result only; tests and CI do not call Ollama or any remote model.

## Container and kind smoke

In WSL Ubuntu:

```bash
docker build -t spring-ai-portable:local /mnt/c/workspaces/spring-ai-portable
kind create cluster --name spring-ai-portable --wait 180s
kind load docker-image spring-ai-portable:local --name spring-ai-portable
kubectl --context kind-spring-ai-portable apply -f /mnt/c/workspaces/spring-ai-portable/deploy/kind/app.yaml
kubectl --context kind-spring-ai-portable rollout status deployment/spring-ai-portable --timeout=180s
```

Observed result:

- Docker image built from `eclipse-temurin:21-jre`; container runs as non-root user `app` (UID `10001`).
- Rollout succeeded with one pod `1/1 Running`.
- Through `kubectl port-forward`, readiness and liveness returned `{"status":"UP"}`.
- `POST /api/support/answer` with `{"question":"Is the mock profile running in kind?"}` returned `{"answer":"Mock support reply: Is the mock profile running in kind?"}`.
- The pod used `SPRING_PROFILES_ACTIVE=mock`; it did not call Ollama.
- The kind cluster was deleted after verification to free resources.

Helm `v4.3.3` was installed and version-checked, but Phase 0 does not include a Helm chart.

## Search intent check

Queries checked on 2026-12-29, English and German, for each article topic:

| Topic | EN query | DE query | Observed result and angle |
| --- | --- | --- | --- |
| 1 | `Spring AI for Java developers tutorial ChatClient` | `Spring AI für Java Entwickler Tutorial ChatClient` | Official Spring AI Quickstart and ChatClient basics rank. Results are short official how-tos. Angle: one evolving support assistant with verified versions, mock-first tests, and a portable provider contract. |
| 2 | `Spring AI 2.1 chat sessions SessionAdvisor tutorial` | `Spring AI Chat Sessions Session API Sitzungen Tutorial` | Official Spring blog post "From ChatMemory to Session API in Spring AI 2.1" and Session Concepts docs appear. Angle: a migration walkthrough from ChatMemory to the Session API with runnable code and tests. German docs are sparse; keep product terms `Session API` and `ChatMemory` in the German title. |
| 3 | `Spring AI RAG Spring Boot pgvector tutorial` | `Spring AI RAG Spring Boot pgvector Anleitung` | Official PGvector reference page appears. Angle: end-to-end ingestion, retrieval, citations, reindexing, and eval checks with provider-neutral interfaces. Avoid duplicating the portfolio's existing MCP/RAG comparison article; link to it. |
| 4 | `Spring AI Kubernetes deployment Spring Boot guide` | `Spring AI Kubernetes Deployment Anleitung Helm` | A third-party Kubernetes deployment guide appears, with an update referencing older Spring AI `2.0.1` and Kubernetes `1.37.1`. Angle: current pinned Spring Boot `4.2.1` and Spring AI `2.1.1`, mock profile, cloud-neutral manifests, and supply-chain checks. Do not claim its versions are wrong or outdated beyond what the page states. |

Title guidance: include the verified Spring AI `2.1` and Spring Boot `4` context where accurate, name the concrete task in the first half of the title, and avoid volume or ranking claims. German titles use natural Sie-form and keep exact API names unchanged.

## Secret and data check

- No `.env`, API keys, tokens, account IDs, customer data, or performance claims are committed.
- `.env.example` contains only local placeholder values (`ollama`, `mock`).
- Mock mode needs no credentials.
