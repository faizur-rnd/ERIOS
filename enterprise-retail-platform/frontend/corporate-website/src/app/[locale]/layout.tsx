import React from "react";
import { isRtlLocale, isValidLocale, type Locale } from "@/lib/i18n";
import { LocaleDocumentSync } from "@/components/common/LocaleDocumentSync";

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
