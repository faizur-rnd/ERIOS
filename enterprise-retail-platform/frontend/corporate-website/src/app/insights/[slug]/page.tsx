import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { CardGrid } from "@/components/layout/CardGrid";
import { InsightCard } from "@/components/cards/InsightCard";
import { INSIGHTS, getInsight } from "@/lib/siteContent";
import { formatDate } from "@/lib/utils";

interface Props {
  params: Promise<{ slug: string }>;
}

export function generateStaticParams() {
  return INSIGHTS.map((insight) => ({ slug: insight.slug }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const insight = getInsight(slug);
  if (!insight) {
    return { title: "Insight Not Found" };
  }
  return {
    title: insight.title,
    description: insight.summary,
    alternates: { canonical: `/insights/${insight.slug}` },
    openGraph: {
      type: "article",
      title: `${insight.title} | Retail Corp`,
      description: insight.summary,
      url: `/insights/${insight.slug}`,
      images: [{ url: insight.imageUrl }],
      publishedTime: insight.date,
    },
  };
}

export default async function InsightDetailPage({ params }: Props) {
  const { slug } = await params;
  const insight = getInsight(slug);
  if (!insight) {
    notFound();
  }

  const related = INSIGHTS.filter(
    (item) => item.slug !== insight.slug,
  ).slice(0, 3);

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <article>
          <div className="container py-12 md:py-16">
            <Breadcrumbs
              items={[
                { label: "Home", href: "/" },
                { label: "Insights", href: "/insights" },
                { label: insight.title },
              ]}
              className="text-[var(--corp-secondary,#77838e)]"
            />
            <div className="mx-auto mt-8 max-w-3xl">
              <span className="inline-block rounded-full bg-corp-accent-15 px-3 py-1 text-xs font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                {insight.category}
              </span>
              <h1 className="mt-5 text-4xl font-bold tracking-tight md:text-5xl">
                {insight.title}
              </h1>
              <p className="mt-4 text-sm text-[var(--corp-secondary,#77838e)]">
                Published{" "}
                <time dateTime={insight.date}>
                  {formatDate(insight.date, "en-US", { timeZone: "UTC" })}
                </time>
              </p>
            </div>

            <div className="relative mx-auto mt-10 aspect-[16/9] max-w-5xl overflow-hidden rounded-lg bg-[var(--corp-sage,#e9eef1)]">
              <Image
                src={insight.imageUrl}
                alt=""
                fill
                priority
                sizes="(min-width: 1024px) 1024px, 100vw"
                className="object-cover"
              />
            </div>

            <div className="mx-auto mt-12 max-w-2xl">
              <p className="text-xl leading-relaxed text-[var(--corp-body,#59636d)]">
                {insight.summary}
              </p>
              <div className="mt-10 space-y-10">
                {insight.content.map((block) => (
                  <section key={block.heading ?? block.paragraphs[0]}>
                    {block.heading ? (
                      <h2 className="text-2xl font-bold tracking-tight">
                        {block.heading}
                      </h2>
                    ) : null}
                    <div className="mt-4 space-y-4">
                      {block.paragraphs.map((paragraph) => (
                        <p
                          key={paragraph.slice(0, 40)}
                          className="text-lg leading-relaxed text-[var(--corp-body,#59636d)]"
                        >
                          {paragraph}
                        </p>
                      ))}
                    </div>
                  </section>
                ))}
              </div>

              <Link
                href="/insights"
                className="mt-12 inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]"
              >
                <ArrowLeft className="h-4 w-4" aria-hidden="true" />
                Back to Insights
              </Link>
            </div>
          </div>
        </article>

        <SectionWrapper bg="muted">
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Related insights
          </h2>
          <CardGrid cols="3" className="mt-8">
            {related.map((item) => (
              <InsightCard
                key={item.slug}
                imageUrl={item.imageUrl}
                category={item.category}
                date={item.date}
                title={item.title}
                description={item.summary}
                href={`/insights/${item.slug}`}
              />
            ))}
          </CardGrid>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
