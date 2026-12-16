# Identity Provider Abstraction

Status: DESIGN — to be implemented in Stage C.

## 1. Goal

Applications integrate through a single identity contract. The native provider and the Keycloak adapter both implement it. Provider-specific logic never leaks into controllers or the frontend.

## 2. SPI (Java)

```java
public interface IdentityProvider {
    String id();                                   // "keycloak" | "native"
    boolean isEnabled();
    TokenResponse authenticate(String username, String password);
    TokenResponse refresh(String refreshToken);
    void logout(String subject, String sessionId);
    JwtDecoder jwtDecoder();                        // issuer/audience/JWKS validated
    ProviderClaims validate(String rawToken);       // returns verified claims
    Optional<ExternalIdentity> resolveSubject(String subject);
    Map<String,Object> claimMapping();
}
```

Supporting types:
- `TokenResponse` (access, refresh, expiresIn, tokenType)
- `ExternalIdentity` (subject, email, displayName, rawClaims)
- `ProviderClaims` (subject, issuer, audience, expiry, tenantHint, rolesHint)

## 3. Configuration

```yaml
app:
  identity:
    provider: keycloak        # keycloak | native
    keycloak:
      issuer-uri: ${SPRING_SECURITY_OAUTH2_ISSUER_URI}
      jwk-set-uri: ${SPRING_SECURITY_OAUTH2_JWK_SET_URI}
      client-id: ${...}
      # secret only server-side, never in frontend bundles
```

## 4. Mapping and authorization contract

1. `IdentityMappingService` resolves external subject → `User.externalId` via the hardened `resolve_active_user_identity` function.
2. Unknown, inactive, suspended, or unapproved users are denied.
3. The **application DB** determines permissions, store memberships, tenant scope, and approval state. No RBAC inside IAM.
4. Every store-scoped request revalidates membership server-side; browser-provided tenant/store IDs are selectors only.

## 5. Frontend contract

- Public clients use Authorization Code + PKCE S256.
- The frontend knows only issuer, client id, redirect URI, scopes.
- No client secret in the browser bundle.
- `/api/auth/me` returns the resolved local user + permissions.

## 6. Acceptance criteria

- [ ] A single `IdentityProvider` bean is selected by config.
- [ ] Existing Keycloak login/refresh/me continues to work unchanged.
- [ ] Swapping provider requires config only (proven by a test double).
- [ ] Unknown/inactive/suspended subjects are denied.
- [ ] No provider-specific code outside adapters.
- [ ] No secrets or tokens in logs.

## 7. Current state

No SPI exists; Keycloak calls are embedded in `auth/**`. Stage C introduces the interface and wraps current behavior without changing external contracts.
