"use client";

import { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { loginWithCredentials } from "@/lib/cmsAuth";

function AdminLoginForm() {
  const router = useRouter();
  const params = useSearchParams();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      await loginWithCredentials(username, password);
      const rawNext = params.get("next") ?? "/admin/dashboard";
      const safeNext = rawNext.startsWith("/") && !rawNext.startsWith("//") ? rawNext : "/admin/dashboard";
      router.replace(safeNext);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Login failed. Please check your credentials.";
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="grid min-h-screen place-items-center bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <div className="w-full max-w-md p-8">
        <div className="mb-8 text-center">
          <h1 className="text-2xl font-bold tracking-tight">Command Centre Login</h1>
          <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">Sign in to access the CMS administration interface</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="username" className="block text-sm font-medium mb-1.5">Username or Email</label>
            <input
              id="username"
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm"
              placeholder="Enter your username or email"
              required
            />
          </div>

          <div>
            <label htmlFor="password" className="block text-sm font-medium mb-1.5">Password</label>
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm"
              placeholder="Enter your password"
              required
            />
          </div>

          {error && (
            <div className="rounded-md bg-[var(--corp-error-10)] border border-[var(--corp-error-30)] px-3 py-2 text-sm text-[var(--corp-error)]">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-md bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[#17232d] hover:bg-[var(--corp-accent-hover,#986347)] disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {loading ? "Signing in..." : "Sign In"}
          </button>
        </form>

        <div className="mt-6 text-center text-xs text-[var(--corp-secondary,#77838e)]">
          <p>Native IAM authentication</p>
        </div>
      </div>
    </main>
  );
}

export default function AdminLoginPage() {
  return <Suspense fallback={<main className="grid min-h-screen place-items-center">Loading…</main>}><AdminLoginForm /></Suspense>;
}
