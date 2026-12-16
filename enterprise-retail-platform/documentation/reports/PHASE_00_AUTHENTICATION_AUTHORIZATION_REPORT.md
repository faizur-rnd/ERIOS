# Phase 00 Authentication and Authorization Report

## Status: NOT APPROVED

The codebase has an existing Keycloak integration, a local user with `externalId`, DB role/permission structures, and JWT-based resource-server configuration. No live Keycloak configuration was inspected. Local configuration is not production evidence.

Prior source reconciliation found that `KeycloakService.syncUser` maps the Keycloak subject to `User.externalId` during sync, while ordinary `/me` resolution can fall back to Keycloak userinfo and synchronization. The authentication converter produces Spring `JwtAuthenticationToken`, whose principal remains a `Jwt`; filters/expressions that test the principal as a custom `JwtPrincipal` may therefore not see the intended identity. Local UUID must remain the application/RLS identity, resolved through a controlled lookup by external subject.

Tenant claim shape and issuer/audience requirements are deployment-specific and unknown. The checked-in realm export is not live configuration and has no verified tenant mapper. Existing role assignment provenance is unknown; manual grants must be preserved until individual assignments are proven Keycloak-managed.

No identity, revocation, inactive-user, route authorization, or role-sync tests were executed. Implementation remains blocked on an approved bootstrap lookup and tenant/membership contract, followed by code and integration verification.


## Dated AI service HTTP verification ? 2026-12-08

Eight FastAPI router-level tests passed using test RSA keys and an in-process JWKS dependency override. They cover missing bearer, malformed/expired JWT, wrong issuer/audience, missing tenant, valid token, and cross-tenant conversation denial. The live Keycloak OIDC/JWKS integration remains unverified. No AI endpoint currently wires `require_role` or `require_scope`; role/scope authorization coverage remains a gap. See `PHASE_00_AI_AUTH_KEYCLOAK_VERIFICATION_REPORT_2026-12-08.md`.


## Dated isolated Keycloak execution ? 2026-12-08

An ephemeral Keycloak 24.0.2 realm minted a service-account RS256 token. The application fetched its live JWKS and validated issuer, audience, subject, and tenant claim; the audit endpoint returned 200 and cross-tenant conversation access returned 403. The dedicated container was stopped afterward. This verifies the JWKS token-validation path only; the Authorization Code + PKCE flow, production realm/client configuration, and role/scope enforcement remain unverified. See `PHASE_00_AI_AUTH_KEYCLOAK_VERIFICATION_REPORT_2026-12-08.md`.
