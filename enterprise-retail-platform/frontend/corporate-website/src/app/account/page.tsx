"use client";

import { useEffect, useState } from "react";
import axios from "axios";
import { clearSession, getStoredSession, isSessionExpired, type CmsAuthUser } from "@/lib/cmsAuth";
import { endCorporateSession } from "@/lib/corporateOidc";

export default function CustomerAccountPage() {
  const [user, setUser] = useState<CmsAuthUser | null>(null);
  const [message, setMessage] = useState("Verifying your account…");
  useEffect(() => {
    const session = getStoredSession();
    if (!session || isSessionExpired(session)) {
      clearSession();
      window.location.replace("/auth/login");
      return;
    }
    axios.get<{ data?: CmsAuthUser & { status?: string } }>("/api/auth/me", {
      headers: { Authorization: `Bearer ${session.accessToken}` },
    }).then(({ data }) => {
      const identity = data.data;
      const roles = (identity?.roles ?? []).map((role) => role.replace(/^ROLE_/, "").toUpperCase());
      if (!identity || identity.status?.toUpperCase() !== "ACTIVE" || !roles.includes("CUSTOMER")) {
        setMessage("This account does not have customer account access.");
        return;
      }
      setUser(identity);
    }).catch(() => {
      clearSession();
      window.location.replace("/auth/login");
    });
  }, []);

  return <main className="min-h-screen bg-[var(--corp-background,#f3f1ed)] px-5 py-16 text-[var(--corp-heading,#263442)]"><section className="mx-auto max-w-3xl rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#fff)] p-8 shadow-sm"><div className="flex items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-widest text-[var(--corp-accent,#b77d5b)]">Customer account</p><h1 className="mt-2 text-2xl font-semibold">{user ? `Welcome, ${user.firstName || user.username}` : "Account"}</h1></div><button onClick={endCorporateSession} className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium">Sign out</button></div>{user ? <div className="mt-8 grid gap-4 sm:grid-cols-2"><div className="rounded-lg bg-[var(--corp-background,#f3f1ed)] p-4"><p className="text-xs text-[var(--corp-secondary,#77838e)]">Name</p><p className="mt-1 font-medium">{[user.firstName, user.lastName].filter(Boolean).join(" ") || user.username}</p></div><div className="rounded-lg bg-[var(--corp-background,#f3f1ed)] p-4"><p className="text-xs text-[var(--corp-secondary,#77838e)]">Email</p><p className="mt-1 font-medium">{user.email || "Not provided"}</p></div></div> : <p role="status" className="mt-6 text-sm text-[var(--corp-body,#59636d)]">{message}</p>}</section></main>;
}
