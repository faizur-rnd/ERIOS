import type { ReactNode } from "react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Breadcrumbs } from "@/components/nav/Breadcrumbs";
import { SectionWrapper } from "@/components/content/SectionWrapper";

export interface LegalSection {
  id: string;
  title: string;
  paragraphs?: string[];
  list?: string[];
  note?: string;
}

interface Props {
  title: string;
  description: string;
  lastUpdated: string;
  sections: LegalSection[];
  children?: ReactNode;
  reviewLabel?: string;
  reviewText?: string;
}

export function LegalPageLayout({
  title,
  description,
  lastUpdated,
  sections,
  children,
  reviewLabel = "TO BE REVIEWED BY LEGAL",
  reviewText = "This page provides a structured draft for review. It must be verified and approved by legal counsel before publication.",
}: Props) {
  return (
    <div className="flex min-h-screen flex-col bg-[var(--corp-background,#f3f1ed)] text-[var(--corp-heading,#263442)]">
      <Header />
      <main id="main-content" className="flex-1">
        <section className="border-b border-[var(--corp-border,#e5e3df)] bg-[var(--corp-sage,#e9eef1)]">
          <div className="container py-16 md:py-20">
            <Breadcrumbs
              items={[{ label: "Home", href: "/" }, { label: title }]}
              className="text-[var(--corp-secondary,#77838e)]"
            />
            <h1 className="mt-6 max-w-3xl text-4xl font-bold tracking-tight md:text-5xl">
              {title}
            </h1>
            <p className="mt-4 max-w-2xl text-lg text-[var(--corp-body,#59636d)]">
              {description}
            </p>
            <p className="mt-4 text-sm text-[var(--corp-secondary,#77838e)]">
              Last updated: {lastUpdated}
            </p>
          </div>
        </section>

        <SectionWrapper>
          <div className="mx-auto max-w-3xl">
            <div className="rounded-lg border border-corp-warning-40 bg-corp-warning-10 p-5">
              <h2 className="text-sm font-bold uppercase tracking-[.12em]">
                {reviewLabel}
              </h2>
              <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                {reviewText}
              </p>
            </div>

            <div className="mt-12 space-y-12">
              {sections.map((section) => (
                <section
                  key={section.id}
                  id={section.id}
                  className="scroll-mt-24"
                >
                  <h2 className="text-2xl font-bold tracking-tight">
                    {section.title}
                  </h2>
                  <div className="mt-4 space-y-4">
                    {section.paragraphs?.map((paragraph) => (
                      <p
                        key={paragraph.slice(0, 40)}
                        className="text-lg leading-relaxed text-[var(--corp-body,#59636d)]"
                      >
                        {paragraph}
                      </p>
                    ))}
                    {section.list ? (
                      <ul className="list-disc space-y-2 ps-6 text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
                        {section.list.map((item) => (
                          <li key={item}>{item}</li>
                        ))}
                      </ul>
                    ) : null}
                    {section.note ? (
                      <p className="rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-sage,#e9eef1)] p-4 text-sm text-[var(--corp-body,#59636d)]">
                        {section.note}
                      </p>
                    ) : null}
                  </div>
                </section>
              ))}
            </div>

            {children ? <div className="mt-12">{children}</div> : null}
          </div>
        </SectionWrapper>
      </main>
      <Footer />
    </div>
  );
}
