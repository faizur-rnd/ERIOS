import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { InsightsBrowser } from "@/components/insights/InsightsBrowser";
import { INSIGHTS } from "@/lib/siteContent";
import { formatDate } from "@/lib/utils";

export const metadata: Metadata = {
  title: "Insights",
  description:
    "Ideas, updates, and perspectives that reflect Retail Corp's commitment to progress and excellence.",
  alternates: { canonical: "/insights" },
  openGraph: {
    title: "Insights | Retail Corp",
    description:
      "Ideas, updates, and perspectives on progress and excellence.",
    url: "/insights",
  },
};

export default function InsightsPage() {
  const featured = INSIGHTS[0];

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{
              backgroundImage:
                "url('https://images.unsplash.com/photo-1504384308090-c894fdcc538d?auto=format&fit=crop&w=1920&q=80')",
            }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: "Insights" }]}
              className="text-white/80"
            />
            <div className="mt-8 max-w-3xl">
              <h1 className="text-4xl font-medium leading-tight text-white md:text-6xl">
                Insights and Perspectives
              </h1>
              <p className="mt-6 text-xl text-white/85 md:text-2xl">
                Ideas, updates, and perspectives that reflect our commitment to
                progress and excellence.
              </p>
            </div>
          </div>
        </section>

        <SectionWrapper bg="surface">
          <article className="grid overflow-hidden rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] lg:grid-cols-2">
            <Link
              href={`/insights/${featured.slug}`}
              className="relative block min-h-[16rem] overflow-hidden bg-[var(--corp-sage,#e9eef1)]"
              tabIndex={-1}
              aria-hidden="true"
            >
              <Image
                src={featured.imageUrl}
                alt=""
                fill
                priority
                sizes="(min-width: 1024px) 50vw, 100vw"
                className="object-cover"
              />
            </Link>
            <div className="flex flex-col justify-center p-8 md:p-10">
              <div className="mb-4 flex flex-wrap items-center gap-3 text-xs">
                <span className="inline-block rounded-full bg-corp-accent-15 px-3 py-1 font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                  Featured
                </span>
                <span className="inline-block rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1 font-medium text-[var(--corp-body,#59636d)]">
                  {featured.category}
                </span>
                <time
                  dateTime={featured.date}
                  className="text-[var(--corp-secondary,#77838e)]"
                >
                  {formatDate(featured.date, "en-US", { timeZone: "UTC" })}
                </time>
              </div>
              <h2 className="text-2xl font-bold tracking-tight md:text-3xl">
                <Link
                  href={`/insights/${featured.slug}`}
                  className="transition-colors hover:text-[var(--corp-primary,#34495e)] dark:hover:text-[var(--corp-accent-light,#e9dad0)]"
                >
                  {featured.title}
                </Link>
              </h2>
              <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
                {featured.summary}
              </p>
              <Link
                href={`/insights/${featured.slug}`}
                className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]"
              >
                Read Article
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </article>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <InsightsBrowser articles={INSIGHTS} />
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
