"use client";

import { useState } from "react";
import { CheckCircle2 } from "lucide-react";
import { Input } from "@/components/ui/Input";
import { Textarea } from "@/components/ui/Textarea";
import { Checkbox } from "@/components/ui/Checkbox";
import { Label } from "@/components/ui/Label";
import { cn } from "@/lib/utils";

interface JobOption {
  id: string;
  title: string;
}

interface Props {
  positions?: JobOption[];
  defaultPosition?: string;
  jobId?: string;
  className?: string;
}

const GENERAL_APPLICATION = "General application";

export function ApplicationForm({
  positions = [],
  defaultPosition,
  jobId,
  className,
}: Props) {
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [position, setPosition] = useState(
    defaultPosition ?? GENERAL_APPLICATION,
  );
  const [coverLetter, setCoverLetter] = useState("");
  const [consent, setConsent] = useState(false);
  const [website, setWebsite] = useState("");
  const [cv, setCv] = useState<File | null>(null);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [status, setStatus] = useState<
    "idle" | "submitting" | "success" | "error"
  >("idle");
  const [serverMessage, setServerMessage] = useState("");

  const positionOptions = Array.from(
    new Set([
      GENERAL_APPLICATION,
      ...(defaultPosition ? [defaultPosition] : []),
      ...positions.map((item) => item.title),
    ]),
  );

  const validate = () => {
    const next: Record<string, string> = {};
    if (name.trim().length < 2) {
      next.name = "Please enter your full name.";
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      next.email = "Please enter a valid email address.";
    }
    if (!position) {
      next.position = "Please select a position.";
    }
    if (!cv) {
      next.cv = "Please attach your CV.";
    } else {
      const allowedExtensions = /\.(pdf|doc|docx)$/i;
      const allowedTypes = [
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      ];
      if (!allowedTypes.includes(cv.type) && !allowedExtensions.test(cv.name)) {
        next.cv = "Please upload a PDF, DOC, or DOCX file.";
      } else if (cv.size > 5 * 1024 * 1024) {
        next.cv = "The file must be 5 MB or smaller.";
      }
    }
    if (!consent) {
      next.consent =
        "Please confirm that you consent to us processing your application.";
    }
    setErrors(next);
    return Object.keys(next).length === 0;
  };

  const reset = () => {
    setName("");
    setEmail("");
    setPhone("");
    setCoverLetter("");
    setConsent(false);
    setWebsite("");
    setCv(null);
    setErrors({});
  };

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setServerMessage("");
    if (!validate()) return;

    setStatus("submitting");
    try {
      const body = new FormData();
      body.append("name", name.trim());
      body.append("email", email.trim());
      body.append("phone", phone.trim());
      body.append("position", position);
      body.append("coverLetter", coverLetter.trim());
      body.append("consent", String(consent));
      body.append("website", website);
      body.append("jobId", jobId ?? "");
      if (cv) body.append("cv", cv);

      const response = await fetch("/api/careers/apply", {
        method: "POST",
        body,
      });

      const payload = (await response.json().catch(() => ({}))) as {
        error?: string;
        message?: string;
      };

      if (!response.ok) {
        throw new Error(
          payload.error ||
            payload.message ||
            "We could not submit your application. Please try again.",
        );
      }

      setStatus("success");
      reset();
    } catch (error) {
      setStatus("error");
      setServerMessage(
        error instanceof Error
          ? error.message
          : "We could not submit your application. Please try again.",
      );
    }
  };

  if (status === "success") {
    return (
      <div className={cn("rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center", className)}>
        <CheckCircle2
          className="mx-auto h-12 w-12 text-[var(--corp-success,#10b981)]"
          aria-hidden="true"
        />
        <h3 className="mt-4 text-2xl font-bold">Application received</h3>
        <p className="mx-auto mt-3 max-w-xl text-[var(--corp-body,#59636d)]">
          Thank you for your interest in joining Retail Corp. Our team will
          review your application and respond if there is a suitable match.
        </p>
        <button
          type="button"
          onClick={() => setStatus("idle")}
          className="mt-6 rounded-md border border-[var(--corp-border,#e5e3df)] px-5 py-2.5 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)]"
        >
          Submit another application
        </button>
      </div>
    );
  }

  return (
    <form
      onSubmit={handleSubmit}
      className={cn(
        "rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:p-8",
        className,
      )}
      noValidate
    >
      <div className="mb-6">
        <h3 className="text-2xl font-bold">Apply to join us</h3>
        <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
          Tell us a little about yourself. Fields marked with an asterisk are
          required.
        </p>
      </div>

      <div className="grid gap-5 md:grid-cols-2">
        <div>
          <Label htmlFor="applicant-name">Full name *</Label>
          <Input
            id="applicant-name"
            name="name"
            value={name}
            onChange={(event) => setName(event.target.value)}
            autoComplete="name"
            aria-invalid={Boolean(errors.name)}
            aria-describedby={errors.name ? "applicant-name-error" : undefined}
          />
          {errors.name ? (
            <p
              id="applicant-name-error"
              className="mt-1 text-sm text-[var(--corp-error,#ef4444)]"
              role="alert"
            >
              {errors.name}
            </p>
          ) : null}
        </div>

        <div>
          <Label htmlFor="applicant-email">Email *</Label>
          <Input
            id="applicant-email"
            name="email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="email"
            aria-invalid={Boolean(errors.email)}
            aria-describedby={
              errors.email ? "applicant-email-error" : undefined
            }
          />
          {errors.email ? (
            <p
              id="applicant-email-error"
              className="mt-1 text-sm text-[var(--corp-error,#ef4444)]"
              role="alert"
            >
              {errors.email}
            </p>
          ) : null}
        </div>

        <div>
          <Label htmlFor="applicant-phone">Phone</Label>
          <Input
            id="applicant-phone"
            name="phone"
            type="tel"
            value={phone}
            onChange={(event) => setPhone(event.target.value)}
            autoComplete="tel"
          />
        </div>

        <div>
          <Label htmlFor="applicant-position">Position *</Label>
          <select
            id="applicant-position"
            name="position"
            value={position}
            onChange={(event) => setPosition(event.target.value)}
            className="flex h-10 w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
            aria-invalid={Boolean(errors.position)}
            aria-describedby={
              errors.position ? "applicant-position-error" : undefined
            }
          >
            {positionOptions.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
          {errors.position ? (
            <p
              id="applicant-position-error"
              className="mt-1 text-sm text-[var(--corp-error,#ef4444)]"
              role="alert"
            >
              {errors.position}
            </p>
          ) : null}
        </div>

        <div className="md:col-span-2">
          <Label htmlFor="applicant-cv">CV *</Label>
          <input
            id="applicant-cv"
            name="cv"
            type="file"
            accept=".pdf,.doc,.docx,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            onChange={(event) => setCv(event.target.files?.[0] ?? null)}
            className="block w-full cursor-pointer rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm file:me-4 file:rounded-md file:border-0 file:bg-[var(--corp-sage,#e9eef1)] file:px-4 file:py-2 file:text-sm file:font-medium focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
            aria-invalid={Boolean(errors.cv)}
            aria-describedby={errors.cv ? "applicant-cv-error" : "applicant-cv-hint"}
          />
          <p
            id="applicant-cv-hint"
            className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]"
          >
            PDF, DOC, or DOCX. Maximum 5 MB.
          </p>
          {errors.cv ? (
            <p
              id="applicant-cv-error"
              className="mt-1 text-sm text-[var(--corp-error,#ef4444)]"
              role="alert"
            >
              {errors.cv}
            </p>
          ) : null}
        </div>

        <div className="md:col-span-2">
          <Label htmlFor="applicant-cover-letter">Cover letter</Label>
          <Textarea
            id="applicant-cover-letter"
            name="coverLetter"
            rows={5}
            value={coverLetter}
            onChange={(event) => setCoverLetter(event.target.value)}
            placeholder="Tell us why you would like to join and what you would bring to the team."
          />
        </div>
      </div>

      <div className="absolute -left-[9999px]" aria-hidden="true">
        <label htmlFor="applicant-website">Website</label>
        <input
          id="applicant-website"
          name="website"
          type="text"
          tabIndex={-1}
          autoComplete="off"
          value={website}
          onChange={(event) => setWebsite(event.target.value)}
        />
      </div>

      <div className="mt-6 flex items-start gap-3">
        <Checkbox
          id="applicant-consent"
          name="consent"
          checked={consent}
          onChange={(event) => setConsent(event.target.checked)}
          aria-invalid={Boolean(errors.consent)}
          aria-describedby={
            errors.consent ? "applicant-consent-error" : undefined
          }
        />
        <Label
          htmlFor="applicant-consent"
          className="text-sm font-normal text-[var(--corp-body,#59636d)]"
        >
          I consent to Retail Corp processing my application and storing my
          details for recruitment purposes. *
        </Label>
      </div>
      {errors.consent ? (
        <p
          id="applicant-consent-error"
          className="mt-1 text-sm text-[var(--corp-error,#ef4444)]"
          role="alert"
        >
          {errors.consent}
        </p>
      ) : null}

      {status === "error" && serverMessage ? (
        <div
          className="mt-6 rounded-md border border-corp-error-30 bg-corp-error-10 p-4 text-sm text-[var(--corp-error,#ef4444)]"
          role="alert"
        >
          {serverMessage}
        </div>
      ) : null}

      <div className="mt-6">
        <button
          type="submit"
          disabled={status === "submitting"}
          className="inline-flex items-center justify-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-8 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {status === "submitting" ? "Submitting..." : "Submit application"}
        </button>
      </div>
    </form>
  );
}
