# Phase 0 baseline plan

## Goal

Prove the technical path for the Spring AI for Java Developers series before drafting articles: compile, tested mock profile, manual local Ollama smoke, container build, and kind deployment.

## Decisions

- Pin Spring Boot `4.2.1`, Spring AI `2.1.1`, Java `21`, and Maven wrapper `3.9.11`.
- Use `spring-ai-starter-model-openai` against an OpenAI-compatible endpoint so application code stays on `ChatClient`, `EmbeddingModel`, and later `VectorStore`.
- Keep the provider contract in `ai.base-url`, `ai.api-key`, `ai.chat-model`, and `ai.embedding-model`, mapped from `AI_BASE_URL`, `AI_API_KEY`, `AI_CHAT_MODEL`, and `AI_EMBEDDING_MODEL`.
- Use a `mock` profile with Spring AI OpenAI auto-configuration disabled and a fake `ChatModel` bean. Tests and Kubernetes use this profile.
- Keep local Ollama smoke manual on the Windows host. Do not route kind pods to host Ollama.
- Use a minimal Deployment and Service for Phase 0. Add the Helm chart in the deployment article task.
- Attribute inspiration to Microsoft's MIT-licensed Spring-AI-for-Beginners repository without copying upstream code, prose, or assets.

## Out of scope for Phase 0

- Chat session API, RAG, pgvector, citations, reindexing, and evals.
- Helm chart, SBOM generation, and image scanning.
- Production authentication, rate limiting, and persistent storage.
