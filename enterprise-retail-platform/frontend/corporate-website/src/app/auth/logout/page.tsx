"use client";

import { useEffect } from "react";
import { endCorporateSession } from "@/lib/corporateOidc";

export default function LogoutPage() {
  useEffect(() => endCorporateSession(), []);
  return <main className="grid min-h-screen place-items-center bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]"><p className="text-sm">Signing out securely…</p></main>;
}
