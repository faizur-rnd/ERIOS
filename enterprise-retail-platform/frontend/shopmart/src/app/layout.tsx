import type { Metadata, Viewport } from "next";
import { Manrope, Noto_Naskh_Arabic, JetBrains_Mono } from "next/font/google";
import "./globals.css";
import { Providers } from "./providers";

const manrope = Manrope({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700", "800"],
  variable: "--font-manrope",
  display: "swap",
});

const notoNaskhArabic = Noto_Naskh_Arabic({
  subsets: ["arabic"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-noto-naskh-arabic",
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  variable: "--font-jetbrains-mono",
  display: "swap",
});

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#FFF9F5" },
    { media: "(prefers-color-scheme: dark)", color: "#201B1B" },
  ],
  width: "device-width",
  initialScale: 1,
  maximumScale: 5,
};

export const metadata: Metadata = {
  metadataBase: new URL(
    process.env.NEXT_PUBLIC_SITE_URL || "https://shopmart.example.com",
  ),
  title: {
    default: "ShopMart | Your Everyday Marketplace",
    template: "%s | ShopMart",
  },
  description:
    "ShopMart - Discover a world of products across fashion, electronics, home, lifestyle, specialty, and beauty. Fast delivery, easy returns.",
  keywords: [
    "ShopMart",
    "e-commerce",
    "online shopping",
    "marketplace",
    "fashion",
    "electronics",
    "home goods",
    "lifestyle",
  ],
  authors: [{ name: "ShopMart" }],
  creator: "ShopMart",
  publisher: "ShopMart",
  robots: {
    index: true,
    follow: true,
  },
  openGraph: {
    type: "website",
    locale: "en_US",
    url: "/",
    siteName: "ShopMart",
    title: "ShopMart | Your Everyday Marketplace",
    description:
      "Discover a world of products across fashion, electronics, home, lifestyle, specialty, and beauty.",
    images: [],
  },
  twitter: {
    card: "summary_large_image",
    title: "ShopMart | Your Everyday Marketplace",
    description: "Fast delivery, easy returns, great prices.",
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
  return (
    <html lang="ar" dir="rtl" data-theme="shopmart" suppressHydrationWarning>
      <head>
        <link rel="dns-prefetch" href="https://www.googletagmanager.com" />
        <link rel="dns-prefetch" href="https://www.google-analytics.com" />
      </head>
      <body
        className={`${notoNaskhArabic.variable} ${manrope.variable} ${jetbrainsMono.variable} font-sans antialiased bg-shop-app text-shop-heading`}
      >
        <a
          href="#main-content"
          className="sr-only focus:not-sr-only focus:absolute focus:start-4 focus:top-4 focus:z-[100] focus:rounded-md focus:bg-shop-brand-primary focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-white"
        >
          تخط إلى المحتوى الرئيسي
        </a>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}