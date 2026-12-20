# ERIOS (`enterprise-retail-platform`) — Release & Operations Runbook

**Release Candidate:** ECOM_V2  
**Date:** 2026-12-19  
**Deployment Status:** Not deployed to production. Staging qualification required in an environment with JDK 21, Docker, PostgreSQL 16 (+ pgvector), Redis, Python 3.11, Keycloak, and sandbox payment/SMTP credentials.

---

## 1. Release Prerequisites & Toolchain

| Component | Required Runtime |
|---|---|
| Backend (`backend/retail-platform`) | JDK 21 (Temurin), Maven 3.9+ |
| AI Service (`ai-service/app`) | Python 3.11+, pip, Tesseract OCR, Poppler |
| Frontends (`corporate-website`, `shopmart`, `shared`) | Node.js 22 LTS, npm 10+ |
| E2E Suite (`tests/e2e`) | Node.js 22 LTS, Playwright browsers |
| Database / Cache / IAM | PostgreSQL 16 (`uuid-ossp`, `pgvector`), Redis 7, Keycloak |
| Container & Orchestration | Docker / BuildKit, Kubernetes / Helm 3 / Argo Rollouts |

---

## 2. Production Environment & Secrets Configuration

Provision secrets exclusively through your secret manager (see `infrastructure/kubernetes/overlays/prod/external-secret.yaml`). Never commit secrets to Git or pass defaults in Compose/Helm manifests.

**Minimum Required Variables:**
- **Database:** `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` (non-superuser `retail_app_user`), `DB_PASSWORD`, `FLYWAY_USER` (migration owner role).
- **Redis:** `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`.
- **Identity / Auth:**
  - `JWT_SECRET` (minimum 32 cryptographically random bytes for `retail-platform-native`; keep `retail-platform-dev` disabled in production).
  - `KEYCLOAK_ENABLED`, `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`.
- **Billing / Webhooks:** `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` (verify timestamp tolerance ±300s and signature rotation in staging).
- **Email / SMTP:** `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`.
- **Frontend / Proxy:** `INTERNAL_API_URL`, `NEXT_PUBLIC_API_URL`, `DRAFT_PREVIEW_SECRET` (random 32+ chars), `CAREERS_APPLICATION_ENDPOINT` (optional; validated by SSRF guard).
- **AI Service:** `DATABASE_URL`, `REDIS_URL`, `AUTH_HS_SECRET` (≥32 chars, matching native issuer in prod), `AI_PROVIDER_API_KEY`.
- **Important Build Note:** Always build Next.js apps with `NODE_ENV=production` (required for static prerendering of error/404 pages in `shopmart`).

**Generate strong secrets:**
```bash
openssl rand -base64 48   # JWT_SECRET / AUTH_HS_SECRET / DRAFT_PREVIEW_SECRET
```

---

## 3. Container Build Commands

```bash
# Backend (Spring Boot 3 / Java 21)
docker build -f infrastructure/docker/backend/Dockerfile \
  -t registry.example.com/erios/backend:${RELEASE_TAG} backend/retail-platform

# Corporate Website & Admin CMS (Next.js standalone)
docker build -f infrastructure/docker/frontend/Dockerfile \
  -t registry.example.com/erios/corporate-website:${RELEASE_TAG} frontend/corporate-website

# ShopMart Storefront (Next.js standalone)
docker build -f infrastructure/docker/frontend/Dockerfile \
  -t registry.example.com/erios/shopmart:${RELEASE_TAG} frontend/shopmart

# AI Service (FastAPI / Python 3.11)
docker build -f ai-service/app/Dockerfile \
  -t registry.example.com/erios/ai-service:${RELEASE_TAG} ai-service/app
```

All container images run as non-root users (`appuser` / `app`) and expose container-level healthchecks.

---

## 4. Database Migration Procedure (Flyway V1–V50)

Repository contains **48 Flyway migration files** spanning `V1` through `V50` (versions 23, 24, and 43 intentionally absent). No destructive `DROP TABLE`, `TRUNCATE TABLE`, or `DROP DATABASE` statements exist in the migration set.

1. **Take a verified pre-migration snapshot/backup** (see Section 6).
2. Run migrations under the dedicated migration owner role (never the runtime app user):
   ```bash
   mvn -f backend/retail-platform/pom.xml -B flyway:info flyway:migrate \
     -Dflyway.url=jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME} \
     -Dflyway.user=${FLYWAY_USER} -Dflyway.password=${FLYWAY_PASSWORD}
   ```
3. **Verify RLS & Role Grants after V47/V50:**
   - Confirm `retail_app_user` is NOT a superuser and does NOT have `BYPASSRLS`.
   - Confirm `tenants`, `countries`, `legal_entities`, `regions`, `stores`, `departments`, `store_departments`, `user_store_assignments`, `roles`, `keycloak_role_mappings`, `purchase_orders`, `inventory_stock_items`, `customer_orders`, and `password_reset_tokens` all have `relrowsecurity = true` AND `relforcerowsecurity = true`.
   - Run cross-tenant negative SQL test with two distinct `app.current_tenant_id` UUIDs verifying zero row leakage.

---

## 5. Health Checks, Monitoring & Edge Security Headers

| Service | Liveness | Readiness |
|---|---|---|
| Backend (`:8080`) | `GET /actuator/health` | `GET /actuator/health/readiness` |
| Corporate Website (`:3000`) | `GET /api/health` | `GET /api/ready` (returns `503` when backend unreachable) |
| ShopMart (`:3000`) | `GET /api/health` | `GET /api/ready` |
| AI Service (`:8001`) | `GET /health` | `GET /ready` (verify in staging) |

- Observability manifests: `infrastructure/monitoring/prometheus.yml`, `alerts.yml`, `otel-collector-config.yaml`, Grafana dashboards under `infrastructure/monitoring/grafana/`.
- **Production Edge Headers:** Enforce `Strict-Transport-Security`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, and `Content-Security-Policy` with `frame-ancestors 'self'` at the Kubernetes Ingress/reverse proxy layer (note: `corporate-website` omits `X-Frame-Options` in app config to support embedded preview environments).

---

## 6. Backup & Restore Procedure

**Backup (scheduled daily + mandatory pre-release):**
```bash
pg_dump --format=custom --no-owner --no-privileges \
  -h "${DB_HOST}" -p "${DB_PORT}" -U "${BACKUP_USER}" -d "${DB_NAME}" \
  -f "erios_${DB_NAME}_$(date -u +%Y%m%dT%H%M%SZ).dump"
```
Verify archive readability immediately:
```bash
pg_restore --list "erios_${DB_NAME}_<timestamp>.dump" | head -n 40
```

**Restore (rehearse in isolated staging quarterly):**
```bash
pg_restore --clean --if-exists --no-owner --no-privileges --exit-on-error \
  -h "${RESTORE_DB_HOST}" -p "${RESTORE_DB_PORT}" -U "${FLYWAY_USER}" -d "${RESTORE_DB_NAME}" \
  "erios_${DB_NAME}_<timestamp>.dump"
```
Post-restore checklist: re-verify `flyway_schema_history`, RLS flags, non-superuser grants for `retail_app_user`, row counts across `tenants`, `users`, `customer_orders`, `billing_invoices`, and smoke-test `/api/ready`.

---

## 7. Staging Qualification & Rollback Procedure

### Mandatory Staging Gate Sequence (Run Outside This Container)
1. Push release candidate branch and confirm `.github/workflows/ci.yml` passes **all 7 jobs**: `backend`, `frontend-shared`, `corporate-website`, `shopmart`, `ai-service`, `infrastructure-validation` (PyYAML), and `e2e-syntax`.
2. Bring up `infrastructure/docker/docker-compose.yml` with sandbox Stripe/Keycloak/SMTP credentials and verify Flyway V1–V50 + RLS isolation tests.
3. Run Playwright E2E suite against staging (`npx playwright test`) covering admin auth/RBAC, feature flags, analytics, billing, corporate public routes, and ShopMart checkout.
4. Execute Stripe webhook sandbox tests (success, duplicate idempotency, expired timestamp, invalid signature, cross-tenant invoice rejection).
5. Run staging load test (e.g., k6/Locust) against backend APIs, storefront catalog/checkout, and database query plans (`EXPLAIN ANALYZE`) to replace dev-server baseline metrics.
6. Confirm zero critical/high vulnerabilities via Trivy/Grype image scan + `mvn dependency-check` + `pip-audit`.

### Rollback Procedure
- **Application Rollback (Blue/Green or Canary):**
  ```bash
  kubectl argo rollouts abort erios-backend -n erios-prod
  kubectl argo rollouts undo erios-backend -n erios-prod
  # Or Helm:
  helm rollback retail-platform <PREVIOUS_REVISION> -n erios-prod
  ```
- **Database Rollback:** Forward-fix migrations are preferred; if a breaking schema/data defect occurs, scale down writers, restore the pre-release `pg_dump` snapshot into a clean database, swap connection endpoint, and verify `/api/ready` + tenant isolation before re-opening traffic.
