import type { Metadata } from "next";
import {
  LegalPageLayout,
  type LegalSection,
} from "@/components/legal/LegalPageLayout";

export const metadata: Metadata = {
  title: "Privacy Policy",
  description:
    "How Retail Corp collects, uses, and protects personal information.",
  alternates: { canonical: "/privacy" },
  openGraph: {
    title: "Privacy Policy | Retail Corp",
    description:
      "How Retail Corp collects, uses, and protects personal information.",
    url: "/privacy",
  },
};

const sections: LegalSection[] = [
  {
    id: "introduction",
    title: "1. Introduction",
    paragraphs: [
      "This Privacy Policy explains how Retail Corp collects, uses, and protects personal information when you visit this website, contact us, or apply for a role.",
      "We are committed to handling personal information responsibly and in line with applicable data protection laws. This page is a structured draft and must be reviewed and approved by legal counsel before publication.",
    ],
  },
  {
    id: "information-collected",
    title: "2. Information Collected",
    paragraphs: [
      "We may collect the following categories of personal information:",
    ],
    list: [
      "Contact details you provide, such as your name, email address, and telephone number.",
      "The content of enquiries, messages, and correspondence you send to us.",
      "Recruitment information, including your CV, cover letter, and application details.",
      "Technical information such as browser type, device type, and pages visited.",
      "Your cookie preferences and related choices.",
    ],
  },
  {
    id: "how-information-is-used",
    title: "3. How Information is Used",
    paragraphs: ["We use personal information to:"],
    list: [
      "Respond to enquiries and provide information about our organisation.",
      "Process and assess job applications.",
      "Operate, maintain, and improve this website.",
      "Meet legal, regulatory, and compliance obligations.",
      "Communicate with you where you have given consent or where we have a legitimate interest.",
    ],
  },
  {
    id: "cookies",
    title: "4. Cookies and Tracking",
    paragraphs: [
      "We use essential cookies to make this website work. With your permission, we may also use preference, analytics, and marketing cookies.",
      "You can manage your choices at any time through the cookie banner or the Cookie Policy page.",
    ],
    note: "TO BE REVIEWED BY LEGAL: Confirm the specific cookies, providers, and consent mechanism in use before publication.",
  },
  {
    id: "data-sharing",
    title: "5. Data Sharing",
    paragraphs: [
      "We do not sell personal information. We may share information with service providers who support our operations, where required by law, or with your consent.",
      "Where we share information with service providers, we expect them to apply appropriate confidentiality and security protections.",
    ],
    note: "TO BE REVIEWED BY LEGAL: List actual categories of recipients and any cross-border transfer mechanisms.",
  },
  {
    id: "data-security",
    title: "6. Data Security",
    paragraphs: [
      "We apply appropriate technical and organisational measures to protect personal information against unauthorised access, alteration, disclosure, or destruction.",
      "No method of transmission or storage is completely secure. We review our safeguards regularly and respond to incidents in line with applicable obligations.",
    ],
  },
  {
    id: "data-retention",
    title: "7. Data Retention",
    paragraphs: [
      "We retain personal information only for as long as necessary for the purposes described in this policy, or as required by law.",
    ],
    note: "TO BE REVIEWED BY LEGAL: Define retention periods for each category of personal information.",
  },
  {
    id: "user-rights",
    title: "8. User Rights",
    paragraphs: [
      "Depending on your jurisdiction, you may have rights in relation to your personal information, including:",
    ],
    list: [
      "Access to the personal information we hold about you.",
      "Correction of inaccurate or incomplete information.",
      "Deletion of personal information in certain circumstances.",
      "Restriction of, or objection to, certain processing.",
      "Portability of information you have provided.",
      "Withdrawal of consent where processing is based on consent.",
      "Complaint to a relevant supervisory authority.",
    ],
  },
  {
    id: "contact",
    title: "9. Contact Information",
    paragraphs: [
      "If you have questions about this Privacy Policy or how we handle personal information, please use the contact form on this website or the verified contact details published by the organisation.",
    ],
  },
];

export default function PrivacyPage() {
  return (
    <LegalPageLayout
      title="Privacy Policy"
      description="How we collect, use, and protect personal information."
      lastUpdated="December 2026"
      sections={sections}
    />
  );
}
