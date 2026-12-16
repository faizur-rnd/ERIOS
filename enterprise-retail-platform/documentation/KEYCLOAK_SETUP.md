# Corporate website Keycloak client

The public corporate website uses the `corporate-website` public OIDC client. It uses Authorization Code Flow with PKCE S256; it has no client secret and disables direct access grants and implicit flow.

Configure these client values in the deployed Keycloak realm:

- Client ID: `corporate-website`
- Valid redirect URIs: `<corporate-site-origin>/auth/callback`
- Valid post-logout redirect URIs: `<corporate-site-origin>/`
- Web origins: the exact corporate site origin
- PKCE code challenge method: `S256`

The checked-in realm export includes localhost and `gulfretail.ai` origins. Add the exact staging or production origins used by each deployment; do not use wildcard production redirect URIs.

Frontend build variables:

- `NEXT_PUBLIC_KEYCLOAK_URL`: Keycloak base URL reachable by the visitor's browser, for example `https://identity.example.com`
- `NEXT_PUBLIC_KEYCLOAK_REALM`: realm name; defaults to `retail-platform`
- `NEXT_PUBLIC_KEYCLOAK_CORPORATE_CLIENT_ID`: client ID; defaults to `corporate-website`
- `NEXT_PUBLIC_PLATFORM_ADMIN_URL`: optional trusted destination for platform super admins and auditors
- `NEXT_PUBLIC_CORPORATE_PORTAL_URL`: optional trusted destination for corporate staff/admin identities
- `NEXT_PUBLIC_STORE_PORTAL_URL`: optional trusted destination for store owner/manager identities
- `NEXT_PUBLIC_CUSTOMER_ACCOUNT_URL`: optional trusted destination for customers; defaults to this site's `/account`

After Keycloak returns an authorization code, the website validates state, exchanges the code with the PKCE verifier, then sends the access token to the backend `/api/auth/me` endpoint. That endpoint must resolve the subject to an active local application user and supplies the application roles used to choose a destination. The login `next` parameter is honored only for users whom the backend identifies with an authorized CMS role, and only for same-site `/admin` paths.
