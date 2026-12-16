# Native IAM Architecture

Status: DRAFT — DESIGN ONLY. Native IdP is **deferred** (owner decision: abstraction + Keycloak adapter now). This document defines the target so the adapter contract can accommodate it later. It is **not** production-ready and must not be presented as such.

## 1. Scope

Target native identity provider supporting:
- Registration, activation, email verification
- Login/logout, password management and recovery
- Multi-factor authentication (TOTP/WebAuthn)
- Secure session management and SSO across our apps
- Token issuance/validation (OAuth2/OIDC)
- Identity administration and security event history
- Brute-force/suspicious-login protections
- Account suspension/deactivation
- Identity federation and external provider configuration

## 2. Non-negotiable principles

1. Use established crypto libraries; never custom crypto or token formats.
2. OAuth 2.0 + OpenID Connect; Authorization Code + PKCE S256 for public clients.
3. Validate signature, issuer, audience, expiry, and time claims.
4. Signing-key rotation via JWKS.
5. Refresh tokens/sessions protected; HttpOnly + SameSite cookies where applicable.
6. Prevent session fixation and replay; CSRF protection where required.
7. Strict redirect-URI allowlist.
8. Rate limits and brute-force protection.
9. Never log passwords, secrets, or tokens.
10. Identity establishes *who*; existing DB RBAC remains authoritative.
11. Provider availability is separated from application authorization.
12. Security audit records for identity events.

## 3. Conceptual module layout (target)

```
identity-platform/
  identity-core/            # domain: users, credentials, sessions, events
  identity-provider/native/ # native IdP implementation
  identity-provider/keycloak/ # adapter (current)
  authentication/           # login, MFA, recovery flows
  oidc/ oauth/              # protocol endpoints
  token-service/            # issuance/validation, JWKS
  session-management/
  mfa/
  identity-federation/
  user-lifecycle/
  security-policy/
  audit-service/
  admin-api/
  integrations/
```
This is a target map, not an instruction to create duplicate modules. The existing Spring monolith hosts the SPI and adapters; a separate service is only justified if operational evidence demands it.

## 4. Data model (target)

- `identity_user` (local canonical id, status, email, external mapping)
- `identity_credential` (hashed passwords; never reversible)
- `identity_mfa_factor`
- `identity_session` (device, IP, rotation, revocation)
- `identity_event` (login, failure, MFA, recovery, admin actions)
- `identity_provider_config` (issuer, client, scopes, claim mapping; secrets in secret store)

## 5. Security gates before production

- Independent security review.
- Penetration tests for auth flows, token handling, recovery, MFA.
- Key-rotation and provider-outage drills.
- Backup/recovery and incident-response runbooks.
- Audit durability policy.
- Documented operational procedures.

## 6. Relationship to Keycloak adapter

Both native and Keycloak providers implement the same `IdentityProvider` SPI and feed the same `IdentityMappingService` and DB RBAC. Swapping providers is configuration, not code.
