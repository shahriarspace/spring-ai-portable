# Part 4 verification record: multi-stage image, Helm chart, kind, and SBOM

Date: 2026-12-29. Environment: Windows host with JDK 21 (`21.0.13.1`) and WSL Ubuntu with Docker Engine `29.8.1`, kind `v0.33.0` (`kindest/node:v1.37.0`), kubectl `v1.38.0`, and Helm `v4.3.3+gcd79a89`. All results below were observed in this environment; they are not performance or vulnerability-free claims.

## What was added

- Multi-stage `Dockerfile`: `eclipse-temurin:21-jdk` build stage using the Maven wrapper, then `eclipse-temurin:21-jre` runtime with user and group `app` at UID/GID `10001`. The build stage copies `lombok.config` so Lombok copies `@Qualifier` to generated constructors. Optional BuildKit mounts supply a Maven `settings.xml` secret and a Maven repository cache; the settings file is not baked into an image layer.
- `.dockerignore` excludes `.git`, IDE files, `.env*`, docs, deploy, target, logs, and Markdown; `.mvn` and `src` remain in the build context.
- `deploy/helm/spring-ai-portable`: `Chart.yaml`, `values.yaml`, `values.schema.json`, and templates for Deployment and Service plus helper/notes templates. Defaults: `profile: mock`, one replica, `spring-ai-portable:local` image with `IfNotPresent`, ClusterIP Service on 8080, startup/readiness/liveness Actuator probes, non-root security context, 100m/256Mi requests and 512Mi limit, and no cloud annotations. Optional `existingSecret` adds `envFrom.secretRef`. HPA, Ingress, NetworkPolicy, and PDB are not included.
- CycloneDX Maven Plugin `2.9.3` on the `package` phase (`makeAggregateBom`, JSON, test scope excluded) writes `target/bom.json`.

## Maven build and application SBOM

Command:

```powershell
.\mvnw.cmd -B package
```

Observed:

- `BUILD SUCCESS`, tests run 17, failures 0, errors 0, skipped 0.
- CycloneDX created BOM version 1.6 with 163 components at `target/bom.json` (432,962 bytes).

## Helm validation

From WSL Ubuntu in `/mnt/c/workspaces/spring-ai-portable`:

```bash
helm lint deploy/helm/spring-ai-portable
helm template spring-ai-portable deploy/helm/spring-ai-portable
```

Observed:

- Lint: `1 chart(s) linted, 0 chart(s) failed` (only the optional `icon is recommended` info).
- Template: one Service and one Deployment rendered with image `spring-ai-portable:local` and env `SPRING_PROFILES_ACTIVE: "mock"`; no `amazonaws` or `eks.amazonaws` strings.
- Schema validation: `--set replicaCount=0` produced `minimum: got 0, want 1`; `--set profile=prod` produced `value must be one of 'mock', 'default'`. Helm printed the schema errors.
- `--set existingSecret=spring-ai-portable-secrets` rendered `envFrom: secretRef: name: "spring-ai-portable-secrets"`.

## Multi-stage image and security

Local build in WSL (Maven settings secret used because the corporate proxy is required here):

```bash
docker build --secret id=maven_settings,src=/root/.m2/settings.xml -t spring-ai-portable:local .
```

Observed:

- Build succeeded from the multi-stage Dockerfile. The first attempt failed in the kind pod because the build stage did not copy `lombok.config`; Spring found three `ChatClient` beans without copied `@Qualifier` metadata. Adding `COPY lombok.config ./` fixed the image.
- `docker run --rm --entrypoint id spring-ai-portable:local` returned `uid=10001(app) gid=10001(app) groups=10001(app)`.
- Image digest for the final build: `sha256:0cd24ec2b633b9bf7aca82dd248d274b250315cd17ef7b1068ec9e0797ed1909` (manifest list digest reported by `kind load`).

## kind and Helm smoke

Commands:

```bash
kind create cluster --name spring-ai-portable --wait 180s
kind load docker-image spring-ai-portable:local --name spring-ai-portable
kubectl create namespace spring-ai --dry-run=client -o yaml | kubectl apply -f -
helm install spring-ai-portable deploy/helm/spring-ai-portable --namespace spring-ai --wait --timeout 120s
kubectl -n spring-ai rollout status deployment/spring-ai-portable --timeout=120s
kubectl -n spring-ai port-forward svc/spring-ai-portable 18084:8080
```

Observed:

- Helm release `spring-ai-portable` in namespace `spring-ai`: status `deployed`, chart `spring-ai-portable-0.1.0`, app version `0.1.0`.
- Pod reached `1/1 Running`, zero restarts after the fixed image was loaded.
- `kubectl -n spring-ai exec deployment/spring-ai-portable -- id` returned `uid=10001(app) gid=10001(app) groups=10001(app)`.
- `SPRING_PROFILES_ACTIVE` was `mock`.
- Through port-forward 18084:
  - `GET /actuator/health/readiness` and `/actuator/health/liveness` returned `{"status":"UP"}`.
  - `POST /api/rag/reindex` returned `{"sourcesScanned":5,"sourcesSkipped":0,"sourcesReindexed":5,"chunksWritten":7}` on first run; a later run returned skipped 5 and 0 written.
  - `POST /api/rag/answer` returned the mock reply with citations for `password-reset.md` chunk 0 and `troubleshooting.md` chunk 0.
  - `POST /api/support/answer` returned `{"answer":"Mock support reply: Is the Helm release running?"}`.
  - The SSE route returned `data: Mock support reply: Stream from kind.`
- Startup, readiness, and liveness probes are configured on the Actuator health paths and the pod stayed ready.
- Kind cluster was deleted after verification.

## Supply-chain steps not executed locally

- Application SBOM: generated and verified (`target/bom.json`, 163 components).
- Image SBOM commands are documented in the README using Syft (`syft spring-ai-portable:local -o cyclonedx-json=image-sbom.cdx.json`).
- Image vulnerability scan commands are documented in the README using Trivy (`trivy image --severity HIGH,CRITICAL --ignore-unfixed spring-ai-portable:local`).
- Syft and Trivy were not run against the image in this session: Syft was not installed in WSL, and the local Trivy image had no vulnerability database. No scan results or zero-vulnerability claims are reported. Run these steps in CI with current databases and record tool version, database date, and image digest.

## Limits

- The default chart path is the mock profile with in-process H2 and `SimpleVectorStore`; data is lost on restart and not shared across replicas.
- The default profile requires an operator-created Secret and a reachable shared PostgreSQL with pgvector plus a model endpoint; this path was verified earlier on the host (Part 3) but not deployed inside kind.
- No Ingress, TLS, HPA, PDB, NetworkPolicy, ServiceMonitor, or metrics registry is included. SSE through a proxy or Ingress needs its own timeout and buffering verification.
- The image has no read-only root filesystem setting and no image signature step in the sample.
