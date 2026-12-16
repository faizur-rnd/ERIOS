# Target Platform Architecture

Status: DRAFT FOR OWNER REVIEW
Decision basis: preserve the existing modular monolith + AI service; no new microservices without evidence.

## 1. Logical architecture

```
Frontends
  corporate-website (public + CMS admin)   web-app (admin dashboard)   shopmart (deferred)
        |                                      |                         |
        +---------------- HTTPS / OIDC --------+-------------------------+
                          |
              Spring Boot modular monolith (backend/retail-platform)
              ├─ security/         (identity resolution, RBAC, rate limit)
              ├─ auth/             (login, refresh, lifecycle)
              ├─ identity/         (users, roles, assignments)
              ├─ tenancy/          (tenant context, RLS bridge)
              ├─ organization/     (countries, legal entities, regions, departments)
              ├─ stores/           (stores, assignments, context)
              ├─ catalog/          (products, brands, categories)
              ├─ cms/              (corporate CMS, public CMS API)
              ├─ corporate/        (public corporate API)
              ├─ analytics/        (TARGET: grounded metrics)
              ├─ inventory/        (TARGET, deferred)
              ├─ procurement/      (TARGET, deferred)
              ├─ suppliers/        (TARGET, deferred)
              └─ ai/               (TARGET: backend AI gateway)
                          |
              PostgreSQL (+pgvector) · Redis · RabbitMQ · S3/MinIO
                          |
              ai-service (FastAPI) — TARGET: authenticated, persisted, scoped
```

## 2. Module boundaries and ownership

- **Identity establishes *who***. `security/` + `auth/` resolve an external subject to a local user and issue/validate tokens. It does **not** decide permissions.
- **Authorization decides *what***. `security/AuthorizationService` + DB roles/permissions/store assignments remain authoritative.
- **Tenancy provides isolation**. `TenancyContext` + RLS enforce row scope; every store-scoped backend operation revalidates membership.
- **CMS owns corporate content**; public read APIs expose only published, public content.
- **AI service is a consumer**, never an authority: it must call backend-authorized tools, not query raw tables with caller-supplied scope.

## 3. Identity provider abstraction (target)

```
auth/IdentityProvider (SPI)
  ├─ KeycloakIdentityProvider (first adapter, current behavior)
  └─ NativeIdentityProvider (deferred)
IdentityMappingService: external subject → User.externalId (deny unknown/inactive)
```
Config: `app.identity.provider=keycloak|native`. No provider-specific logic outside adapters.

## 4. Data ownership

- Local UUID is the canonical application identity; `User.externalId` maps the provider subject.
- RBAC, store memberships, tenant boundaries, approval states live in the application DB.
- Secrets/config are environment-provided; never hardcoded.

## 5. AI data boundaries (target)

- Backend exposes authorized metric/tool endpoints; AI service calls them with a service token carrying user/tenant/store scope.
- AI responses must cite data source and freshness; no fabricated prices/stock/orders.
- High-impact actions require explicit confirmation + authorization.

## 6. Deployment model

- Docker Compose for local; Kubernetes/Helm for production.
- Backend and AI service containerized; frontends built as Next.js images.
- Prometheus/Grafana/OpenTelemetry; secrets via environment/secret store.
- Health endpoints must be real (dependency-aware readiness).

## 7. Non-goals (this phase)

- Transactional commerce core, full native IdP, additional IdPs (Entra/Okta), white-label/multi-domain.
