# Part 3 verification record: RAG with pgvector

Date: 2026-12-29. Environment: Windows host, JDK 21 (`21.0.13.1`), Spring Boot `4.2.1`, Spring AI `2.1.1`, WSL Ubuntu Docker with `pgvector/pgvector:pg17`, and Ollama `0.40.25` on the Windows host. All results below were observed in this environment; they are not ranking, quality, or hit-rate claims.

## What was added

- `spring-ai-starter-vector-store-pgvector`, `spring-ai-markdown-document-reader`, and the PostgreSQL JDBC driver.
- Default profile uses PostgreSQL for Spring AI sessions and the pgvector `vector_store` table (`initialize-schema: true`, `dimensions: 1024`, `id-type: TEXT`, `index-type: HNSW`, `distance-type: COSINE_DISTANCE`).
- Mock profile keeps H2 for sessions, sets `spring.ai.vectorstore.type: none`, and supplies `SimpleVectorStore` plus a deterministic `HashingEmbeddingModel` with 1024 dimensions. No network is used.
- `rag.corpus` resources: four Markdown files and one plain-text file under `src/main/resources/rag/corpus/`.
- Ingestion (`POST /api/rag/reindex`): scans `.md` and `.txt`, splits with Spring AI `TokenTextSplitter` (`chunk-size` 120, `chunk-overlap` 20), stores deterministic chunk ids and metadata (`source`, `chunkIndex`, `chunkCount`, `contentHash`, `embeddingModel`), skips unchanged sources by SHA-256 content hash, and deletes old chunks by `source` filter before writing a changed source.
- Embedding-model lock: `RAG_INDEX_LOCK` stores the embedding model name and dimensions. A mismatch returns HTTP `409` `embedding_model_mismatch`; `?force=true` removes known source chunks, clears `RAG_SOURCE`, updates the lock, and rebuilds.
- Retrieval and answer (`POST /api/rag/answer`): validates `topK` (1-20), `similarityThreshold` (0-1), and optional `source`; searches `VectorStore` with topK, threshold, and a typed metadata filter; returns `RagAnswer` with answer text and citations (marker, source, chunk index, 160-character excerpt). Empty results return a fixed no-context reply with no model call.

Explicit wording in the article and code: citations show provenance, not truth. RAG does not prevent hallucination.

## Build and mock tests

Commands on the Windows host, with JDK 21 first on `PATH`:

```powershell
.\mvnw.cmd -B test
.\mvnw.cmd -B -q package -DskipTests
```

Observed result:

- `BUILD SUCCESS`.
- Tests run: 17, failures: 0, errors: 0, skipped: 0.
- `RagPipelineIntegrationTest` (7 tests, mock profile, real HTTP server, H2, `SimpleVectorStore`, hashing embeddings):
  - initial `force=true` reindex: 5 sources scanned, 5 reindexed, 7 chunks written;
  - second reindex: 5 skipped, 0 reindexed, 0 chunks written;
  - password question returns the mock answer and first citation `password-reset.md` chunk 0;
  - source filter `billing-plans.md` returns only that source in citations;
  - threshold `0.999` returns the fixed no-context reply with empty citations;
  - blank question returns `400` `invalid_request`;
  - changing the lock to `old-model` returns `409` `embedding_model_mismatch`, and `force=true` rebuilds 5 sources and updates the lock back to `mock`.

## Packaged mock runtime smoke

The packaged jar ran with `--spring.profiles.active=mock --server.port=18082`. Observed through HTTP:

```text
POST /api/rag/reindex
{"sourcesScanned":5,"sourcesSkipped":0,"sourcesReindexed":5,"chunksWritten":7}

POST /api/rag/reindex
{"sourcesScanned":5,"sourcesSkipped":5,"sourcesReindexed":0,"chunksWritten":0}

POST /api/rag/answer
{"question":"How do I reset my password?","similarityThreshold":0.05}
=> 200, answer "Mock support reply: How do I reset my password?"
   citations: marker 1 = password-reset.md chunk 0, marker 2 = troubleshooting.md chunk 0
```

The process was stopped after the smoke check.

## PostgreSQL with pgvector and local Ollama smoke

Dedicated container (Compass containers were left running):

```bash
docker run -d --name spring-ai-pgvector -p 55432:5432 \
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=springai \
  pgvector/pgvector:pg17
```

The packaged jar ran with the default profile and these process environment variables:

```text
DB_URL=jdbc:postgresql://localhost:55432/springai
DB_USERNAME=postgres
DB_PASSWORD=postgres
AI_BASE_URL=http://localhost:11434/v1
AI_API_KEY=ollama
AI_CHAT_MODEL=mistral:7b
AI_EMBEDDING_MODEL=bge-m3
```

Observed results:

- Application started; Spring AI created `vector_store` with `spring_ai_vector_index` (HNSW) and created the session tables plus `RAG_INDEX_LOCK` and `RAG_SOURCE`.
- `POST /api/rag/reindex?force=true` returned `{"sourcesScanned":5,"sourcesSkipped":0,"sourcesReindexed":5,"chunksWritten":7}` in about 2.1 seconds.
- PostgreSQL showed 7 rows in `vector_store`, all `vector_dims(embedding) = 1024`, and `RAG_SOURCE` rows with `embedding_model = bge-m3`: `troubleshooting.md` had 3 chunks; the other four sources had 1 chunk each.
- A second `POST /api/rag/reindex` returned `{"sourcesScanned":5,"sourcesSkipped":5,"sourcesReindexed":0,"chunksWritten":0}`.
- `POST /api/rag/answer` with `{"question":"How many API requests per minute are allowed?","source":"api-rate-limits.txt"}` returned HTTP 200 in about 2.5 seconds: `"[1] The sources allow 120 API requests per minute."` with one citation for `api-rate-limits.txt` chunk 0.
- `POST /api/rag/answer` with `{"question":"What happens when a reset link expires?","similarityThreshold":0.5}` returned HTTP 200: `"When a reset link expires, you cannot reuse it. You should return to the sign-in page and request a new link to reset your password. [1]"` with citations for `troubleshooting.md` chunk 0 and `password-reset.md` chunk 0.

These are two manual smoke answers from one local run. They are not an evaluation, hit-rate measurement, or similarity-score report. `qwen3.5:4b` was not used for the Part 3 chat smoke; the local instance had `mistral:7b` available.

## Real pgvector smoke for Part 2 regression

With PostgreSQL as the datasource, Spring AI session tables were created alongside the vector store tables. Part 2 behavior remains covered by the 6 mock session tests in the 17-test suite.

## Limits

- The sample corpus directory is flat (`.md` and `.txt` under `rag/corpus`); no PDF, HTML, OCR, or nested path support is claimed.
- Chunking uses `TokenTextSplitter` defaults for punctuation and minimum length except for the configured size and overlap.
- Reindex deletes old chunks for a source before adding new ones. A failed embedding call between delete and add leaves that source missing until the next successful reindex.
- Reindex lock rows and source rows are separate from the vector table; manual deletion of `RAG_SOURCE` or `RAG_INDEX_LOCK` is not detected until the next reindex.
- `PgVectorStore` uses HNSW and cosine distance; thresholds such as `0.35` are sample defaults and need tuning per embedding model and corpus.
- The hashing embedding model is for deterministic tests and mock mode only. It is lexical, not a semantic model, and does not stand in for a real embedding evaluation.
