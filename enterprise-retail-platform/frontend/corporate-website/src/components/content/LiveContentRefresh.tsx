"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";

interface LiveContentRefreshProps {
  isDraftMode?: boolean;
  currentPath?: string;
}

export function LiveContentRefresh({
  isDraftMode = false,
  currentPath = "/en",
}: LiveContentRefreshProps) {
  const router = useRouter();

  useEffect(() => {
    if (typeof window === "undefined" || typeof EventSource === "undefined") {
      return;
    }
    const es = new EventSource("/api/cms/public/stream");
    let errorCount = 0;
    const onUpdate = () => {
      errorCount = 0;
      router.refresh();
    };
    const onError = () => {
      errorCount += 1;
      if (errorCount >= 2 || es.readyState === EventSource.CLOSED) {
        es.close();
      }
    };
    es.addEventListener("content-update", onUpdate);
    es.addEventListener("error", onError);
    return () => {
      es.removeEventListener("content-update", onUpdate);
      es.removeEventListener("error", onError);
      es.close();
    };
  }, [router]);

  if (!isDraftMode) return null;

  return (
    <div className="sticky top-0 z-50 flex items-center justify-between bg-corp-status-warning px-4 py-2 text-xs font-semibold text-corp-heading shadow-sm">
      <span>
        CMS Draft Preview Mode Active — Viewing unpublished or scheduled content.
      </span>
      <a
        href={`/api/disable-draft?redirect=${encodeURIComponent(currentPath)}`}
        className="rounded bg-corp-deep-slate px-2.5 py-1 text-white hover:opacity-90"
      >
        Exit Preview
      </a>
    </div>
  );
}
