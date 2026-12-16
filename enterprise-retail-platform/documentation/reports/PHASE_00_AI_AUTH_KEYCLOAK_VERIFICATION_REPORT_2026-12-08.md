# AI Authentication API and Keycloak Verification ? 2026-12-08

## HTTP endpoint tests

Added `ai-service/app/tests/test_auth_api.py`. The tests mount the actual audit and conversation routers and use FastAPI dependency overrides for a local JWKS provider. They sign real RS256 tokens with a test RSA key and exercise the production JWT dependency and router behavior.

Command: `python -m pytest -q tests/test_auth_api.py` from `ai-service/app` ? exit 0; 8 passed. Covered missing bearer, malformed JWT, expired token, wrong issuer, wrong audience, missing tenant, accepted valid token, and cross-tenant conversation denial.

The implementation now extracts bearer credentials through `HTTPBearer`, uses python-jose's supported JWK constructor, exposes the authenticated subject dependency, and uses structlog consistently. Missing/invalid JWT paths return 401.

## Isolated Keycloak execution

A separate ephemeral Keycloak 24.0.2 container on localhost:8082 was configured with a disposable `g10-test` realm, service-account client, audience mapper, and hardcoded test-only tenant claim. A Keycloak-minted RS256 token was validated by the service's real `JWKSClient`, which fetched the live realm key set. The token carried issuer `http://localhost:8082/realms/g10-test`, audience `retail-platform` (and Keycloak's `account` audience), a subject, and tenant `tenant-g10`. The actual audit router returned 200; the conversation router denied a tenant-other record with 403. The one-off integration exited 0. The test-only Keycloak container was stopped afterward; the existing Keycloak instance was untouched.

This check used client credentials; it did not execute the Authorization Code + PKCE browser flow, validate the production realm export, or test key rotation. No application endpoint uses `require_role` or `require_scope`; role/scope enforcement therefore remains an implementation gap for routes that require it. The standalone router tests do not exercise the outer service API-key middleware. `app.main` could not be imported in the current interpreter because the declared Redis package is not installed there.

Live/isolated Keycloak authentication, production middleware boot, actual role/scope policy coverage, and tenant membership validation against PostgreSQL remain unverified.
