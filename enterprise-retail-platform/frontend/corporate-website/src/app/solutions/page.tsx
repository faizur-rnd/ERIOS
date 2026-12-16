import type { Metadata } from "next";
import {
  Award,
  Lightbulb,
  ShieldCheck,
  Users,
  type LucideIcon,
} from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { AccentCTA } from "@/components/content/AccentCTA";
import { CardGrid } from "@/components/layout/CardGrid";
import { SolutionCard } from "@/components/cards/SolutionCard";
import {
  SOLUTIONS,
  SOLUTIONS_SECTIONS,
  SOLUTION_APPROACH,
  getSection,
} from "@/lib/siteContent";

export const metadata: Metadata = {
  title: "Solutions",
  description:
    "Discover the expertise, capabilities, and services that support Retail Corp's commitment to excellence.",
  alternates: { canonical: "/solutions" },
  openGraph: {
    title: "Solutions | Retail Corp",
    description:
      "Expertise, capabilities, and services that support progress and excellence.",
    url: "/solutions",
  },
};

const icons: Record<string, LucideIcon> = {
  award: Award,
  lightbulb: Lightbulb,
  shield: ShieldCheck,
  users: Users,
};

const hero = getSection(SOLUTIONS_SECTIONS, "solutions-hero");
const intro = getSection(SOLUTIONS_SECTIONS, "solutions-intro");
const directory = getSection(SOLUTIONS_SECTIONS, "solutions-directory");
const approach = getSection(SOLUTIONS_SECTIONS, "solutions-approach");
const cta = getSection(SOLUTIONS_SECTIONS, "solutions-cta");

const introParagraphs = (intro.body ?? "").split("\n\n");

export default function SolutionsPage() {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{
              backgroundImage:
                "url('https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?auto=format&fit=crop&w=1920&q=80')",
            }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: "Solutions" }]}
              className="text-white/80"
            />
            <div className="mt-8 max-w-3xl">
              <h1 className="text-4xl font-medium leading-tight text-white md:text-6xl">
                {hero.title}
              </h1>
              <p className="mt-6 text-xl text-white/85 md:text-2xl">
                {hero.body}
              </p>
            </div>
          </div>
        </section>

        <SectionWrapper>
          <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              {intro.title}
            </h2>
            <div>
              {introParagraphs.map((paragraph) => (
                <p
                  key={paragraph.slice(0, 40)}
                  className="mb-4 text-lg leading-relaxed text-[var(--corp-body,#59636d)] last:mb-0"
                >
                  {paragraph}
                </p>
              ))}
            </div>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              {directory.title}
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {directory.body}
            </p>
          </div>
          <CardGrid cols="3" className="mt-12">
            {SOLUTIONS.map((solution) => (
              <SolutionCard
                key={solution.slug}
                imageUrl={solution.imageUrl}
                title={solution.title}
                description={solution.shortDescription}
                capability={solution.capability}
                href={`/solutions/${solution.slug}`}
              />
            ))}
          </CardGrid>
        </SectionWrapper>

        <SectionWrapper>
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              {approach.title}
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {approach.body}
            </p>
          </div>
          <CardGrid cols="2" gap="6" className="mt-12 lg:grid-cols-4">
            {SOLUTION_APPROACH.map((item) => {
              const Icon = icons[item.icon] ?? Award;
              return (
                <article
                  key={item.title}
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                >
                  <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-corp-accent-15 text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                    <Icon className="h-6 w-6" aria-hidden="true" />
                  </div>
                  <h3 className="text-lg font-semibold">{item.title}</h3>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {item.description}
                  </p>
                </article>
              );
            })}
          </CardGrid>
        </SectionWrapper>

        <SectionWrapper bg="primary">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              {cta.title}
            </h2>
            <p className="mt-4 text-lg text-white/80">{cta.body}</p>
            {cta.ctaHref && cta.ctaLabel ? (
              <AccentCTA
                href={cta.ctaHref}
                label={cta.ctaLabel}
                className="mt-8"
              />
            ) : null}
          </div>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
