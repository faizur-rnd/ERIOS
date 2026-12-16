# ERIOS Deployment Rollout & Rollback Runbook (Phase 15)

## 1. Zero-Downtime Readiness & Graceful Shutdown Guarantees

| Service | Liveness Endpoint | Readiness Endpoint | Graceful Drain Window |
|---|---|---|---|
| `retail-platform` (Java) | `/actuator/health/liveness` | `/actuator/health/readiness` | `30s` (`server.shutdown: graceful`) |
| `ai-service` (FastAPI) | `/api/v1/health/live` | `/api/v1/health/ready` | `30s` (`terminationGracePeriodSeconds`) |
| `corporate-website` (Next.js standalone) | `/api/health` | `/api/ready` | `30s` |
| `shopmart` (Next.js standalone) | `/api/health` | `/api/ready` | `30s` |

## 2. Database Migration Safety (Flyway Forward-Only Rule)

- Flyway migrations (`V1`–`V50+`) execute strictly **before** new container pods become Ready (`readinessProbe` gates incoming traffic).
- Migrations follow expand-and-contract backward compatibility so older active pods during a rolling or canary window continue functioning without column/table breakage.

## 3. Canary Release Workflow (Backend API via Argo Rollouts)

1. Push the signed release image tag and update the Argo Rollout manifest image.
2. Argo Rollouts shifts traffic incrementally: `10% (2m)` -> `25% (3m)` -> `50% (5m)` -> `100%`.
3. `erios-backend-canary-slo` continuously evaluates Prometheus metrics:
   - `http-5xx-rate <= 0.01` (1%)
   - `p95-latency-seconds <= 0.75s`
4. Any SLO violation triggers an automatic abort back to `0%` canary weight and preserves the `stableService`.

## 4. Blue-Green Release Workflow (Frontends & Nginx VM Edges)

- **Kubernetes / Argo Rollouts**:
  - New revision deploys to `previewService`.
  - Pre-promotion analysis verifies `/api/health` returns `{"status":"ok"}` across 3 probes.
  - Operator promotes manually: `kubectl argo rollouts promote erios-corporate-website -n erios-prod`.
- **Nginx Weighted Edge (`switch-traffic.sh`)**:
  - Shift 10% canary to green after probe verification:
    `./switch-traffic.sh --target green --weight 10 --health-url http://backend-green:8080/actuator/health/readiness`
  - Instant rollback to 100% blue:
    `./switch-traffic.sh --target blue --weight 100`
