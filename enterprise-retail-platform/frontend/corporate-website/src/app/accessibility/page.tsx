import type { Metadata } from "next";
import Link from "next/link";
import {
  LegalPageLayout,
  type LegalSection,
} from "@/components/legal/LegalPageLayout";

export const metadata: Metadata = {
  title: "Accessibility Statement",
  description:
    "Retail Corp's commitment to accessibility, the standards we target, and how to give feedback.",
  alternates: { canonical: "/accessibility" },
  openGraph: {
    title: "Accessibility Statement | Retail Corp",
    description:
      "Our commitment to accessibility, the standards we target, and how to give feedback.",
    url: "/accessibility",
  },
};

const sections: LegalSection[] = [
  {
    id: "commitment",
    title: "1. Accessibility Commitment",
    paragraphs: [
      "Retail Corp is committed to making this website usable by as many people as possible, including people with disabilities.",
      "We consider accessibility throughout design, development, and content updates, and we welcome feedback that helps us improve.",
    ],
  },
  {
    id: "standards",
    title: "2. Accessibility Standards Targeted",
    paragraphs: [
      "We aim to meet the Web Content Accessibility Guidelines (WCAG) 2.2 at Level AA as a practical target for this website.",
      "This is a target, not a claim of certification. We review the site against these guidelines and address issues as they are identified.",
    ],
    note: "We do not claim certification against WCAG or any other standard. Verification should be completed before any certification statement is published.",
  },
  {
    id: "known-limitations",
    title: "3. Known Limitations",
    paragraphs: [
      "Some content or functionality may not yet fully meet our target standard. Known limitations are reviewed and addressed as part of ongoing improvement.",
    ],
    list: [
      "Third-party content or embedded services may have accessibility limitations outside our control.",
      "Some older documents or media may not yet be available in accessible formats.",
      "Complex data visualisations may require alternative formats on request.",
    ],
  },
  {
    id: "feedback",
    title: "4. Feedback Mechanism",
    paragraphs: [
      "If you encounter an accessibility barrier, please tell us. Include the page, a description of the issue, and the assistive technology or browser you are using where possible.",
      "You can contact us through the contact form and we will review your feedback.",
    ],
  },
  {
    id: "contact",
    title: "5. Contact Details",
    paragraphs: [
      "For accessibility feedback, please use the contact form on this website or the verified contact details published by the organisation.",
    ],
  },
];

export default function AccessibilityPage() {
  return (
    <LegalPageLayout
      title="Accessibility Statement"
      description="Our commitment to accessible design and how to give feedback."
      lastUpdated="December 2026"
      sections={sections}
      reviewLabel="DRAFT — VERIFY BEFORE PUBLICATION"
      reviewText="This statement describes current intentions and targets. It should be verified against the site's actual accessibility status before publication."
    >
      <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6">
        <h2 className="text-xl font-bold tracking-tight">
          Share accessibility feedback
        </h2>
        <p className="mt-2 text-[var(--corp-body,#59636d)]">
          We welcome reports of accessibility barriers and will review them as
          part of our ongoing improvement work.
        </p>
        <Link
          href="/contact"
          className="mt-4 inline-flex items-center justify-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
        >
          Contact us
        </Link>
      </div>
    </LegalPageLayout>
  );
}
