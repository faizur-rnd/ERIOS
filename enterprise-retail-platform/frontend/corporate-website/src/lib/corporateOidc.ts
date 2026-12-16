import axios from "axios";
import { clearSession, saveSession, type CmsAuthSession, type CmsAuthUser } from "@/lib/cmsAuth";

const TRANSACTION_KEY = "corporate_oidc_transaction";
const ID_TOKEN_KEY = "corporate_oidc_id_token";
const ROLE_CMS = ["CMS_ADMIN", "CMS_EDITOR", "CMS_REVIEWER", "CMS_PUBLISHER", "BUSINESS_MANAGER", "BRAND_MANAGER", "TENANT_ADMIN", "PLATFORM_SUPER_ADMIN", "SUPER_ADMIN", "ADMIN"];
const ROLE_CORPORATE = ["CORPORATE_ADMIN", "GROUP_ADMIN", "STAFF", "CORPORATE_STAFF"];
const ROLE_STORE = ["STORE_OWNER", "STORE_MANAGER", "STORE_EMPLOYEE", "REGIONAL_MANAGER", "COUNTRY_MANAGER"];

type OidcTransaction = { state: string; verifier: string; adminNext?: string };
type IdentityResponse = { data?: CmsAuthUser & { status?: string; permissions?: string[] } };

function issuer(): string {
  const base = (process.env.NEXT_PUBLIC_KEYCLOAK_URL || "http://localhost:8081").replace(/\/$/, "");
  const realm = process.env.NEXT_PUBLIC_KEYCLOAK_REALM || "retail-platform";
  return `${base}/realms/${encodeURIComponent(realm)}/protocol/openid-connect`;
}

function clientId(): string {
  return process.env.NEXT_PUBLIC_KEYCLOAK_CORPORATE_CLIENT_ID || "corporate-website";
}

function randomString(bytes = 32): string {
  const data = crypto.getRandomValues(new Uint8Array(bytes));
  return Array.from(data, (value) => value.toString(16).padStart(2, "0")).join("");
}

async function challenge(verifier: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
  return btoa(String.fromCharCode(...new Uint8Array(digest)))
    .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

export function startCorporateLogin(adminNext?: string): void {
  const verifier = randomString(48);
  const state = randomString();
  const safeAdminNext = adminNext && /^\/admin(?:\/|$)/.test(adminNext) && !adminNext.startsWith("//")
    ? adminNext : undefined;
  const transaction: OidcTransaction = { state, verifier, adminNext: safeAdminNext };
  sessionStorage.setItem(TRANSACTION_KEY, JSON.stringify(transaction));
  void challenge(verifier).then((codeChallenge) => {
    const url = new URL(`${issuer()}/auth`);
    url.search = new URLSearchParams({
      client_id: clientId(),
      redirect_uri: `${window.location.origin}/auth/callback`,
      response_type: "code",
      scope: "openid profile email",
      state,
      code_challenge: codeChallenge,
      code_challenge_method: "S256",
    }).toString();
    window.location.assign(url.toString());
  });
}

export async function completeCorporateLogin(code: string, state: string): Promise<string> {
  const raw = sessionStorage.getItem(TRANSACTION_KEY);
  sessionStorage.removeItem(TRANSACTION_KEY);
  if (!raw) throw new Error("Your sign-in session expired. Please try again.");
  const transaction = JSON.parse(raw) as OidcTransaction;
  if (!state || state !== transaction.state) throw new Error("Sign-in state validation failed.");

  const redirectUri = `${window.location.origin}/auth/callback`;
  const tokenResponse = await axios.post<{
    access_token: string; expires_in: number; id_token?: string; refresh_token?: string;
  }>(`${issuer()}/token`, new URLSearchParams({
    grant_type: "authorization_code",
    client_id: clientId(),
    code,
    redirect_uri: redirectUri,
    code_verifier: transaction.verifier,
  }), { headers: { "Content-Type": "application/x-www-form-urlencoded" } });

  const accessToken = tokenResponse.data.access_token;
  if (!accessToken) throw new Error("Keycloak did not return an access token.");
  const identityResponse = await axios.get<IdentityResponse>("/api/auth/me", {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  const user = identityResponse.data?.data;
  if (!user || user.status?.toUpperCase() !== "ACTIVE") {
    throw new Error("Your account is not active or is not approved for this application.");
  }

  const roles = (user.roles ?? []).map((role) => role.replace(/^ROLE_/, "").toUpperCase());
  const session: CmsAuthSession = {
    accessToken,
    expiresAt: Date.now() + Math.max(tokenResponse.data.expires_in ?? 0, 0) * 1000,
    user: { ...user, roles } as CmsAuthUser,
    permissions: user.permissions ?? [],
  };
  saveSession(session);
  if (tokenResponse.data.id_token) sessionStorage.setItem(ID_TOKEN_KEY, tokenResponse.data.id_token);
  return destinationFor(roles, transaction.adminNext);
}

function destinationFor(roles: string[], adminNext?: string): string {
  if (roles.includes("PLATFORM_SUPER_ADMIN") || roles.includes("PLATFORM_AUDITOR") || roles.includes("SUPER_ADMIN")) {
    if (process.env.NEXT_PUBLIC_PLATFORM_ADMIN_URL) {
      return configuredDestination(process.env.NEXT_PUBLIC_PLATFORM_ADMIN_URL, "/auth/access");
    }
    if (!ROLE_CMS.some((role) => roles.includes(role))) return "/auth/access";
  }
  if (roles.includes("CORPORATE_ADMIN")) {
    if (process.env.NEXT_PUBLIC_CORPORATE_PORTAL_URL) {
      return configuredDestination(process.env.NEXT_PUBLIC_CORPORATE_PORTAL_URL, "/auth/access");
    }
    if (!ROLE_CMS.some((role) => roles.includes(role))) return "/auth/access";
  }
  if (ROLE_CMS.some((role) => roles.includes(role))) return adminNext || "/admin/dashboard";
  if (ROLE_CORPORATE.some((role) => roles.includes(role))) return configuredDestination(process.env.NEXT_PUBLIC_CORPORATE_PORTAL_URL, "/auth/access");
  if (ROLE_STORE.some((role) => roles.includes(role))) return configuredDestination(process.env.NEXT_PUBLIC_STORE_PORTAL_URL, "/auth/access");
  if (roles.includes("CUSTOMER")) return configuredDestination(process.env.NEXT_PUBLIC_CUSTOMER_ACCOUNT_URL, "/account");
  return "/auth/access";
}

function configuredDestination(value: string | undefined, fallback: string): string {
  if (!value) return fallback;
  try {
    const url = new URL(value, window.location.origin);
    if (url.origin === window.location.origin) return `${url.pathname}${url.search}${url.hash}`;
    if (url.protocol === "https:" || (url.protocol === "http:" && url.hostname === "localhost")) return url.toString();
  } catch { /* invalid application destination falls back to the local access page */ }
  return fallback;
}

export function endCorporateSession(): void {
  const idToken = sessionStorage.getItem(ID_TOKEN_KEY);
  sessionStorage.removeItem(ID_TOKEN_KEY);
  clearSession();
  const url = new URL(`${issuer()}/logout`);
  url.search = new URLSearchParams({
    client_id: clientId(),
    post_logout_redirect_uri: `${window.location.origin}/`,
    ...(idToken ? { id_token_hint: idToken } : {}),
  }).toString();
  window.location.assign(url.toString());
}
