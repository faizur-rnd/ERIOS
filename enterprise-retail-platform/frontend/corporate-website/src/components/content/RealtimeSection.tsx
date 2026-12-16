"use client";

import { useCallback, useEffect, useState, type ReactNode } from "react";
import { contentApi } from "@/lib/contentApi";
import type { ContentSection } from "@/types/content";

interface Props {
  pageId: string;
  sectionId: string;
  locale: string;
  children: (section: ContentSection | null, loading: boolean) => ReactNode;
}

export function RealtimeSection({
  pageId,
  sectionId,
  locale,
  children,
}: Props) {
  const [section, setSection] = useState<ContentSection | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const result = await contentApi.getSection(pageId, sectionId, locale);
      setSection(result);
    } catch {
      setSection(null);
    } finally {
      setLoading(false);
    }
  }, [pageId, sectionId, locale]);

  useEffect(() => {
    load();
    const unsubscribe = contentApi.subscribe(
      pageId,
      [sectionId],
      (updated) => {
        setSection(updated);
      },
    );
    return unsubscribe;
  }, [pageId, sectionId, locale, load]);

  return <>{children(section, loading)}</>;
}
