"use client";

import { Suspense, useEffect, useState } from "react";
import { useSearchParams } from "next/navigation";
import Link from "next/link";
import { completeCorporateLogin } from "@/lib/corporateOidc";

function CallbackHandler() {
  const params = useSearchParams();
  const [error, setError] = useState("");
  useEffect(() => {
    const code = params.get("code");
    const state = params.get("state");
    if (params.get("error")) { setError("Sign in was cancelled or rejected by the identity provider."); return; }
    if (!code || !state) { setError("The sign-in response was incomplete. Please try again."); return; }
    let active = true;
    completeCorporateLogin(code, state)
      .then((destination) => { if (active) window.location.replace(destination); })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Sign in failed. Please try again."); });
    return () => { active = false; };
  }, [params]);

  return <main className="grid min-h-screen place-items-center bg-[var(--corp-background,#f3f1ed)] px-5 text-[var(--corp-heading,#263442)]"><div className="max-w-md rounded-2xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#fff)] p-8 text-center shadow-sm">{error ? <><h1 className="text-xl font-semibold">Unable to sign in</h1><p role="alert" className="mt-3 text-sm text-[var(--corp-body,#59636d)]">{error}</p><Link href="/auth/login" className="mt-6 inline-flex rounded-md bg-[var(--corp-deep-slate,#263746)] px-5 py-2.5 text-sm font-semibold text-white">Try again</Link></> : <p className="text-sm">Verifying your identity and access…</p>}</div></main>;
}

export default function AuthCallbackPage() {
  return <Suspense fallback={<main className="grid min-h-screen place-items-center">Verifying sign in…</main>}><CallbackHandler /></Suspense>;
}
