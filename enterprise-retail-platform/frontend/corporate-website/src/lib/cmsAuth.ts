"use client";

import axios from "axios";
import { cmsAdminApi } from "@/lib/cmsApi";

export type CmsRole =
  | "CMS_ADMIN"
  | "CMS_EDITOR"
  | "CMS_REVIEWER"
  | "CMS_PUBLISHER"
  | "BUSINESS_MANAGER"
  | "BRAND_MANAGER"
  | "TENANT_ADMIN"
  | "PLATFORM_SUPER_ADMIN"
  | "SUPER_ADMIN"
  | "ADMIN"
  | "ANALYST";

export const ALL_CMS_ROLES: CmsRole[] = [
  "CMS_ADMIN",
  "CMS_EDITOR",
  "CMS_REVIEWER",
  "CMS_PUBLISHER",
  "BUSINESS_MANAGER",
  "BRAND_MANAGER",
  "TENANT_ADMIN",
  "PLATFORM_SUPER_ADMIN",
  "SUPER_ADMIN",
  "ADMIN",
  "ANALYST",
];

export interface CmsAuthUser {
  id?: string;
  username: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  roles?: string[];
  tenantId?: string;
}

export interface CmsAuthSession {
  accessToken: string;
  expiresAt: number;
  user: CmsAuthUser;
  permissions: string[];
}

// Keep access tokens strictly in module memory rather than Web Storage;
// session persistence across page reloads uses the HttpOnly refresh_token cookie.
let inMemorySession: CmsAuthSession | null = null;
let pendingRefresh: Promise<CmsAuthSession | null> | null = null;

function decodeJwtRoles(token: string): string[] {
  try {
    const parts = token.split(".");
    if (parts.length < 2) return [];
    const payload = JSON.parse(atob(parts[1].replace(/-/g, "+").replace(/_/g, "/")));
    const realmRoles: string[] = Array.isArray(payload?.realm_access?.roles)
      ? payload.realm_access.roles
      : [];
    const directRoles: string[] = Array.isArray(payload?.roles) ? payload.roles : [];
    return Array.from(new Set([...realmRoles, ...directRoles])).map((r) =>
      r.replace(/^ROLE_/, ""),
    );
  } catch {
    return [];
  }
}

export function getStoredSession(): CmsAuthSession | null {
  return inMemorySession;
}

export function saveSession(session: CmsAuthSession): void {
  inMemorySession = session;
  cmsAdminApi.setToken(session.accessToken);
}

export function clearSession(): void {
  inMemorySession = null;
  cmsAdminApi.setToken(null);
}

export function isSessionExpired(session: CmsAuthSession): boolean {
  return Date.now() >= session.expiresAt - 15_000;
}

export function getUserRoles(session: CmsAuthSession | null): string[] {
  if (!session) return [];
  const fromUser = Array.isArray(session.user?.roles) ? session.user.roles : [];
  const fromJwt = decodeJwtRoles(session.accessToken);
  return Array.from(
    new Set([...fromUser, ...fromJwt].map((r) => r.replace(/^ROLE_/, ""))),
  );
}

export function hasAnyCmsRole(
  session: CmsAuthSession | null,
  allowed: CmsRole[] = ALL_CMS_ROLES,
): boolean {
  const roles = getUserRoles(session);
  return allowed.some((role) => roles.includes(role));
}

export async function loginWithCredentials(
  username: string,
  password: string,
  totp?: string,
): Promise<CmsAuthSession> {
  const res = await axios.post<{
    data: {
      accessToken: string;
      expiresIn?: number;
      user: CmsAuthUser;
      permissions?: string[];
    };
  }>(
    "/api/auth/login",
    {
      username,
      password,
      ...(totp ? { totp } : {}),
    },
    { withCredentials: true },
  );

  const payload = res.data.data;
  const expiresInSec = payload.expiresIn ?? 900;
  const session: CmsAuthSession = {
    accessToken: payload.accessToken,
    expiresAt: Date.now() + expiresInSec * 1000,
    user: {
      ...payload.user,
      roles: Array.from(
        new Set([
          ...(payload.user?.roles ?? []),
          ...decodeJwtRoles(payload.accessToken),
        ]),
      ),
    },
    permissions: payload.permissions ?? [],
  };

  if (!hasAnyCmsRole(session)) {
    throw new Error("Your account does not have CMS access permissions.");
  }

  saveSession(session);
  return session;
}

export async function refreshCmsSession(): Promise<CmsAuthSession | null> {
  if (pendingRefresh) {
    return pendingRefresh;
  }

  pendingRefresh = (async () => {
    const existing = inMemorySession;
    try {
      const res = await axios.post<{
        data: { accessToken: string; expiresIn?: number; user?: CmsAuthUser; permissions?: string[] };
      }>("/api/auth/refresh", {}, { withCredentials: true });
      const payload = res.data.data;
      if (!payload?.accessToken) {
        clearSession();
        return null;
      }
      const next: CmsAuthSession = {
        accessToken: payload.accessToken,
        expiresAt: Date.now() + (payload.expiresIn ?? 900) * 1000,
        user: payload.user
          ? {
              ...payload.user,
              roles: Array.from(
                new Set([
                  ...(payload.user.roles ?? []),
                  ...decodeJwtRoles(payload.accessToken),
                ]),
              ),
            }
          : existing?.user ?? {
              username: "cms-user",
              roles: decodeJwtRoles(payload.accessToken),
            },
        permissions: payload.permissions ?? existing?.permissions ?? [],
      };
      saveSession(next);
      return next;
    } catch {
      clearSession();
      return null;
    } finally {
      pendingRefresh = null;
    }
  })();

  return pendingRefresh;
}

export async function logoutCmsSession(): Promise<void> {
  const session = inMemorySession;
  try {
    await axios.post(
      "/api/auth/logout",
      {},
      {
        headers: session?.accessToken ? { Authorization: `Bearer ${session.accessToken}` } : undefined,
        withCredentials: true,
      },
    );
  } catch {
    // Best-effort server logout
  } finally {
    clearSession();
  }
}
