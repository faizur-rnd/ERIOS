"use client";

import React, { useState } from "react";
import { CheckCircle2, Send } from "lucide-react";
import { getDictionary, type Locale } from "@/lib/i18n";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsPublicApi";
import type { BusinessDivisionDto } from "@/types/cms";

interface GccEnquiryFormProps {
  locale: Locale;
  businesses: BusinessDivisionDto[];
  defaultEnquiryType?: string;
}

export function GccEnquiryForm({
  locale,
  businesses,
  defaultEnquiryType = "GENERAL",
}: GccEnquiryFormProps) {
  const dict = getDictionary(locale);
  const [name, setName] = useState("");
  const [company, setCompany] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [countryCode, setCountryCode] = useState("SA");
  const [enquiryType, setEnquiryType] = useState(defaultEnquiryType);
  const [businessId, setBusinessId] = useState("");
  const [subject, setSubject] = useState("");
  const [message, setMessage] = useState("");
  const [consentGiven, setConsentGiven] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [referenceNumber, setReferenceNumber] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!consentGiven) {
      setError(
        locale === "ar"
          ? "يرجى الموافقة على معالجة البيانات قبل الإرسال."
          : "Please confirm data processing consent before submitting.",
      );
      return;
    }

    setSubmitting(true);
    try {
      const res = await cmsPublicApi.submitEnquiry({
        name,
        company: company || undefined,
        email,
        phone: phone || undefined,
        countryCode,
        enquiryType,
        businessId: businessId || undefined,
        subject,
        message,
        consentGiven,
      });
      setReferenceNumber(res.referenceNumber);
    } catch {
      setError(
        locale === "ar"
          ? "تعذر إرسال الاستفسار حالياً. يرجى المحاولة مرة أخرى."
          : "Unable to submit enquiry at this time. Please try again.",
      );
    } finally {
      setSubmitting(false);
    }
  };

  if (referenceNumber) {
    return (
      <div className="rounded-2xl border border-corp-success-40 bg-[var(--corp-surface,#ffffff)] p-8 text-center">
        <CheckCircle2
          className="mx-auto h-10 w-10 text-[var(--corp-success,#10b981)]"
          aria-hidden="true"
        />
        <h3 className="mt-4 text-xl font-semibold text-[var(--corp-heading,#263442)]">
          {locale === "ar" ? "تم استلام استفسارك بنجاح" : "Enquiry Received"}
        </h3>
        <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
          {locale === "ar" ? "رقم المرجع:" : "Reference Number:"}{" "}
          <span className="font-mono font-semibold text-[var(--corp-primary,#34495e)]">
            {referenceNumber}
          </span>
        </p>
      </div>
    );
  }

  const inputClass =
    "mt-1.5 w-full rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3.5 py-2.5 text-sm text-[var(--corp-heading,#263442)] focus:border-[var(--corp-accent,#b77d5b)] focus:outline-none";

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {error ? (
        <div
          role="alert"
          className="rounded-lg border border-corp-error-40 bg-corp-error-10 px-4 py-3 text-sm text-[var(--corp-error,#ef4444)]"
        >
          {error}
        </div>
      ) : null}

      <div className="grid gap-5 sm:grid-cols-2">
        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "الاسم الكامل *" : "Full Name *"}
          </label>
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "الشركة / المؤسسة" : "Company / Organisation"}
          </label>
          <input
            type="text"
            value={company}
            onChange={(e) => setCompany(e.target.value)}
            className={inputClass}
          />
        </div>
      </div>

      <div className="grid gap-5 sm:grid-cols-2">
        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "البريد الإلكتروني *" : "Business Email *"}
          </label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className={inputClass}
          />
        </div>
        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "رقم الهاتف" : "Phone"}
          </label>
          <input
            type="tel"
            dir="ltr"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            className={inputClass}
          />
        </div>
      </div>

      <div className="grid gap-5 sm:grid-cols-3">
        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "الدولة" : "Country"}
          </label>
          <select
            value={countryCode}
            onChange={(e) => setCountryCode(e.target.value)}
            className={inputClass}
          >
            {(["SA", "AE", "QA", "KW", "BH", "OM"] as const).map((code) => (
              <option key={code} value={code}>
                {dict.gccCountries[code]}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "نوع الاستفسار" : "Enquiry Type"}
          </label>
          <select
            value={enquiryType}
            onChange={(e) => setEnquiryType(e.target.value)}
            className={inputClass}
          >
            <option value="GENERAL">
              {locale === "ar" ? "استفسار مؤسسي عام" : "General Corporate"}
            </option>
            <option value="PARTNERSHIP">
              {locale === "ar" ? "شراكة استراتيجية" : "Business Partnership"}
            </option>
            <option value="COMMERCIAL">
              {locale === "ar" ? "استفسار تجاري" : "Commercial"}
            </option>
            <option value="SUPPLIER">
              {locale === "ar" ? "الموردون" : "Supplier"}
            </option>
            <option value="DISTRIBUTION">
              {locale === "ar" ? "التوزيع" : "Distribution"}
            </option>
            <option value="MEDIA">
              {locale === "ar" ? "الإعلام" : "Media"}
            </option>
          </select>
        </div>

        <div>
          <label className="block text-sm font-medium">
            {locale === "ar" ? "قطاع الأعمال" : "Related Business"}
          </label>
          <select
            value={businessId}
            onChange={(e) => setBusinessId(e.target.value)}
            className={inputClass}
          >
            <option value="">
              {locale === "ar" ? "المؤسسة الأم" : "Parent Organisation"}
            </option>
            {businesses.map((b) => (
              <option key={b.id} value={b.id}>
                {pickLocalized(locale, b.nameEn, b.nameAr)}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div>
        <label className="block text-sm font-medium">
          {locale === "ar" ? "الموضوع *" : "Subject *"}
        </label>
        <input
          type="text"
          required
          value={subject}
          onChange={(e) => setSubject(e.target.value)}
          className={inputClass}
        />
      </div>

      <div>
        <label className="block text-sm font-medium">
          {locale === "ar" ? "الرسالة *" : "Message *"}
        </label>
        <textarea
          required
          rows={5}
          value={message}
          onChange={(e) => setMessage(e.target.value)}
          className={inputClass}
        />
      </div>

      <label className="flex items-start gap-2.5 text-[15px] leading-relaxed text-[var(--corp-body,#59636d)]">
        <input
          type="checkbox"
          checked={consentGiven}
          onChange={(e) => setConsentGiven(e.target.checked)}
          className="mt-0.5 h-4 w-4 accent-[var(--corp-accent,#b77d5b)]"
        />
        <span>
          {locale === "ar"
            ? "أوافق على معالجة بياناتي للرد على هذا الاستفسار وفقاً لسياسة الخصوصية."
            : "I consent to the processing of my details to respond to this enquiry in accordance with the privacy policy."}
        </span>
      </label>

      <button
        type="submit"
        disabled={submitting}
        className="inline-flex items-center gap-2 rounded-md bg-[var(--corp-accent,#b77d5b)] px-6 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] disabled:opacity-60"
      >
        <Send className="h-4 w-4" aria-hidden="true" />
        <span>
          {submitting
            ? locale === "ar"
              ? "جارٍ الإرسال..."
              : "Submitting..."
            : dict.actions.submitEnquiry}
        </span>
      </button>
    </form>
  );
}
