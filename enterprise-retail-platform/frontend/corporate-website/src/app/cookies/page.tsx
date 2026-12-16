import type { Metadata } from "next";
import Link from "next/link";
import {
  LegalPageLayout,
  type LegalSection,
} from "@/components/legal/LegalPageLayout";
import { CookieSettingsButton } from "@/components/privacy/CookieSettingsButton";

export const metadata: Metadata = {
  title: "Cookie Policy",
  description:
    "How Retail Corp uses cookies and similar technologies on this website.",
  alternates: { canonical: "/cookies" },
  openGraph: {
    title: "Cookie Policy | Retail Corp",
    description:
      "How Retail Corp uses cookies and similar technologies on this website.",
    url: "/cookies",
  },
};

const sections: LegalSection[] = [
  {
    id: "what-cookies-are",
    title: "1. What Cookies Are",
    paragraphs: [
      "Cookies are small text files stored on your device when you visit a website. They help websites function, remember preferences, and understand how the site is used.",
      "Similar technologies include local storage and pixels. This policy refers to all such technologies as cookies.",
    ],
  },
  {
    id: "essential-cookies",
    title: "2. Essential Cookies",
    paragraphs: [
      "Essential cookies are required for the website to operate securely and reliably. They support core functions such as page navigation, security, and remembering your cookie choice.",
      "These cookies cannot be disabled through our cookie banner.",
    ],
  },
  {
    id: "analytics-cookies",
    title: "3. Analytics Cookies",
    paragraphs: [
      "Analytics cookies help us understand how visitors use the website so we can improve it. They are only used where you have given consent.",
      "We do not currently report specific analytics providers in this draft. Any providers in use will be listed here before publication.",
    ],
    note: "TO BE REVIEWED BY LEGAL: Confirm whether analytics cookies are enabled and list the providers and retention periods.",
  },
  {
    id: "preference-cookies",
    title: "4. Preference Cookies",
    paragraphs: [
      "Preference cookies remember choices you make, such as your theme or region, to provide a more consistent experience. They are used only where you have given consent.",
    ],
  },
  {
    id: "marketing-cookies",
    title: "5. Marketing Cookies",
    paragraphs: [
      "Marketing cookies support campaign measurement and relevant communications. This website does not currently use marketing cookies unless they are enabled and consented to.",
    ],
    note: "TO BE REVIEWED BY LEGAL: State whether marketing cookies are used and identify any providers.",
  },
  {
    id: "cookie-preferences",
    title: "6. Cookie Preferences",
    paragraphs: [
      "You can review and change your cookie choices at any time. Your selection is stored on your device and applied on future visits.",
      "Use the button below to open the cookie settings.",
    ],
  },
  {
    id: "manage-cookies",
    title: "7. How to Manage Cookies",
    paragraphs: [
      "You can also manage cookies through your browser settings. Most browsers allow you to block or delete cookies, although this may affect website functionality.",
      "For more information about how we handle personal information, see our Privacy Policy.",
    ],
  },
];

export default function CookiesPage() {
  return (
    <LegalPageLayout
      title="Cookie Policy"
      description="How we use cookies and similar technologies."
      lastUpdated="December 2026"
      sections={sections}
    >
      <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6">
        <h2 className="text-xl font-bold tracking-tight">Manage your choices</h2>
        <p className="mt-2 text-[var(--corp-body,#59636d)]">
          Open the cookie settings to accept, reject, or customise
          non-essential cookies.
        </p>
        <div className="mt-4 flex flex-wrap items-center gap-4">
          <CookieSettingsButton />
          <Link
            href="/privacy"
            className="text-sm font-medium text-[var(--corp-primary,#34495e)] underline underline-offset-4 dark:text-[var(--corp-accent-light,#e9dad0)]"
          >
            Read the Privacy Policy
          </Link>
        </div>
      </div>
    </LegalPageLayout>
  );
}
