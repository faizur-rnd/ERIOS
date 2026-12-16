# G-10 Verification Report ? 2026-12-08

## Decision

**G-10 NOT ACCEPTED. Phase 00 NOT APPROVED. Phase 01 BLOCKED.** There is no 170/170 verification claim. The source checklist declares 170 entries but has 185 distinct requirement rows. The item-by-item matrix retains all 185: [PHASE_00_G10_EVIDENCE_MATRIX_2026-12-08.md](PHASE_00_G10_EVIDENCE_MATRIX_2026-12-08.md).

## Demonstrated in this session

- AI service `python -m pytest -q` on Python 3.14.3: exit 0; 30 passed, 0 failed, 380 warnings. This includes eight HTTP-level JWT tests and four SQLAlchemy mapping checks.
- FastAPI router HTTP tests exercised actual JWT signature, expiry, issuer, audience, missing tenant, missing bearer and cross-tenant conversation denial with test RSA keys and an in-process JWKS provider.
- All AI SQLAlchemy models imported; `configure_mappers()` passed. PostgreSQL DDL compiled with `VECTOR(1536)`.
- Isolated PostgreSQL 15.20 + pgvector accepted model-generated DDL and persisted/retrieved a real 1536-dimensional vector; cosine distance was 0.000000. Raw asyncpg executed the database interaction; SQLAlchemy async ORM execution remains unverified in this Python environment because `greenlet` is missing.
- Backend `mvn -q test`: exit 0; 25 unit tests passed and 16 integration tests skipped.
- Corporate website Jest: 5 passed. Both frontend type checks and both production builds exited 0.

## Failed or unverified acceptance

- Guarded PostgreSQL RLS integration: exit 1. On a fresh uniquely named disposable database, Flyway applied migrations through V29 then V30 failed because the function `apply_rls_context(boolean, uuid, uuid, uuid, uuid, uuid, uuid, text, text, boolean)` does not exist. No RLS policy or isolation assertions ran. The owned disposable container was stopped after the run.
- Isolated Keycloak 24.0.2 OIDC/JWKS token validation: passed with a disposable realm/service-account client; actual JWKS fetch, protected route 200, and cross-tenant route 403. Authorization-code/PKCE and production realm configuration remain unverified.
- Production FastAPI application middleware/end-to-end boot: not verified. `import app.main` in the current interpreter failed with `ModuleNotFoundError: No module named 'redis'`; Redis is declared in `pyproject.toml` but is absent from this interpreter.
- Spring integration/security tests: 16 skipped; the dedicated RLS suite failed at migration.
- A read-only corporate public-page E2E subset was attempted: 2 failures, both local navigation timeouts. Full E2E and security scans remain unrun. Audit database persistence and backend/frontend API contract tests were not run.
- Python logging: the original historical stack trace is absent. A new HTTP regression run reproduced `TypeError: Logger._log() got an unexpected keyword argument 'error'` in `app.core.auth` when invalid JWT handling used structured keyword arguments with stdlib logging. The code now uses structlog and the invalid-token HTTP regression tests pass. Historical identity of the original incident cannot be asserted without its original trace.

## Runtime versions

Windows 11; Python 3.14.3; Maven 3.9.16; Java 21.0.13; Node 24.13.0; Docker Engine 29.9.3; PostgreSQL 15.20 in disposable pgvector container.

No live service, unknown database, Keycloak realm, shared container, or production deployment was changed. No existing database was cleaned. The only containers stopped were uniquely named disposable containers created for these tests.
