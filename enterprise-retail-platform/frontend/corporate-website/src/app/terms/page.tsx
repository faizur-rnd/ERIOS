import type { Metadata } from "next";
import {
  LegalPageLayout,
  type LegalSection,
} from "@/components/legal/LegalPageLayout";

export const metadata: Metadata = {
  title: "Terms and Conditions",
  description:
    "The terms governing your use of the Retail Corp website and services.",
  alternates: { canonical: "/terms" },
  openGraph: {
    title: "Terms and Conditions | Retail Corp",
    description:
      "The terms governing your use of the Retail Corp website and services.",
    url: "/terms",
  },
};

const sections: LegalSection[] = [
  {
    id: "website-use",
    title: "1. Website Use",
    paragraphs: [
      "By accessing or using this website, you agree to these Terms and Conditions. If you do not agree, please do not use the website.",
      "We may update these terms from time to time. The version published on this page applies from the date shown above.",
    ],
  },
  {
    id: "intellectual-property",
    title: "2. Intellectual Property",
    paragraphs: [
      "The content, design, and materials on this website are owned by or licensed to Retail Corp and are protected by applicable intellectual property laws.",
      "You may not reproduce, distribute, or use our intellectual property without prior written permission, except as permitted by law.",
    ],
  },
  {
    id: "permitted-use",
    title: "3. Permitted Use",
    paragraphs: ["You may use this website for lawful purposes, including:"],
    list: [
      "Learning about our organisation, capabilities, and opportunities.",
      "Contacting us with genuine enquiries.",
      "Applying for roles through the application process.",
    ],
  },
  {
    id: "prohibited-use",
    title: "4. Prohibited Use",
    paragraphs: ["You must not:"],
    list: [
      "Use the website for unlawful or fraudulent purposes.",
      "Attempt to gain unauthorised access to systems or data.",
      "Introduce malicious code or interfere with the website's operation.",
      "Scrape, harvest, or misuse content or personal information.",
      "Infringe the rights of Retail Corp or any third party.",
    ],
  },
  {
    id: "third-party-links",
    title: "5. Third-Party Links",
    paragraphs: [
      "This website may contain links to third-party websites. We provide these links for convenience and do not control or endorse their content.",
      "You should review the terms and privacy policies of any third-party website you visit.",
    ],
  },
  {
    id: "disclaimers",
    title: "6. Disclaimers",
    paragraphs: [
      "The content on this website is provided for general information. While we aim to keep information accurate and current, we make no warranty that it is complete, accurate, or suitable for any particular purpose.",
      "To the extent permitted by law, we exclude all warranties relating to the website and its content.",
    ],
    note: "TO BE REVIEWED BY LEGAL: Confirm disclaimers and any mandatory consumer or local law provisions.",
  },
  {
    id: "limitation-of-liability",
    title: "7. Limitation of Liability",
    paragraphs: [
      "To the extent permitted by law, Retail Corp will not be liable for any indirect, incidental, special, or consequential loss arising from your use of this website.",
      "Nothing in these terms excludes liability that cannot be excluded by law.",
    ],
    note: "TO BE REVIEWED BY LEGAL: Confirm the liability position for each operating jurisdiction.",
  },
  {
    id: "changes",
    title: "8. Changes to Terms",
    paragraphs: [
      "We may update these terms to reflect changes in our website, services, or legal obligations. Continued use of the website after changes are published constitutes acceptance of the updated terms.",
    ],
  },
  {
    id: "contact",
    title: "9. Contact Details",
    paragraphs: [
      "If you have questions about these terms, please use the contact form on this website or the verified contact details published by the organisation.",
    ],
  },
];

export default function TermsPage() {
  return (
    <LegalPageLayout
      title="Terms and Conditions"
      description="The terms governing your use of our website and services."
      lastUpdated="December 2026"
      sections={sections}
    />
  );
}
