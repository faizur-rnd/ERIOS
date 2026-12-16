# Deployment Guide — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses deployment procedures; mandatory Phase 00 deliverable (9 developer docs required)*  
*Generated as part of Phase 00 audit deliverables*

---

## 1. DEPLOYMENT OVERVIEW

The Yasrah Glass ERP/MES 2.0 platform follows a **trunk-based development** model with feature flags. All deployments go through the CI/CD pipeline; there are no manual deployment scripts maintained outside of the pipeline.

**Deployment philosophy:**
- **Environment parity:** Development, staging, and production environments should be as similar as possible
- **Infrastructure as Code:** Docker Compose for local/dev; Kubernetes manifests for production (planned Phase 03)
- **Blue-green deployments:** Not yet implemented; future goal (per ARCHITECTURE_DECISION_RECORDS.md DR-16)
- **Feature flags:** All new functionality behind feature flags; can be toggled per-tenant
- **Rollback procedure:** Flyway baseline + full data export + re-migrate (see §7)

**Current deployment targets:**
| Environment | Infrastructure | Notes |
|-------------|---------------|-------|
| **Local development** | Docker Compose (PostgreSQL, Redis, RabbitMQ, Keycloak, pgAdmin) | `docker-compose up -d`; Flyway baseline + migrate; `mvn spring-boot:run` |
| **Staging** | Docker Compose (same as local, possibly different resource sizes) | Mirrors production config; integration tests run here |
| **Production** | Kubernetes (planned) or Docker Swarm | Not yet implemented; tracked as TD-38 from TECHNICAL_DEBT_REGISTER.md |

---

## 2. LOCAL DEVELOPMENT DEPLOYMENT

### 2.1 Prerequisites

| Tool | Minimum Version | Purpose |
|------|----------------|---------|
| **Docker** | 20.10+ | Containerize PostgreSQL, Redis, RabbitMQ, Keycloak |
| **Docker Compose** | 2.20+ | Orchestrate local infrastructure |
| **Maven** | 3.9.6+ | Build and run Spring Boot backend |
| **Node.js** | 20+ | Run Next.js frontend development server |
| **npm** | 10+ | Install frontend dependencies |
| **Python 3** | 3.12+ | Run AI service (FastAPI) |
| **PostgreSQL client** | psql 15+ | Manual database operations |
| **Redis client** | redis-cli 7+ | Manual Redis operations |
| **RabbitMQ client** | rabbitmqctl 3.12+ | Manual RabbitMQ operations |

### 2.2 Infrastructure Setup (Docker Compose)

**Start all infrastructure services:**
```bash
# From the root project directory
docker-compose -f enterprise-retail-platform/backend/retail-platform/infrastructure/docker/docker-compose.yml up -d
```

**Expected services after startup:**
| Service | URL | Credentials | Purpose |
|---------|-----|-------------|---------|
| **PostgreSQL** | `http://localhost:5435` (port 5432 mapped to 5435) | `postgres` / `postgres` | Primary database; holds all business data; RLS policies |
| **Redis** | `redis-cli ping at localhost:6379` | default (no auth) | Cache; session storage; RabbitMQ fallback |
| **RabbitMQ** | `http://localhost:15672` | `guest` / `guest` | Event outbox pattern; domain events; confirmed delivery |
| **Keycloak** | `http://localhost:8081` (admin) / `http://localhost:8080` (public) | `admin` / `admin` | OIDC JWT authentication; realm `retail-platform` |
| **pgAdmin** | `http://localhost:5050` | `admin@admin.com` / `password` | Database administration; manual SQL verification |

**Verify services are healthy:**
```bash
# PostgreSQL
psql -h localhost -p 5435 -U postgres -d retail_platform -c "SELECT version();"

# Redis
redis-cli ping

# RabbitMQ
curl -u guest:guest http://localhost:15672/api/overview | jq '.'

# Keycloak health
curl http://localhost:8081/health

# pgAdmin: open browser at http://localhost:5050, add PostgreSQL server
```

### 2.3 Database Migration (Flyway)

**Baseline and migrate:**
```bash
# From the backend module directory
cd enterprise-retail-platform/backend/retail-platform

# Step 1: Set baseline (V1 is already applied from initial setup)
mvn flyway:baseline

# Step 2: Apply migrations (V2 and beyond; V2 is currently blocked by baseline-on-migrate)
mvn flyway:migrate

# Step 3: Verify migration status
mvn flyway:info
```

**Expected Flyway info output:**
```
Flyway Community Edition 10.18.1
Database: retail_platform (PostgreSQL 15)
Current version: baseline (V1__)
Migration 1: V1__initial_schema.sql   (applied)
Migration 2: V2__permissions_and_roles.sql  (pending/applied)
```

**⚠️ Critical:** V2__permissions_and_roles.sql creates the complete permission infrastructure (61 permission entries, 5 roles, role_permissions, user_roles, cross_store_permissions tables with seed data). Due to `flyway.baseline-on-migrate: true` in pom.xml, V2 is the baseline migration and must be manually applied after baseline is set.

**To manually apply V2 if not auto-applying:**
```bash
# If V2 is shown as "pending" after baseline:
mvn flyway:migrate

# Or explicitly:
mvn flyway:migrate -Dflyway.targets=V2__permissions_and_roles.sql
```

### 2.4 Backend Application Deployment

**Run Spring Boot locally:**
```bash
# From the backend module directory
cd enterprise-retail-platform/backend/retail-platform

# With local profile (uses application-local.yml)
mvn spring-boot:run -Dspring.profiles.active=local

# Or build JAR and run
mvn clean package -DskipTests
java -jar target/retail-platform-1.0.0.jar --spring.profiles.active=local
```

**Verify backend is running:**
```bash
# Health check
curl - http http://localhost:8080/actuator/health

# API base endpoint (will return 404 until controllers implemented, but should not 500)
curl - -H "Authorization: Bearer <token>" -H "X-Tenant-ID: <uuid>" http://localhost:8080/api/v1/health

# Actuator endpoints exposure
curl - -H "Authorization: Bearer <token>" http://localhost:8080/actuator/health?include=info,beans,config
```

**Application configuration** (application-local.yml):
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5435/retail_platform
    username: postgres
    password: postgres
  flyway:
    baseline-on-migrate: true
    enabled: true
  jpa:
    hibernate:
      ddl-auto: none  # Flyway manages schema; no auto-DDL
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        show_sql: true
        format_sql: true

# Keycloak integration
security:
  oauth2:
    resourceserver:
      jwt:
        issuer-uri: http://localhost:8081/realms/retail-platform
        jwk-set-uri: http://localhost:8081/protocol/openid-connect/certs

# CORS (development)
cors:
  allowed-origins: http://localhost:3000,http://localhost:3001
  exposed-headers: X-Tenant-ID,X-Request-ID

# Actuator
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,env
  endpoint:
    health:
      show-details: always
```

### 2.5 Frontend Deployment (Local Development)

**Start Next.js development server:**
```bash
# From the frontend module directory
cd frontend/web-app

# Install dependencies (if not already installed)
npm install

# Start development server (hot reload, HMR)
npm run dev

# Verify frontend is running
# Open: http://localhost:3000

# Type check
npx tsc --noEmit

# Lint
npm run lint
```

**Expected frontend URLs:**
| Route | Description |
|-------|-------------|
| `http://localhost:3000/` | Landing page — "Retail Intelligence Platform" hero, 3 feature cards, CTAs to /dashboard and /login |
| `http://localhost:3000/dashboard` | Authenticated dashboard — sidebar with navigation, tenant context, permission-filtered items |
| `http://localhost:3000/login` | Login page (not yet implemented — calls /auth/login which is NOT backend-implemented) |
| `http://localhost:3000/quotations` | Quotations page (will be created as new module) |
| `http://localhost:3000/designs` | Designs/3D Studio page |
| `http://localhost:3000/inventory` | Inventory/warehouse management page |
| etc. | Other module pages as they are implemented |

### 2.6 AI Service Deployment (Local)

**Start FastAPI Python service:**
```bash
# From the AI service directory
cd ai-service

# Create and activate virtual environment (recommended)
python -m venv .venv
source .venv/bin/activate    # Windows: .venv\Scripts\activate

# Install dependencies
pip install -r pyproject.toml

# Start the service
uvicorn app.main:app --reload    # Runs on http://localhost:8000

# Verify AI service health
# Health:  http://localhost:8000/health
# Ready:   http://localhost:8000/ready
# Docs:    http://localhost:8000/docs  (auto Swagger UI)
# Redoc:   http://localhost:8000/redoc
```

**AI service configuration** (from pyproject.toml and .env):
```
OPENAI_API_KEY=sk-...  (or empty if not using OpenAI directly)
DATABASE_URL=postgresql://postgres:postgres@localhost:5432/ai_service
REDIS_URL=redis://localhost:6379
RABBITMQ_URL=amqp://guest:guest@localhost:5672

PORT=8000
HOST=0.0.0.0

CORS_ORIGINS=http://localhost:3000,http://127.0.0.1:3000

DEFAULT_EMBEDDING_MODEL=text-embedding-3-large
DEFAULT_LLM_MODEL=gpt-4

# Per-tenant AI model configuration (planned feature, not yet implemented)
PER_TENANT_MODEL_CONFIGURATION=true
```

**AI service health verification:**
```bash
# Health check
curl http://localhost:8000/health

# Readiness check
curl http://localhost:8000/ready

# Auto-generated OpenAPI/Swagger UI
open http://localhost:8000/docs

# List available endpoints
curl http://localhost:8000/api/v1/health
```

---

## 3. STAGING DEPLOYMENT

### 3.1 Staging Environment Parity with Production

The staging environment should mirror production as closely as possible. Key parity items:

| Item | Local | Staging | Production |
|------|--------|---------|------------|
| **Database** | Docker PostgreSQL 15 | PostgreSQL 15 on dedicated VM | PostgreSQL 15 on K8s / managed service |
| **Cache** | Redis 7 (Docker) | Redis 7 on dedicated VM | Redis on K8s / Elasticache |
| **Message broker** | RabbitMQ 3.12 (Docker) | RabbitMQ 3.12 on dedicated VM | RabbitMQ on K8s / Managed |
| **Auth** | Keycloak 24 (Docker) | Keycloak 24 on dedicated VM | Keycloak on K8s / Idaptive / Auth0 |
| **OS** | macOS / Windows 11 | Ubuntu 22.04 LTS | Ubuntu 22.04 LTS or RHEL 9 |
| **Docker Compose** | docker-compose.yml | docker-compose.yml (same file, different resources) | Kubernetes manifests |
| **Flyway** | Same migrations | Same migrations | Same migrations; possibly separate DB user |

**Staging deployment steps** (same as local, but pointing at staging infrastructure):
```bash
# Update docker-compose.yml for staging resource sizes
# Or point at staging Docker host

# Apply migrations
mvn flyway:migrate -Dspring.datasource.url=jdbc:postgresql://staging-db.internal/retail_platform

# Build and deploy backend
mvn clean package -DskipTests
# Deploy JAR to staging environment (e.g., scp, artifact repository)

# Start frontend on staging
npm run build    # Build production bundle
# Serve: npx serve -s build -l 3001  (different port from local dev)

# Verify staging health
curl - http http://staging-url:8080/actuator/health
```

### 3.2 Staging Integration Tests

**Run full integration test suite against staging:**
```bash
# Ensure Testcontainers points at staging DB if using dynamic containers
# Or configure integration tests against staging DB connection

# Run integration tests
mvn failsafe:integration-test -Dspring.datasource.url=jdbc:postgresql://staging-db.internal/retail_platform

# Or with Docker Compose pointing at staging
docker-compose -f docker-compose.staging.yml up -d
mvn failsafe:integration-test
```

---

## 4. PRODUCTION DEPLOYMENT

### 4.1 Production Readiness Checklist

**⚠️ Production deployment is NOT yet implemented** (per IMPLEMENTATION_GAP_REPORT.md critical gaps and TECHNICAL_DEBT_REGISTER.md). This section documents the target state.

| ✅ Checklist Item | Status | Notes |
|-------------------|--------|-------|
| **Infrastructure provisioned** | NOT_STARTED | Kubernetes cluster or equivalent; RDS PostgreSQL; Elasticache Redis; Managed RabbitMQ |
| **CI/CD pipeline configured** | NOT_STARTED | GitHub Actions / GitLab CI; `mvn clean verify` must pass; automated deployment |
| **Flyway baseline set** | NOT_STARTED | V1__initial_schema.sql applied; V2__permissions_and_roles.sql manually applied |
| **SSL/TLS certificates** | NOT_STARTED | Let's Encrypt or purchased certs; HTTPS everywhere; SSL termination at ingress |
| **Domain name registered** | NOT_STARTED | `api.gulfretail.ai` or similar; DNS records configured |
| **Keycloak production realm** | NOT_STARTED | Realm `retail-platform` with production clients; admin credentials rotated |
| **Backup & disaster recovery** | NOT_STARTED | Daily PostgreSQL dumps; point-in-time recovery (PITR) tested |
| **Monitoring & alerting** | NOT_STARTED | Prometheus + Grafana; health endpoint metrics; SLO/SLI definitions |
| **Rollback procedure documented** | NOT_STARTED | See §7; tested in staging before production use |
| **Feature flag infrastructure** | NOT_STARTED | Per-tenant feature flags; can disable new functionality instantly |
| **Load testing completed** | NOT_STARTED | Gatling/JMeter; performance baselines established |
| **Security penetration testing** | NOT_STARTED | OWASP Top 10; external firm engagement; fix findings before production |

### 4.2 Production Deployment Pipeline

**Target pipeline** (to be implemented in Phase 02-03):

```
┌─────────────────────────────────────────────────────────────┐
│  Git push → main branch                                      │
├───────────────────────┬───────────────────────────────────────┤
│                       │                                           │
│   mvn clean compile   │   mvn test (unit)                       │
│                       │   mvn checkstyle:check                  │
│                       │   mvn pmd:check                         │
│                       │   mvn spotbugs:check                    │
│                       │                                           │
├───────────────────────┼───────────────────────────────────────┤
│                       │                                           │
│   mvn failsafe:it     │   mvn verify (integration + quality)  │
│   (Testcontainers)    │   mvn jacoco:report (coverage)        │
│                       │   mvn flyway:info (migration status)  │
│                       │                                           │
├───────────────────────┼───────────────────────────────────────┤
│                       │                                           │
│   docker build        │   Deploy to staging                     │
│   (multi-stage)       │   integration tests                     │
│   tag: ${GIT_COMMIT}  │                                           │
│                       │                                           │
├───────────────────────┼───────────────────────────────────────┤
│                       │                                           │
│   Promote to          │   Smoke tests on staging                │
│   production          │   Health check: /actuator/health        │
│                       │   Manual approval card (app UI)         │
│                       │                                           │
├───────────────────────┼───────────────────────────────────────┤
│                       │                                           │
│   kubectl apply -f    │   Blue-green or rolling update          │
│   k8s/                │   Canary 10% → 100%                     │
│   helm upgrade        │   Monitoring: Prometheus/Grafana        │
│   --set version=...   │   Rollback if failures                  │
│                       │                                           │
└───────────────────────┴───────────────────────────────────────┘
```

### 4.3 Kubernetes Production Manifests (Target State)

**Deployment manifest** (example; not yet in repository):
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: retail-platform
  labels:
    app: yasrah-glass
    version: "1.0.0"
spec:
  replicas: 3  # High availability
  selector:
    matchLabels:
      app: yasrah-glass
  template:
    metadata:
      labels:
        app: yasrah-glass
      annotations:
        # Request Affinity for tenant isolation
        prometheus.io/scrape: "true"
        prometheus.io/port: "8080"
    spec:
      containers:
        - name: backend
          image: ghcr.io/owner/retail-platform:1.0.0
          ports:
            - containerPort: 8080
              protocol: TCP
          env:
            - name: SPRING_DATASOURCE_URL
              value: "jdbc:postgresql://postgres:5432/retail_platform"
            - name: SPRING_DATASOURCE_USERNAME
              value: "postgres"
            - name: SPRING_DATASOURCE_PASSWORD
              value: "postgres"
            - name: KEYCLOAK_URL
              value: "https://keycloak.gulfretail.ai"
            - name: REDIS_URL
              value: "redis://redis:6379"
            - name: RABBITMQ_URL
              value: "amqp://rabbitmq:5672"
            - name: SPRING_PROFILES_ACTIVE
              value: "prod"
          resources:
            limits:
              cpu: "500m"
              memory: "512Mi"
            requests:
              cpu: "250m"
              memory: "256Mi"
          livenessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 30
            periodSeconds: 15
          readinessProbe:
            httpGet:
              path: /actuator/health
              port: 8080
            initialDelaySeconds: 10
            periodSeconds: 10
      - name: sidecar
        image: kelseyhightower/confd:0.16.0
        args: "-on-service=postgres -quiet"
        envFrom:
          - prefix: SPRING_
          secretRef:
            name: retail-platform-secrets
```

**Service manifest:**
```yaml
apiVersion: v1
kind: Service
metadata:
  name: retail-platform
  labels:
    app: yasrah-glass
spec:
  type: ClusterIP
  selector:
    app: yasrah-glass
  ports:
    - name: http
      protocol: TCP
      port: 80
      targetPort: 8080
    - name: https
      protocol: TCP
      port: 443
      targetPort: 8080
```

**Ingress manifest** (with TLS):
```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: retail-platform-ingress
  annotations:
    kubernetes.io/ingress.class: "nginx"
    cert-manager.io/cluster-issuer: "letsencrypt-prod"
    # Security headers
    nginx.com/ssl-forwarded-by: "cloudloadbalancer"
    nginx.com/rewrite-target: "/$2"
spec:
  tls:
    - hosts:
        - api.gulfretail.ai
      secretName: api-gulfretail-ai-tls
  rules:
    - host: api.gulfretail.ai
      http:
        paths:
          - path: /api/v1
            pathType: Prefix
            backend:
              service:
                name: retail-platform
                port:
                  number: 80
          - path: /
            pathType: Prefix
            backend:
              service:
                name: retail-platform
                port:
                  number: 80
```

### 4.4 Production Environment Variables

| Variable | Value (prod) | Description |
|----------|--------------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://prod-db.internal/retail_platform` | Managed PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `app_user` | Restricted DB user (no CREATEDB, no SUPERUSER) |
| `SPRING_DATASOURCE_PASSWORD` | `⟨secret⟩` | From Vault / Secrets Manager |
| `KEYCLOAK_URL` | `https://keycloak.gulfretail.ai` | Production Keycloak |
| `REDIS_URL` | `rediss://prod-redis.internal:6379` | Redis with TLS (`rediss://`) |
| `RABBITMQ_URL` | `amqps://prod-rabbitmq.internal:5672` | RabbitMQ with TLS (`amqps://`) |
| `SPRING_PROFILES_ACTIVE` | `prod` | Production profile |
| `MANAGEMENT_METRICS_EXPORTER_PROMETHEO_ENABLED` | `true` | Prometheus metrics export |
| `SPRING_OPENTRACING_TRACER_TYPE` | `spring` | OpenTelemetry tracing |
| `OPENAI_API_KEY` | `⟨secret⟩` | If using OpenAI directly |
| `REDIS_URL` | `redis://redis:6379` | Without TLS (internal only) |

---

## 5. ROLLBACK PROCEDURE

### 5.1 Rollback Triggers

Rollback is initiated when any of the following occur after production deployment:

| Trigger | Description | Severity |
|---------|-------------|----------|
| **Critical health check failure** | `/actuator/health` returns `DOWN` for > 5 minutes | Critical |
| **Database migration failure** | Flyway migration fails or produces corrupt data | Critical |
| **Security vulnerability discovered** | CVE impact; data breach risk | Critical |
| **Data integrity violation** | RLS policy bypass; cross-tenant data leak | Critical |
| **Performance degradation** | 95th percentile response time > 2x baseline | High |
| **Feature flag misconfiguration** | Feature enabled for wrong tenant/scope | High |
| **Dependency failure** | Redis/RabbitMQ/PG downtime > 10 minutes | Medium |

### 5.2 Rollback Steps

**Step 1: Assess the situation**
```bash
# Check current Flyway status
mvn flyway:info

# Check application health
curl - http http://prod-api.internal:8080/actuator/health

# Check recent deployment history
# (via CI/CD pipeline dashboard; git tags; release notes)
```

**Step 2: Stop new deployments**
```bash
# If using Kubernetes:
kubectl rollout pause deployment/retail-platform

# If using Docker Swarm:
docker service update --with-max-failure-count=0 --pause=0 retail-platform

# If using traditional deployment:
# Stop the application server; no new requests should be accepted
```

**Step 3: Identify the last known-good version**
```bash
# Git tag or commit hash of last successful production deployment
# Example: git log --oneline --decorate --graph

# Or Docker image tag
# Example: docker images | grep retail-platform
```

**Step 4: Execute rollback**

**Option A: Flyway baseline rollback** (if migration caused the issue)
```bash
# Flyway does NOT have automatic rollback for data changes
# Use one of the following approaches:

# Approach 1: Flyway undo (requires flyway-undos plugin or manual SQL)
#   - Not built into Flyway Core; requires Enterprise or custom script
#   - If using: mvn flyway:undo -Dflyway.target=V2__permissions_and_roles.sql

# Approach 2: Full data export + re-migrate (recommended)
#   1. Export current database data: pg_dump -U postgres -d retail_platform > backup_$(date +%Y%m%d).sql
#   2. Identify the migration that introduced the bug
#   3. Flyway baseline to the version BEFORE the problematic migration
#   4. Re-apply migrations from that point, with fixed code
#   5. Re-import any data that was added after the baseline

# Example rollback sequence:
#   mvn flyway:baseline -Dflyway.baseLineVersion=1  # Back to V1 baseline
#   # Manually re-apply V3 through Vn with fixes
#   mvn flyway:migrate

# Approach 3: Point-in-time recovery (PITR)
#   - If using PostgreSQL with WAL archiving
#   - Restore to backup timestamp before the problematic migration
#   - Re-apply migrations with fixes from that point
```

**Step 5: Re-deploy last known-good version**
```bash
# Kubernetes example:
kubectl set image deployment/retail-platform retail-platform=ghcr.io/owner/retail-platform:1.0.0-last-good

# Or rollback to previous revision:
kubectl rollout undo deployment/retail-platform

# Docker example:
docker stop retail-platform-container
docker run -d --name retail-platform-container \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  ghcr.io/owner/retail-platform:1.0.0-last-good
```

**Step 6: Verify rollback success**
```bash
# Health check
curl - http http://prod-api.internal:8080/actuator/health

# Key functionality verification
# (run the critical business flows that were working before the issue)

# Flyway status confirmation
mvn flyway:info

# Monitor for 15-30 minutes to ensure stability
```

**Step 7: Post-incident analysis**
```bash
# Document:
# - What caused the issue
# - What rollback path was taken
# - How long the rollback took
# - What preventive measures to add

# Update:
# - Documentation (DEPLOYMENT_GUIDE.md, ROLLBACK_GUIDE.md)
# - Feature flags (if applicable)
# - Monitoring alerts (if gap was detected)
# - CI/CD pipeline improvements
```

### 5.3 Rollback Drill Checklist

| ✅ Step | Description | Status |
|---------|-------------|--------|
| **1** | Document current production state (database version, Flyway position, deployed image tag) | NOT_STARTED |
| **2** | Execute rollback to last known-good version in staging first | NOT_STARTED |
| **3** | Verify rollback: health checks, business critical flows | NOT_STARTED |
| **4** | Document rollback time and any issues encountered | NOT_STARTED |
| **5** | Update ROLLBACK_GUIDE.md with lessons learned | NOT_STARTED |
| **6** | Schedule next rollback drill (quarterly recommended) | NOT_STARTED |

---

## 6. CI/CD PIPELINE DETAILS

### 6.1 GitHub Actions Workflow (Target Implementation)

```yaml
# .github/workflows/ci-cd.yml
name: Yasrah Glass CI/CD

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]
    types: [ opened, synchronize, reopened, ready_for_review ]

jobs:
  # 1. Lint and unit tests
  test:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:15-alpine
        env:
          POSTGRES_DB: retail_platform
          POSTGRES_USER: postgres
          POSTGRES_PASSWORD: postgres
        ports: ['5432:5432']
        options: --health-cmd "pg_isready -U postgres -d retail_platform" --health-interval 10s
      redis:
        image: redis:7-alpine
        ports: ['6379:6379']
      keycloak:
        image: quay.io/keycloak/keycloak:24.0.2
        env:
          KEYCLOAK_ADMIN_USERNAME: admin
          KEYCLOAK_ADMIN_PASSWORD: admin
        ports: ['8080:8080']
        options: --health-cmd "curl -f http://localhost:8080/health || exit 1" --health-interval 10s
      rabbitmq:
        image: rabbitmq:3.12-management
        env:
          RABBITMQ_DEFAULT_USER: guest
          RABBITMQ_DEFAULT_PASS: guest
        ports: ['5672:5672', '15672:15672']

    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      
      - name: Cache Maven repository
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: maven-${{ runner.os }}-${{ hashFiles('pom.xml') }}
          restore-keys: maven-${{ runner.os }}
      
      - name: Install Node.js
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
      
      - name: Install dependencies
        run: |
          mvn dependency:go-offline
          cd frontend/web-app && npm install
      
      - name: Run unit tests
        run: mvn test
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Check code style (checkstyle)
        run: mvn checkstyle:check
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Run PMD analysis
        run: mvn pmd:check
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Run SpotBugs
        run: mvn spotbugs:check
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Generate JaCoCo coverage
        run: mvn verify jacoco:report
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Upload coverage report
        uses: actions/upload-artifact@v4
        with:
          name: jacoco-report
          path: backend/retail-platform/target/site/jacoco/

  # 2. Integration tests with Testcontainers
  integration-test:
    needs: test
    runs-on: ubuntu-latest
    services: # (same as test job above, or reuse via strategy)
      # ... same services as test job
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      
      - name: Cache Maven repository
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: maven-${{ runner.os }}-${{ hashFiles('pom.xml') }}
      
      - name: Install Node.js
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
      
      - name: Install dependencies
        run: |
          mvn dependency:go-offline
          cd frontend/web-app && npm install
      
      - name: Run integration tests
        run: mvn failsafe:integration-test
        env:
          SPRING_PROFILES_ACTIVE: test
      
      - name: Verify integration test results
        run: mvn verify
        env:
          SPRING_PROFILES_ACTIVE: test

  # 3. Build and push Docker image
  build-and-push:
    needs: integration-test
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up Docker Buildx
        uses: docker/setup-buildx-action@v3
      
      - name: Log in to GHCR
        uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GHCR_TOKEN }}
      
      - name: Build and push backend image
        uses: docker/build-push-action@v5
        with:
          context: enterprise-retail-platform/backend/retail-platform
          push: true
          tags: |
            ghcr.io/owner/retail-platform:${{ github.sha }}
            ghcr.io/owner/retail-platform:latest
      
      - name: Build and push frontend image
        uses: docker/build-push-action@v5
        with:
          context: frontend/web-app
          push: true
          tags: |
            ghcr.io/owner/web-app:${{ github.sha }}
            ghcr.io/owner/web-app:latest
      
      - name: Build and push AI service image
        uses: docker/build-push-action@v5
        with:
          context: ai-service
          push: true
          tags: |
            ghcr.io/owner/ai-service:${{ github.sha }}
            ghcr.io/owner/ai-service:latest

  # 4. Deploy to production (manual approval)
  deploy-production:
    needs: build-and-push
    runs-on: ubuntu-latest
    environment: production
    if: github.ref == 'refs/heads/main'
    steps:
      - name: Approve deployment
        uses: peter-evans/repository-dispatch@v2
        with:
          token: ${{ secrets.GITHUB_TOKEN }}
          event-type: deploy-to-production
          # This triggers the deployment workflow or requires manual approval
          
      - name: Manual approval required
        if: false  # Set to true to require manual approval in UI
        run: |
          echo "Deployment approval required — see GitHub Actions UI"
          # Or use environments with required reviewers
          
      - name: Deploy to Kubernetes
        if: true  # Set condition based on approval
        run: |
          kubectl set image deployment/retail-platform retail-platform=ghcr.io/owner/retail-platform:${{ github.sha }}
          kubectl rollout status deployment/retail-platform --timeout=300s
          
      - name: Run post-deployment smoke tests
        run: |
          # Wait for app to be ready
          sleep 30
          
          # Health check
          curl - http http://api.gulfretail.ai:8080/actuator/health
          
          # Critical business flow smoke tests
          curl - -H "Authorization: Bearer <prod-token>" -H "X-Tenant-ID: <prod-tenant-uuid>" http://api.gulfretail.ai:8080/api/v1/health
          
          # Run Postman collection smoke tests
          newman run postman/yasrah-api-smoke-tests.postman_collection.json --reporters cli
```

### 6.2 GitLab CI/CD Pipeline (Alternative)

```yaml
# .gitlab-ci.yml
stages:
  - lint
  - test
  - integrate
  - build
  - deploy

variables:
  POSTGRES_DB: retail_platform
  POSTGRES_USER: postgres
  POSTGRES_PASSWORD: postgres
  DATABASE_URL: "jdbc:postgresql://postgres:5432/retail_platform"
  SPRING_PROFILES_ACTIVE: "test"
  NODE_VERSION: "20"

cache:
  key: ${CI_COMMIT_REF_SLUG}
  paths:
    - .m2/repository/
    - node_modules/

lint:
  stage: lint
  script:
    - mvn checkstyle:check
    - cd frontend/web-app && npm run lint
  only:
    - merge_requests
    - main

test:
  stage: test
  services:
    - name: postgres:15-alpine
      alias: postgres
      env:
        POSTGRES_DB: $POSTGRES_DB
        POSTGRES_USER: $POSTGRES_USER
        POSTGRES_PASSWORD: $POSTGRES_PASSWORD
    - name: redis:7-alpine
      alias: redis
    - name: keycloak/keycloak:24.0.2
      alias: keycloak
      env:
        KEYCLOAK_ADMIN_USERNAME: admin
        KEYCLOAK_ADMIN_PASSWORD: admin
    - name: rabbitmq:3.12-management
      alias: rabbitmq
    script:
      - mvn test
    only:
      - merge_requests
      - main

integrate:
  stage: integrate
  services:
    - name: postgres:15-alpine
      alias: postgres
    - name: redis:7-alpine
      alias: redis
    - name: keycloak/keycloak:24.0.2
      alias: keycloak
    - name: rabbitmq:3.12-management
      alias: rabbitmq
  script:
    - mvn failsafe:integration-test
    - mvn verify
  only:
    - merge_requests
    - main

build:
  stage: build
  script:
    - mvn clean package -DskipTests
    - cd frontend/web-app && npm run build
    - docker build -t ghcr.io/owner/retail-platform:${CI_COMMIT_SHA} .
    - docker login -u gitlab-ci-token -p $CI_JOB_TOKEN registry.gitlab.com
    - docker push ghcr.io/owner/retail-platform:${CI_COMMIT_SHA}
  only:
    - merge_requests
    - main

deploy_staging:
  stage: deploy
  script:
    - echo "Deploy to staging environment"
    - kubectl apply -f k8s/staging/
    - kubectl rollout status deployment/retail-platform -n staging --timeout=120s
  environment:
    name: staging
  only:
    - main

deploy_production:
  stage: deploy
  script:
    - echo "Deploy to production — manual approval required"
    - # This job requires manual approval via GitLab UI
    - kubectl apply -f k8s/production/
    - kubectl rollout status deployment/retail-platform -n production --timeout=300s
  environment:
    name: production
    url: https://api.gulfretail.ai
  only:
    - main
    - when pipeline approval is granted
```

---

## 7. DEPLOYMENT CHECKLISTS

### 7.1 Pre-Deployment Checklist (Run Before Every Deployment)

| ✅ Item | Description | Verified By |
|---------|-------------|-------------|
| **Flyway status** | `mvn flyway:info` shows expected migrations applied; no pending migrations that shouldn't be there | DevOps / Build Lead |
| **Code quality gates** | `mvn checkstyle:check`, `mvn pmd:check`, `mvn spotbugs:check` all pass | CI/CD pipeline |
| **Unit tests** | `mvn test` passes; JaCoCo coverage ≥ 80% on critical modules | CI/CD pipeline |
| **Integration tests** | `mvn failsafe:integration-test` passes; all RLS isolation tests pass | CI/CD pipeline |
| **TypeScript lint** | `npm run lint` passes; no TypeScript errors (`npx tsc --noEmit`) | CI/CD pipeline |
| **Docker images** | `docker build` succeeds; images pushed to registry; SHA recorded | CI/CD pipeline |
| **Environment variables** | All required env vars configured for target environment; no secrets in source | DevOps |
| **Feature flags** | All new features behind feature flags; default-off for new functionality | Feature Flag Lead |
| **Backup** | Pre-deployment database backup taken; stored in immutable storage | DevOps |
| **Rollback plan** | Rollback procedure documented and rehearsed (or documented if first time) | Team Lead |
| **Feature flag matrix** | All feature flags in expected state (new flags default-off) | Product Owner |

**Pre-deployment command sequence:**
```bash
# 1. Check Flyway
mvn flyway:info

# 2. Run full quality suite
mvn checkstyle:check pmd:check spotbugs:check test jacoco:report

# 3. Verify TypeScript
cd frontend/web-app
npm run lint
npx tsc --noEmit

# 4. Build and verify Docker images
docker build -t owner/retail-platform:test ./enterprise-retail-platform/backend/retail-platform
docker build -t owner/web-app:test ./frontend/web-app

# 5. Take pre-deployment backup (production only)
# pg_dump -U postgres -d retail_platform > backup_$(date +%Y%m%d_%H%M%S).sql

# 6. Confirm feature flag state
# (check feature flag config; ensure new features default-off)
```

### 7.2 Post-Deployment Checklist (Run After Every Deployment)

| ✅ Item | Description | Verified By |
|---------|-------------|-------------|
| **Application health** | `/actuator/health` returns `UP` with all details (database, keycloak, redis, rabbitmq) | QA / DevOps |
| **API endpoints** | Critical endpoints returning expected responses (health, key business flows) | QA |
| **Tenant isolation** | Cross-tenant isolation verified (different tenants see only their data) | QA / Security |
| **Authentication** | JWT authentication working; Keycloak integration functional | QA / Security |
| **Feature flags** | New features default-off; existing features still functional | Product Owner |
| **Monitoring** | Prometheus metrics scraping; Grafana dashboards showing normal operation | DevOps |
| **Logging** | Structlog JSON logging working; no ERROR-level spam in production logs | DevOps |
| **Database connectivity** | All connection pools healthy; no connection leaks detected | DBA |
| **Cache connectivity** | Redis connection pool healthy; TTL policies working | DevOps |
| **Message broker** | RabbitMQ confirmed delivery; no queue buildup | DevOps |
| **Rollback verification** | Can rollback to previous version if needed (procedural knowledge) | Team Lead |

**Post-deployment command sequence:**
```bash
# 1. Health check
curl - http http://deployed-app:8080/actuator/health

# 2. API smoke tests
curl - -H "Authorization: Bearer <token>" -H "X-Tenant-ID: <tenant-uuid>" http://deployed-app:8080/api/v1/health
curl - -H "Authorization: Bearer <token>" -H "X-Tenant-ID: <tenant-uuid>" http://deployed-app:8080/api/v1/quotations?tenantId=<tenant-uuid>&page=1&size=5

# 3. Verify tenant isolation (if multi-tenant)
# Run as different tenants and verify data isolation

# 4. Check metrics
# (Prometheus: verify request_count, request_duration, jvm_memory_used_total, etc.)

# 5. Review logs for errors
# (tail -f logs/production.log | grep -E '(ERROR|SEVERE)' | head -20)

# 6. Feature flag verification
# (confirm new features are off by default; existing features work)

# 7. Smoke test critical business flows
# (quotation creation → acceptance → sales order → invoice → payment)
```

---

## 8. RELATED DELIVERABLES

This document is part of the Phase 00 audit deliverables suite. Refer to these documents for complete context:

1. **EXISTING_ARCHITECTURE.md** — Current state: no CI/CD pipeline, no deployment procedures (28 pages, COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state includes CI/CD and deployment (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Deployment dependencies between modules (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — Deployment gaps; critical areas needing attention
5. **TECHNICAL_DEBT_REGISTER.md** — TD-38 (no CI/CD pipeline), TD-39 (no rollback procedure), TD-40 (no deployment guide)
6. **ARCHITECTURE_DECISION_RECORDS.md** — DR-16 (Docker Compose local vs Kubernetes production); DR-17 (21-module roadmap phasing vs big-bang release)
7. **DATABASE_MIGRATION_PLAN.md** — Flyway migration management as part of deployment; V2 baseline application steps
8. **PROJECT_DEVELOPER_GUIDE.md** — Local development environment setup (Docker Compose, Maven, Node.js)
9. **CODING_STANDARDS.md** — Code quality standards enforced in CI/CD
10. **API_CONTRACTS.md** — API contract verification as part of deployment smoke tests
11. **TESTING_STRATEGY.md** — Test pipeline integration (unit + integration + E2E)
12. **ARCHITECTURE_DECISION_RECORDS.md** — IR-06 (Lombok @Service @Repository annotations); IR-07 (Flyway schema evolution); IR-16 (Docker Compose local vs K8s production)

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: Deployment procedures and CI/CD pipeline; TD-38, TD-39, TD-40 from TECHNICAL_DEBT_REGISTER.md; critical deployment gaps from IMPLEMENTATION_GAP_REPORT.md*  
*Should be read in conjunction with: PROJECT_DEVELOPER_GUIDE.md, CODING_STANDARDS.md, TESTING_STRATEGY.md, DATABASE_MIGRATION_PLAN.md, ARCHITECTURE_DECISION_RECORDS.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  