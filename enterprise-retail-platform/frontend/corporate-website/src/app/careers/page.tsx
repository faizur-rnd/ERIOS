import type { Metadata } from "next";
import {
  CheckCircle2,
  Cpu,
  Handshake,
  Lightbulb,
  Users,
  type LucideIcon,
} from "lucide-react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";
import { AccentCTA } from "@/components/content/AccentCTA";
import { CardGrid } from "@/components/layout/CardGrid";
import { CareersBrowser } from "@/components/careers/CareersBrowser";
import { WORKPLACE_VALUES } from "@/lib/siteContent";

export const metadata: Metadata = {
  title: "Careers",
  description:
    "Build your future with Retail Corp. Explore opportunities to grow, contribute, and create meaningful progress.",
  alternates: { canonical: "/careers" },
  openGraph: {
    title: "Careers | Retail Corp",
    description:
      "Join a team that values ideas, encourages growth, and works together to create meaningful progress.",
    url: "/careers",
  },
};

const icons: Record<string, LucideIcon> = {
  handshake: Handshake,
  lightbulb: Lightbulb,
  users: Users,
  check: CheckCircle2,
  cpu: Cpu,
};

export default function CareersPage() {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="relative isolate overflow-hidden bg-[var(--corp-deep-slate,#263746)]">
          <div
            className="absolute inset-0 bg-cover bg-center bg-no-repeat"
            style={{
              backgroundImage:
                "url('https://images.unsplash.com/photo-1521737604893-d14cc237f11d?auto=format&fit=crop&w=1920&q=80')",
            }}
            aria-hidden="true"
          />
          <div
            className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.8)] to-[rgba(38,55,70,0.4)]"
            aria-hidden="true"
          />
          <div className="container relative py-20 md:py-28">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: "Careers" }]}
              className="text-white/80"
            />
            <div className="mt-8 max-w-3xl">
              <h1 className="text-4xl font-medium leading-tight text-white md:text-6xl">
                Build Your Future With Us
              </h1>
              <p className="mt-6 text-xl text-white/85 md:text-2xl">
                Be part of a team that values talent, encourages growth, and
                believes in creating meaningful progress.
              </p>
            </div>
          </div>
        </section>

        <SectionWrapper>
          <div className="grid gap-10 lg:grid-cols-[0.9fr_1.1fr] lg:items-start">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Grow With Purpose
            </h2>
            <div>
              <p className="text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
                People are central to our success. We aim to create an
                environment where individuals can contribute fully, develop
                their capabilities, and do meaningful work.
              </p>
              <p className="mt-4 text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
                We value thoughtful collaboration, continuous learning, and the
                shared commitment that comes from working towards a common
                purpose.
              </p>
            </div>
          </div>
        </SectionWrapper>

        <SectionWrapper bg="muted">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Workplace Values
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              The principles that shape how we work together.
            </p>
          </div>
          <CardGrid cols="3" gap="6" className="mt-12">
            {WORKPLACE_VALUES.map((value) => {
              const Icon = icons[value.icon] ?? Users;
              return (
                <article
                  key={value.title}
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                >
                  <div className="mb-4 inline-flex h-12 w-12 items-center justify-center rounded-lg bg-corp-accent-15 text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
                    <Icon className="h-6 w-6" aria-hidden="true" />
                  </div>
                  <h3 className="text-lg font-semibold">{value.title}</h3>
                  <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                    {value.description}
                  </p>
                </article>
              );
            })}
          </CardGrid>
        </SectionWrapper>

        <CareersBrowser />

        <SectionWrapper bg="primary">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">
              Your Next Opportunity Starts Here
            </h2>
            <p className="mt-4 text-lg text-white/80">
              Explore current openings and take the next step in your career.
            </p>
            <AccentCTA
              href="#opportunities"
              label="View Open Positions"
              className="mt-8"
            />
          </div>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
