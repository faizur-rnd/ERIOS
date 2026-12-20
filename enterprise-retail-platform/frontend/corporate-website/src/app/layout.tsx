import type { Metadata, Viewport } from "next";
import { Noto_Naskh_Arabic } from "next/font/google";
import "@fontsource/manrope/400.css";
import "@fontsource/manrope/500.css";
import "@fontsource/manrope/600.css";
import "@fontsource/manrope/700.css";
import "@fontsource/manrope/800.css";
import "@fontsource/jetbrains-mono/400.css";
import "@fontsource/jetbrains-mono/500.css";
import "@fontsource/jetbrains-mono/600.css";
import "@fontsource/jetbrains-mono/700.css";
const notoNaskhArabic = Noto_Naskh_Arabic({
  subsets: ["arabic"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-noto-naskh-arabic",
  display: "swap",
});
import "./globals.css";
import { Providers } from "./providers";
import { CookieConsent } from "@/components/privacy/CookieConsent";

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#F3F1ED" },
    { media: "(prefers-color-scheme: dark)", color: "#17232D" },
  ],
  width: "device-width",
  initialScale: 1,
  maximumScale: 5,
};

export const metadata: Metadata = {
  metadataBase: new URL(
    process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai",
  ),
  title: {
    default: "Retail Corp | Building a Stronger Tomorrow",
    template: "%s | Retail Corp",
  },
  description:
    "Retail Corp is a corporate organisation focused on purposeful leadership, operational excellence, innovation, and long-term value.",
  keywords: [
    "Retail Corp",
    "corporate website",
    "solutions",
    "insights",
    "careers",
    "operational excellence",
    "responsible growth",
  ],
  authors: [{ name: "Retail Corp" }],
  creator: "Retail Corp",
  publisher: "Retail Corp",
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      "max-video-preview": -1,
      "max-image-preview": "large",
      "max-snippet": -1,
    },
  },
  openGraph: {
    type: "website",
    locale: "en_US",
    url: "/",
    siteName: "Retail Corp",
    title: "Retail Corp | Building a Stronger Tomorrow",
    description:
      "Retail Corp is a corporate organisation focused on purposeful leadership, operational excellence, innovation, and long-term value.",
    images: [],
  },
  twitter: {
    card: "summary_large_image",
    title: "Retail Corp | Building a Stronger Tomorrow",
    description:
      "Purposeful leadership, operational excellence, and long-term value.",
    images: [],
  },
  icons: {
    icon: "/favicon.ico",
    shortcut: "/favicon-16x16.png",
    apple: "/apple-touch-icon.png",
  },
  manifest: "/site.webmanifest",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const siteUrl = process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai";

  return (
    <html lang="en" data-theme="corporate" suppressHydrationWarning>
      <head>
        <link rel="icon" href="/favicon.svg" type="image/svg+xml" />
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{
            __html: JSON.stringify({
              "@context": "https://schema.org",
              "@type": "Organization",
              name: "Retail Corp",
              url: siteUrl,
              logo: `${siteUrl}/images/logo.svg`,
            }).replace(/</g, "\\u003c"),
          }}
        />
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{
            __html: JSON.stringify({
              "@context": "https://schema.org",
              "@type": "WebSite",
              name: "Retail Corp",
              url: siteUrl,
              potentialAction: {
                "@type": "SearchAction",
                target: {
                  "@type": "EntryPoint",
                  urlTemplate: `${siteUrl}/en/search?q={search_term_string}`,
                },
                "query-input": "required name=search_term_string",
              },
            }).replace(/</g, "\\u003c"),
          }}
        />
      </head>
      <body className={`${notoNaskhArabic.variable} font-sans antialiased`}>
        <a
          href="#main-content"
          className="sr-only focus:not-sr-only focus:absolute focus:start-4 focus:top-4 focus:z-[100] focus:rounded-md focus:bg-[var(--corp-accent,#b77d5b)] focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-[var(--corp-dark-background,#17232d)]"
        >
          Skip to main content
        </a>
        <Providers>
          {children}
          <CookieConsent />
        </Providers>
      </body>
    </html>
  );
}
