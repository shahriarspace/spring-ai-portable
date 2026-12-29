# Spring AI Portable Sample

Sample application for the **Spring AI for Java Developers** blog series.

Status: initial repository scaffold. Application code and article-specific branches are added during Phase 0 and the four article tasks.

## What this repository will contain

- One evolving support-assistant sample built with Spring Boot and Spring AI.
- Provider-neutral application code using `ChatClient`, `EmbeddingModel`, `VectorStore`, and Spring AI session support.
- Deterministic mock AI tests for CI and local verification.
- A manual local Ollama smoke path.
- A pgvector-backed RAG path with ingestion, retrieval, citations, and reindexing.
- A cloud-neutral Helm chart and kind deployment path.
- CycloneDX SBOM and container image scanning steps.

## Planned tags/branches

- `article-1` — portable setup, mock/local tests, minimal kind
- `article-2` — Spring AI Session API, active view, compaction
- `article-3` — pgvector RAG, embeddings, reindexing, evals
- `article-4` — portable Kubernetes deployment and supply-chain checks

## Local and test paths

- **Default tests:** fake `ChatModel`/`EmbeddingModel` or WireMock. No external AI calls.
- **Manual local smoke:** Ollama on the Windows host at `http://localhost:11434/v1`, with a small chat model and `bge-m3` embeddings. Ollama is not required for tests.
- **Kubernetes:** Docker in WSL, kind, kubectl, and Helm. The demo uses the mock profile; it does not route kind pods to Windows Ollama.
- **Secrets:** environment variables or Kubernetes Secrets only. Never commit keys, tokens, account IDs, or `.env` files.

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

Inspired by Microsoft's MIT-licensed [Spring-AI-for-Beginners](https://github.com/microsoft/Spring-AI-for-Beginners) curriculum. This repository contains original code, prose, and diagrams; it does not copy upstream prose, screenshots, presentation files, or branding. See `NOTICE.md`.
