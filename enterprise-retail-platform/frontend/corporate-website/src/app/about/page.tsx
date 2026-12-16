import type { Metadata } from "next";
import {
  Award,
  CheckCircle2,
  Compass,
  Handshake,
  Leaf,
  Lightbulb,
  ShieldCheck,
  Target,
  Users,
  type LucideIcon,
} from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { AccentCTA } from "@/components/content/AccentCTA";
import { CardGrid } from "@/components/layout/CardGrid";
import {
  ABOUT_SECTIONS,
  ABOUT_VALUES,
  APPROACH_STEPS,
  getSection,
} from "@/lib/siteContent";

export const metadata: Metadata = {
  title: "About Us",
  description:
    "Learn about Retail Corp: our story, purpose, vision, mission, values, and approach to creating lasting value.",
  alternates: { canonical: "/about" },
  openGraph: {
    title: "About Retail Corp",
    description:
      "Our story, purpose, and commitment to excellence, innovation, and responsible growth.",
    url: "/about",
  },
};

const icons: Record<string, LucideIcon> = {
  award: Award,
  lightbulb: Lightbulb,
  shield: ShieldCheck,
  handshake: Handshake,
  leaf: Leaf,
  users: Users,
  check: CheckCircle2,
};

const hero = getSection(ABOUT_SECTIONS, "about-hero");
const intro = getSection(ABOUT_SECTIONS, "about-intro");
const story = getSection(ABOUT_SECTIONS, "about-story");
const vision = getSection(ABOUT_SECTIONS, "about-vision");
const mission = getSection(ABOUT_SECTIONS, "about-mission");
const values = getSection(ABOUT_SECTIONS, "about-values");
const approach = getSection(ABOUT_SECTIONS, "about-approach");
const cta = getSection(ABOUT_SECTIONS, "about-cta");

const introParagraphs = (intro.body ?? "").split("\n\n");
const storyParagraphs = (story.body ?? "").split("\n\n");

export default function AboutPage() {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{
              backgroundImage:
                "url('https://images.unsplash.com/photo-1497366216548-37526070297c?auto=format&fit=crop&w=1920&q=80')",
            }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: "About" }]}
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
            <div>
              <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
                {intro.title}
              </h2>
            </div>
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
          <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
            <div>
              <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
                {story.title}
              </h2>
            </div>
            <div>
              {storyParagraphs.map((paragraph) => (
                <p
                  key={paragraph.slice(0, 40)}
                  className="mb-4 text-lg leading-relaxed text-[var(--corp-body,#59636d)] last:mb-0"
                >
                  {paragraph}
                </p>
              ))}
              <div className="mt-6 rounded-lg border border-dashed border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5 text-sm text-[var(--corp-body,#59636d)]">
                Company history, founding information, and milestone details are
                published only after verification.
              </div>
            </div>
          </div>
        </SectionWrapper>

        <SectionWrapper>
          <div className="grid gap-6 md:grid-cols-2">
            <article className="rounded-lg border border-[var(--corp-border,#e5e3df)] border-t-4 border-t-[var(--corp-accent,#b77d5b)] bg-[var(--corp-surface,#ffffff)] p-8">
              <Compass
                className="h-8 w-8 text-[var(--corp-primary,#34495e)]"
                aria-hidden="true"
              />
              <h2 className="mt-5 text-2xl font-bold tracking-tight">
                {vision.title}
              </h2>
              <p className="mt-3 text-lg text-[var(--corp-body,#59636d)]">
                {vision.body}
              </p>
            </article>
            <article className="rounded-lg border border-[var(--corp-border,#e5e3df)] border-t-4 border-t-[var(--corp-accent,#b77d5b)] bg-[var(--corp-surface,#ffffff)] p-8">
              <Target
                className="h-8 w-8 text-[var(--corp-primary,#34495e)]"
                aria-hidden="true"
              />
              <h2 className="mt-5 text-2xl font-bold tracking-tight">
                {mission.title}
              </h2>
              <p className="mt-3 text-lg text-[var(--corp-body,#59636d)]">
                {mission.body}
              </p>
            </article>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              {values.title}
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              {values.body}
            </p>
          </div>
          <CardGrid cols="3" className="mt-12">
            {ABOUT_VALUES.map((value) => {
              const Icon = icons[value.icon] ?? Award;
              return (
                <article
                  key={value.title}
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                >
                  <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-corp-accent-15 text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                    <Icon className="h-6 w-6" aria-hidden="true" />
                  </div>
                  <h3 className="text-xl font-semibold">{value.title}</h3>
                  <p className="mt-2 text-[var(--corp-body,#59636d)]">
                    {value.description}
                  </p>
                </article>
              );
            })}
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
          <ol className="mt-12 grid gap-6 md:grid-cols-2 lg:grid-cols-4">
            {APPROACH_STEPS.map((step, index) => (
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
