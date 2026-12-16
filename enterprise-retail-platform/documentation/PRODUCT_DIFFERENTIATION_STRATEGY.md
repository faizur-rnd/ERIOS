# Product Differentiation Strategy

Status: DRAFT FOR OWNER REVIEW
Scope decision (owner-confirmed): **Intelligence + IAM first**. Transactional commerce core is deferred.

## 1. Positioning

> The enterprise retail platform that unifies **corporate brand governance**, **multi-store operational intelligence**, and **provider-agnostic enterprise identity** — deployable inside a customer's own identity and infrastructure.

We compete on operational clarity and identity flexibility, not on feature count or AI labels.

## 2. Pillar assessment

| Pillar | Verdict | Rationale |
|---|---|---|
| A. Intelligent Commerce (customer discovery) | DEFER | No commerce core; customer-facing AI needs a catalog/cart to act on. Revisit after M-01. |
| B. Multi-Store Intelligence | BUILD NOW | Strongest existing asset (`AuthorizationService`, stores, CMS). Needs a confirmed data source. |
| C. Customer Experience & Retention | DEFER | Depends on commerce core and customer accounts. |
| D. Intelligent Administration | BUILD NOW | CMS/admin exist; replace mock dashboards with grounded metrics. |
| E. Enterprise Identity & Integration | BUILD NOW | Keycloak + RBAC foundation exists; abstraction is a defensible differentiator. |

## 3. Defensible differentiators

1. **Identity-provider abstraction with Keycloak as first adapter.** Applications integrate through one contract; the customer keeps their IdP. Existing DB RBAC stays authoritative.
2. **Corporate + multi-store governance in one system.** Corporate CMS and store-scoped operations share one authorization model.
3. **Grounded administration.** Metrics and copilot answers are traceable to authorized data with freshness indicators — not fabricated "real-time".
4. **Deployment flexibility.** Runs against customer PostgreSQL/Keycloak; no forced SaaS identity lock-in.
5. **Bilingual (EN/AR) governance.** Existing RTL/locale support is a regional advantage.

## 4. What we will NOT claim

- No claim of omnichannel, native IdP production-readiness, or "unique AI" without evidence.
- No claim that AI forecasts are accurate until models are trained and evaluated.
- No claim of real-time analytics until a data source and freshness contract exist.

## 5. Differentiation matrix (summary)

| Capability | Typical market approach | Our approach | Customer benefit | Evidence required |
|---|---|---|---|---|
| Identity | Bundled IdP / SSO add-on | Provider-agnostic contract + Keycloak adapter; native later | Keep existing IdP; no lock-in | SPI + adapter tests; federation design |
| Multi-store | Separate store silos | One authorization model, scoped views | Consolidated control | Backend scope tests |
| Admin intelligence | Static dashboards | Grounded metrics + freshness | Trustworthy decisions | Metric definitions + data source |
| CMS | Separate marketing tool | Corporate CMS + store profiles | Brand consistency | CMS tenantization |
| AI copilot | Generic chat | Authorized, traceable, fallback-safe | Safe assistance | Guardrails + audit |

## 6. Success measures (baselines to be established)

- Zero cross-tenant/cross-store authorization escapes in negative tests.
- 100% of dashboard metrics traceable to a documented source and freshness window.
- Identity provider swap requires config change only (no application code change).
- Admin CMS placeholder pages eliminated (news, careers, resources wired).
