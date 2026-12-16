"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CheckCircle2 } from "lucide-react";
import { toast } from "sonner";
import { Input } from "@/components/ui/Input";
import { Textarea } from "@/components/ui/Textarea";
import { Checkbox } from "@/components/ui/Checkbox";
import { Label } from "@/components/ui/Label";

const ENQUIRY_TYPES = [
  "General",
  "Business",
  "Partnership",
  "Careers",
  "Media",
  "Other",
] as const;

const contactSchema = z.object({
  fullName: z.string().min(2, "Please enter your full name."),
  email: z.string().email("Please enter a valid email address."),
  phone: z.string().optional(),
  enquiryType: z.enum(ENQUIRY_TYPES),
  subject: z.string().min(3, "Please enter a subject."),
  message: z
    .string()
    .min(20, "Please provide at least 20 characters so we can help."),
  consent: z
    .boolean()
    .refine((value) => value, "Please confirm your consent."),
  website: z.string().optional(),
});

type ContactFormValues = z.infer<typeof contactSchema>;

const defaultValues: ContactFormValues = {
  fullName: "",
  email: "",
  phone: "",
  enquiryType: "General",
  subject: "",
  message: "",
  consent: false,
  website: "",
};

export function ContactForm() {
  const [submitted, setSubmitted] = useState(false);
  const [serverError, setServerError] = useState("");
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<ContactFormValues>({
    resolver: zodResolver(contactSchema),
    defaultValues,
    mode: "onBlur",
  });

  const onSubmit = async (values: ContactFormValues) => {
    setServerError("");
    try {
      const response = await fetch("/api/contact", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(values),
      });
      const payload = (await response.json().catch(() => ({}))) as {
        error?: string;
      };
      if (!response.ok) {
        throw new Error(
          payload.error ||
            "We could not send your message. Please try again.",
        );
      }
      setSubmitted(true);
      reset(defaultValues);
      toast.success("Your message has been received.");
    } catch (error) {
      const message =
        error instanceof Error
          ? error.message
          : "We could not send your message. Please try again.";
      setServerError(message);
      toast.error(message);
    }
  };

  if (submitted) {
    return (
      <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center">
        <CheckCircle2
          className="mx-auto h-12 w-12 text-[var(--corp-success,#10b981)]"
          aria-hidden="true"
        />
        <h2 className="mt-4 text-2xl font-bold tracking-tight">
          Thank You for Contacting Us
        </h2>
        <p className="mx-auto mt-3 max-w-xl text-[var(--corp-body,#59636d)]">
          Your message has been received. Our team will review your enquiry and
          respond as soon as possible.
        </p>
        <button
          type="button"
          onClick={() => setSubmitted(false)}
          className="mt-6 rounded-md border border-[var(--corp-border,#e5e3df)] px-5 py-2.5 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)]"
        >
          Send another message
        </button>
      </div>
    );
  }

  return (
    <form
      onSubmit={handleSubmit(onSubmit)}
      className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:p-8"
      noValidate
    >
      <div className="grid gap-5 md:grid-cols-2">
        <div>
          <Label htmlFor="fullName">Full name *</Label>
          <Input
            id="fullName"
            autoComplete="name"
            aria-invalid={Boolean(errors.fullName)}
            aria-describedby={errors.fullName ? "fullName-error" : undefined}
            {...register("fullName")}
          />
          {errors.fullName ? (
            <p
              id="fullName-error"
              className="mt-1 text-sm text-corp-error"
              role="alert"
            >
              {errors.fullName.message}
            </p>
          ) : null}
        </div>

        <div>
          <Label htmlFor="email">Email *</Label>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            aria-invalid={Boolean(errors.email)}
            aria-describedby={errors.email ? "email-error" : undefined}
            {...register("email")}
          />
          {errors.email ? (
            <p
              id="email-error"
              className="mt-1 text-sm text-corp-error"
              role="alert"
            >
              {errors.email.message}
            </p>
          ) : null}
        </div>

        <div>
          <Label htmlFor="phone">Phone</Label>
          <Input id="phone" type="tel" autoComplete="tel" {...register("phone")} />
        </div>

        <div>
          <Label htmlFor="enquiryType">Enquiry type *</Label>
          <select
            id="enquiryType"
            className="flex h-10 w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
            aria-invalid={Boolean(errors.enquiryType)}
            {...register("enquiryType")}
          >
            {ENQUIRY_TYPES.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </div>

        <div className="md:col-span-2">
          <Label htmlFor="subject">Subject *</Label>
          <Input
            id="subject"
            aria-invalid={Boolean(errors.subject)}
            aria-describedby={errors.subject ? "subject-error" : undefined}
            {...register("subject")}
          />
          {errors.subject ? (
            <p
              id="subject-error"
              className="mt-1 text-sm text-corp-error"
              role="alert"
            >
              {errors.subject.message}
            </p>
          ) : null}
        </div>

        <div className="md:col-span-2">
          <Label htmlFor="message">Message *</Label>
          <Textarea
            id="message"
            rows={6}
            aria-invalid={Boolean(errors.message)}
            aria-describedby={errors.message ? "message-error" : "message-hint"}
            {...register("message")}
          />
          {errors.message ? (
            <p
              id="message-error"
              className="mt-1 text-sm text-corp-error"
              role="alert"
            >
              {errors.message.message}
            </p>
          ) : (
            <p
              id="message-hint"
              className="mt-1 text-sm text-[var(--corp-secondary,#77838e)]"
            >
              Minimum 20 characters.
            </p>
          )}
        </div>
      </div>

      <div className="absolute -left-[9999px]" aria-hidden="true">
        <label htmlFor="website">Website</label>
        <input
          id="website"
          type="text"
          tabIndex={-1}
          autoComplete="off"
          {...register("website")}
        />
      </div>

      <div className="mt-6 flex items-start gap-3">
        <Checkbox
          id="consent"
          aria-invalid={Boolean(errors.consent)}
          aria-describedby={errors.consent ? "consent-error" : undefined}
          {...register("consent")}
        />
        <Label
          htmlFor="consent"
          className="text-sm font-normal text-[var(--corp-body,#59636d)]"
        >
          I consent to Retail Corp storing my information to respond to my
          enquiry, in line with the Privacy Policy. *
        </Label>
      </div>
      {errors.consent ? (
        <p
          id="consent-error"
          className="mt-1 text-sm text-corp-error"
          role="alert"
        >
          {errors.consent.message}
        </p>
      ) : null}

      {serverError ? (
        <div
          className="mt-6 rounded-md border border-corp-status-error/30 bg-corp-status-success/10 p-4 text-sm text-corp-error"
          role="alert"
        >
          {serverError}
        </div>
      ) : null}

      <div className="mt-6">
        <button
          type="submit"
          disabled={isSubmitting}
          className="inline-flex items-center justify-center rounded-md bg-corp-accent px-8 py-3 text-sm font-semibold text-corp-on-dark transition-colors hover:bg-corp-accent-hover focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-corp-accent focus-visible:ring-offset-2 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {isSubmitting ? "Sending..." : "Send message"}
        </button>
      </div>
    </form>
  );
}
