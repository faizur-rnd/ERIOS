"use client";

import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import Link from "next/link";
import { Button } from "@/components/ui/Button";
import { useEffect, useState } from "react";

export default function Error({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
    // Log error to monitoring service in production
    console.error("Application error:", error);
  }, [error]);

  if (!mounted) {
    return null;
  }

  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1 flex items-center justify-center py-20">
        <div className="container mx-auto px-4 text-center">
          <div className="max-w-md mx-auto">
            <div className="mb-8 inline-flex h-20 w-20 items-center justify-center rounded-full bg-corp-error-10 text-corp-status-error">
              <svg className="h-10 w-10" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
              </svg>
            </div>
            <h1 className="text-3xl md:text-4xl font-bold tracking-tight">Something Went Wrong</h1>
            <p className="mt-4 text-lg text-muted-foreground">
              We encountered an unexpected error. Our team has been notified and is working on a fix.
            </p>
            <div className="mt-10 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Button size="lg" onClick={reset}>
                Try Again
              </Button>
              <Link href="/">
                <Button size="lg" variant="outline">Go Home</Button>
              </Link>
            </div>
            <details className="mt-8 text-start">
              <summary className="cursor-pointer text-sm text-muted-foreground hover:text-foreground">
                Technical Details (for support)
              </summary>
              <pre className="mt-4 p-4 text-xs overflow-auto rounded-lg bg-muted text-muted-foreground text-start">
                {error.digest ? `Reference ID: ${error.digest}` : "No reference ID available."}
                {process.env.NODE_ENV !== "production" && error.message ? `\n${error.message}` : ""}
                {process.env.NODE_ENV !== "production" && error.stack ? `\nStack: ${error.stack}` : ""}
              </pre>
            </details>
            <p className="mt-6 text-sm text-muted-foreground">
              If the problem persists, please{" "}
              <Link href="/contact" className="text-primary hover:underline">
                contact support
              </Link>{" "}
              with the details above.
            </p>
          </div>
        </div>
      </main>
      <Footer />
    </div>
  );
}