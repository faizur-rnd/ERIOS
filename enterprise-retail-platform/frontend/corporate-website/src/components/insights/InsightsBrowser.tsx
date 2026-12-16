"use client";

import { useMemo, useState } from "react";
import { InsightCard } from "@/components/cards/InsightCard";
import type { InsightContent } from "@/lib/siteContent";

const PAGE_SIZE = 6;

export function InsightsBrowser({ articles }: { articles: InsightContent[] }) {
  const categories = useMemo(
    () => ["All", ...Array.from(new Set(articles.map((item) => item.category)))],
    [articles],
  );
  const [category, setCategory] = useState("All");
  const [page, setPage] = useState(0);

  const filtered = useMemo(
    () =>
      category === "All"
        ? articles
        : articles.filter((item) => item.category === category),
    [articles, category],
  );

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const safePage = Math.min(page, totalPages - 1);
  const visible = filtered.slice(
    safePage * PAGE_SIZE,
    safePage * PAGE_SIZE + PAGE_SIZE,
  );

  const selectCategory = (next: string) => {
    setCategory(next);
    setPage(0);
  };

  return (
    <section aria-labelledby="latest-insights-heading">
      <div className="flex flex-col gap-6 md:flex-row md:items-end md:justify-between">
        <div>
          <h2
            id="latest-insights-heading"
            className="text-3xl font-bold tracking-tight md:text-4xl"
          >
            Latest Insights
          </h2>
          <p className="mt-3 text-lg text-[var(--corp-body,#59636d)]">
            Browse by category to find perspectives relevant to you.
          </p>
        </div>
        <div
          className="flex flex-wrap gap-2"
          role="group"
          aria-label="Filter insights by category"
        >
          {categories.map((item) => (
            <button
              key={item}
              type="button"
              onClick={() => selectCategory(item)}
              aria-pressed={category === item}
              className={`rounded-full border px-4 py-2 text-sm font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] ${
                category === item
                  ? "border-[var(--corp-primary,#34495e)] bg-[var(--corp-primary,#34495e)] text-[var(--corp-on-dark,#ffffff)]"
                  : "border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] text-[var(--corp-body,#59636d)] hover:border-[var(--corp-accent,#b77d5b)]"
              }`}
            >
              {item}
            </button>
          ))}
        </div>
      </div>

      {visible.length === 0 ? (
        <p className="mt-10 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 text-[var(--corp-body,#59636d)]">
          No insights are available in this category yet.
        </p>
      ) : (
        <div className="mt-10 grid grid-cols-1 gap-8 md:grid-cols-2 lg:grid-cols-3">
          {visible.map((insight) => (
            <InsightCard
              key={insight.slug}
              imageUrl={insight.imageUrl}
              category={insight.category}
              date={insight.date}
              title={insight.title}
              description={insight.summary}
              href={`/insights/${insight.slug}`}
            />
          ))}
        </div>
      )}

      {totalPages > 1 ? (
        <nav
          className="mt-10 flex items-center justify-center gap-4"
          aria-label="Insights pagination"
        >
          <button
            type="button"
            onClick={() => setPage((current) => Math.max(0, current - 1))}
            disabled={safePage === 0}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)] disabled:cursor-not-allowed disabled:opacity-50"
          >
            Previous
          </button>
          <span className="text-sm text-[var(--corp-body,#59636d)]">
            Page {safePage + 1} of {totalPages}
          </span>
          <button
            type="button"
            onClick={() =>
              setPage((current) => Math.min(totalPages - 1, current + 1))
            }
            disabled={safePage >= totalPages - 1}
            className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)] disabled:cursor-not-allowed disabled:opacity-50"
          >
            Next
          </button>
        </nav>
      ) : null}
    </section>
  );
}
