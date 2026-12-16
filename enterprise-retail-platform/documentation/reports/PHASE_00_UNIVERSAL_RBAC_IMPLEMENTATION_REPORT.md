# Universal RBAC Implementation Report

Status: IMPLEMENTED WITH PRODUCTION LIMITATIONS

## Implemented

### Backend enforcement

- Hardened active role resolution to require matching user and role tenants.
- Hardened active role resolution to reject inactive users.
- Hardened cross-store permission resolution to reject inactive users.
- Added store and inventory route scope checks for store-specific reads and adjustments.
- Preserved the existing centralized `AuthorizationService` and `@authz` enforcement model.
- Preserved PostgreSQL RLS as the final database isolation boundary.

### Authorization registry

Added Flyway migration `V34__universal_authorization_registry.sql` with:

- Authorization modules and submodules.
- Authorization resources and actions.
- Permission-to-resource/action registry.
- Role hierarchy foundation.
- Versioned authorization policy and policy-binding foundations.
- Role version history.
- Authorization decision logs.
- Tenant RLS policies and application-role grants.

The migration seeds core retail modules and resources and registers existing permissions where resource/action combinations match.

### Frontend

- Removed frontend static role-to-permission expansion from the shared permission store.
- Preserved backend-provided permissions from `/api/auth/me` and `/api/auth/permissions` as the frontend source of authorization data.
- Frontend permission checks remain visibility aids only; backend route and database enforcement remain authoritative.

## Verification

Executed:

- `mvn -q -Dtest=TenantStoreIsolationAndRbacUnitTests test`
- `npm test -- --runInBand` in `frontend/web-app`
- Backend security test families covering tenant/RBAC and identity resolution

Results:

- Targeted RBAC unit tests passed.
- Web-app permission/authentication tests passed: 4 tests.
- Backend security test families passed.

## Remaining production work

The existing CMS controller still contains many hardcoded role checks and should be migrated to stable permission identifiers.

The universal registry currently provides schema and seed foundations; CRUD APIs and administrative workflows are not yet complete.

Role hierarchy evaluation and policy binding evaluation are represented in the schema but are not yet implemented as runtime authorization rules.

Store and inventory route scope enforcement now includes store checks, but every mutation and export route should be inventoried and verified before production approval.

Role and permission revocation still require live-cache/revocation-SLA testing in the deployed environment.

Keycloak role synchronization, tenant claim configuration, Authorization Code + PKCE, MFA, and independent penetration testing remain subject to separate verification.

## Production readiness

The implementation strengthens the existing RBAC and adds reusable registry foundations, but completion cannot be reported until the remaining route inventory, runtime hierarchy/policy evaluation, live revocation tests, independent security review, and migration verification are complete.
