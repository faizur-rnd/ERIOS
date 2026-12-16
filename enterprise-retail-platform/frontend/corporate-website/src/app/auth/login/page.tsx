"use client";

import { useEffect } from "react";
import { useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { startCorporateLogin } from "@/lib/corporateOidc";

function LoginRedirect() {
  const params = useSearchParams();
  useEffect(() => {
    startCorporateLogin(params.get("next") ?? undefined);
  }, [params]);
  return <main className="grid min-h-screen place-items-center bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]"><p className="text-sm">Redirecting to secure sign in…</p></main>;
}

export default function LoginPage() {
  return <Suspense fallback={<main className="grid min-h-screen place-items-center">Loading…</main>}><LoginRedirect /></Suspense>;
}
