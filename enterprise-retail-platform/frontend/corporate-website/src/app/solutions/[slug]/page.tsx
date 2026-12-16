import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { CheckCircle2 } from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { AccentCTA } from "@/components/content/AccentCTA";
import { CardGrid } from "@/components/layout/CardGrid";
import { SolutionCard } from "@/components/cards/SolutionCard";
import { SOLUTIONS, getSolution } from "@/lib/siteContent";

interface Props {
  params: Promise<{ slug: string }>;
}

export function generateStaticParams() {
  return SOLUTIONS.map((solution) => ({ slug: solution.slug }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const solution = getSolution(slug);
  if (!solution) {
    return { title: "Solution Not Found" };
  }
  return {
    title: solution.title,
    description: solution.shortDescription,
    alternates: { canonical: `/solutions/${solution.slug}` },
    openGraph: {
      title: `${solution.title} | Retail Corp`,
      description: solution.shortDescription,
      url: `/solutions/${solution.slug}`,
      images: [{ url: solution.imageUrl }],
    },
  };
}

export default async function SolutionDetailPage({ params }: Props) {
  const { slug } = await params;
  const solution = getSolution(slug);
  if (!solution) {
    notFound();
  }

  const related = SOLUTIONS.filter(
    (item) => item.slug !== solution.slug,
  ).slice(0, 3);

  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{ backgroundImage: `url('${solution.imageUrl}')` }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[
                { label: "Home", href: "/" },
                { label: "Solutions", href: "/solutions" },
                { label: solution.title },
              ]}
              className="text-white/80"
            />
            <div className="mt-8 max-w-3xl">
              <span className="inline-flex rounded-full bg-corp-accent-15 px-3 py-1 text-xs font-medium text-[var(--corp-accent-light,#e9dad0)]">
                {solution.capability}
              </span>
              <h1 className="mt-5 text-4xl font-medium leading-tight text-white md:text-6xl">
                {solution.title}
              </h1>
              <p className="mt-6 text-xl text-white/85 md:text-2xl">
                {solution.shortDescription}
              </p>
            </div>
          </div>
        </section>

        <SectionWrapper>
          <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Overview
            </h2>
            <p className="text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
              {solution.overview}
            </p>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Key capabilities
          </h2>
          <ul className="mt-8 grid gap-4 md:grid-cols-2">
            {solution.capabilities.map((capability) => (
              <li
                key={capability}
                className="flex items-start gap-3 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-4"
              >
                <CheckCircle2
                  className="mt-0.5 h-5 w-5 flex-none text-[var(--corp-primary,#34495e)]"
                  aria-hidden="true"
                />
                <span className="text-[var(--corp-body,#59636d)]">{capability}</span>
              </li>
            ))}
          </ul>
        </SectionWrapper>

        <SectionWrapper>
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Our approach
          </h2>
          <ol className="mt-8 grid gap-6 md:grid-cols-3">
            {solution.approach.map((step, index) => (
              <li
                key={step.title}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
              >
                <span className="inline-flex h-10 w-10 items-center justify-center rounded-full bg-[var(--corp-primary,#34495e)] text-sm font-bold text-[var(--corp-on-dark,#ffffff)]">
                  {index + 1}
                </span>
                <h3 className="mt-4 text-lg font-semibold">{step.title}</h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {step.description}
                </p>
              </li>
            ))}
          </ol>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Benefits and value
          </h2>
          <CardGrid cols="3" gap="6" className="mt-8">
            {solution.benefits.map((benefit) => (
              <article
                key={benefit.title}
                className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
              >
                <h3 className="text-lg font-semibold">{benefit.title}</h3>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  {benefit.description}
                </p>
              </article>
            ))}
          </CardGrid>
        </SectionWrapper>

        <SectionWrapper>
          <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
            Related solutions
          </h2>
          <CardGrid cols="3" className="mt-8">
            {related.map((item) => (
              <SolutionCard
                key={item.slug}
                imageUrl={item.imageUrl}
                title={item.title}
                description={item.shortDescription}
                capability={item.capability}
                href={`/solutions/${item.slug}`}
              />
            ))}
          </CardGrid>
        </SectionWrapper>

        <SectionWrapper bg="primary">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Let&apos;s discuss your requirements
            </h2>
            <p className="mt-4 text-lg text-white/80">
              Speak with our team about your priorities and the outcomes you are
              working towards.
            </p>
            <AccentCTA href="/contact" label="Contact Our Team" className="mt-8" />
          </div>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
