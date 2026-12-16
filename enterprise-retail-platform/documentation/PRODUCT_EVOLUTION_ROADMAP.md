# Product Evolution Roadmap

Status: DRAFT FOR OWNER REVIEW
Owner decisions: Intelligence + IAM first; abstraction + Keycloak adapter now; P0 foundation gates differentiation; new docs reference Phase 00.

## Stage A — Assessment & architecture (this deliverable)
Documents created; owner review required. Exit: evidence-backed assessment accepted.

## Stage B — P0 foundation remediation (GATE)
1. **B1 Bootstrap/provisioning**: idempotent tenant/roles/users/stores/memberships; dev bootstrap; real E2E fixtures.
2. **B2 Runtime DB role + RLS**: default `retail_app_user` (NOBYPASSRLS); forward-only policy correction; disposable PG tests (cross-scope, rollback, pool reuse).
3. **B3 De-duplication**: remove/deactivate duplicate `UserStoreAssignment`, legacy `SecurityConfig`/`TenantContextFilter`, duplicate `Country`; Hibernate `validate` passes.
4. **B4 Auth lifecycle**: register/forgot/reset/verify via adapter.
5. **B5 Config/security hygiene**: CORS from config, remove default secrets, restrict actuator, align pgvector dims.
6. **B6 Test infrastructure**: guarded disposable DB; real E2E fixtures; integration/security suites.
Exit: executed evidence for B1–B6; Phase 00 P0 items PASS or explicitly BLOCKED with owner decision.

## Stage C — Identity abstraction + Keycloak adapter
SPI + `KeycloakIdentityProvider` + `IdentityMappingService`; config-driven selection; existing contracts unchanged. Exit: provider-swap test passes; existing login/refresh/me unchanged.

## Stage D — Multi-store intelligence
Confirm data source → ingestion contract → real metrics endpoints → replace mock dashboards → freshness indicators. Exit: authorized scope tests + traceable metrics.

## Stage E — Grounded AI + intelligent admin
AI auth + persistence + pgvector + guardrails; copilot over authorized metric tools. Exit: no fabricated data; fallback; audit.

## Stage F — Enterprise readiness
K8s/Helm, secrets, monitoring, CI/CD, backup/DR, real healthchecks. Exit: deployment evidence.

## Stage G — Verification & sign-off
Run backend/frontend/AI/E2E/security/performance; record commands/results; statuses PASS/FAIL/BLOCKED/NOT IMPLEMENTED.

## CMS & public-site remediation (parallel P0/P1, owner-requested)
- **CMS-R1**: wire admin news/careers/resources pages to existing endpoints.
- **CMS-R2**: verify translations status UI against backend.
- **PUB-R1**: persist legacy inquiries or deprecate in favor of CMS public enquiries.
- **PUB-R2**: return published careers from legacy endpoint or deprecate.
- **PUB-R3**: consolidate duplicate corporate routing.
- **PUB-R4**: move corporate token out of `localStorage`.
- **PUB-R5**: consolidate design system.
- **PUB-R6**: remove committed logs/build artifacts.

## Sequencing
A → B → (C, CMS/PUB fixes) → D → E → F → G. CMS/public fixes may run alongside C after B1/B2.

## Definition of done (per stage)
- Implementation complete, tests executed, evidence recorded, no regressions, status reported honestly.
