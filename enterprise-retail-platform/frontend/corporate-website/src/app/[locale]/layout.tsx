import React from "react";
import { isRtlLocale, isValidLocale, SUPPORTED_LOCALES, type Locale } from "@/lib/i18n";
import { LocaleDocumentSync } from "@/components/common/LocaleDocumentSync";

export function generateStaticParams() {
  return SUPPORTED_LOCALES.map((locale) => ({ locale }));
}

export default async function LocaleLayout({
  children,
  params,
}: {
  children: React.ReactNode;
  params: Promise<{ locale: string }>;
}) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isValidLocale(rawLocale) ? rawLocale : "en";
  const dir = isRtlLocale(locale) ? "rtl" : "ltr";

  return (
    <div lang={locale} dir={dir} className="min-h-screen">
      <LocaleDocumentSync locale={locale} dir={dir} />
      {children}
    </div>
  );
}
