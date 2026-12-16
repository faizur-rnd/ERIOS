# Keycloak Federation Design

Status: DESIGN — preserves the existing integration. Do not rename/replace existing values without approval.

## 1. Preserved configuration (verify against deployed environment)

- Client ID: `corporate-website`
- Realm: `retail-platform`
- Flow: Authorization Code + PKCE S256
- Client type: Public (no client secret in browser)
- Implicit flow: Disabled
- Direct access grants: Disabled for the public SPA client
- Callback: `/auth/callback`
- Backend identity resolution: `/api/auth/me`

Evidence: `infrastructure/docker/keycloak/retail-platform-realm.json`; `frontend/corporate-website/src/lib/corporateOidc.ts`; `KEYCLOAK_SETUP.md`.

## 2. Operating modes

**Mode 1 — Native identity (future):** our IAM authenticates; DB RBAC authorizes.

**Mode 2 — External Keycloak (now):** the customer's Keycloak authenticates; our identity gateway validates the external identity; the platform maps the external subject to a local application identity; DB RBAC and store authorization remain authoritative.

## 3. Adapter responsibilities

- Discover issuer metadata and JWKS; cache and rotate keys.
- Validate signature, issuer, audience, expiry.
- Map `sub` → `User.externalId` (deny unknown/inactive).
- Support logout/session coordination where the provider allows.
- Never store provider secrets in the frontend.
- Isolate all Keycloak-specific claims (`realm_access.roles`, etc.) in the adapter.

## 4. Known issues to remediate

| ID | Issue | Evidence | Action |
|---|---|---|---|
| K-1 | Realm users have no `credentials` block → cannot log in | `retail-platform-realm.json:95-148` | Document dev bootstrap or add credentials for local only |
| K-2 | Realm name mismatch (`retail-platform` vs `.env.example` `retail`) | `.env.example:18-19` | Align configuration |
| K-3 | Backend client is public with password grant | realm JSON `retail-platform-backend` | Use confidential client for server-side flows |
| K-4 | Localhost vs container networking | compose | Use `keycloak:8080` inside containers; `localhost:8081` on host |
| K-5 | Reset-password helper unwired | `KeycloakService` | Expose via auth lifecycle endpoint |

## 5. Security requirements

- Production issuer must be reachable over HTTPS and trusted.
- Validate audience explicitly; do not accept tokens from other clients.
- Rate-limit login/refresh; fail closed on Redis outage for auth paths.
- No secrets/tokens in logs.
- Tenant claim (if used) is a hint only; always validate membership in the DB.

## 6. Acceptance criteria

- [ ] `corporate-website` PKCE login → `/auth/callback` → `/api/auth/me` works end-to-end.
- [ ] Invalid/expired/foreign-audience tokens rejected.
- [ ] Unknown/inactive external subjects denied.
- [ ] Provider swap to the SPI does not change the external contract.
