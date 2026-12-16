"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowLeft, Briefcase, CalendarDays, MapPin } from "lucide-react";
import { publicApi } from "@/lib/api";
import type { CareerDto } from "@/types/api";
import { formatDate } from "@/lib/utils";
import { ApplicationForm } from "@/components/careers/ApplicationForm";

export function CareerDetail({ jobId }: { jobId: string }) {
  const [career, setCareer] = useState<CareerDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const response = await publicApi.listCareers({ size: 100 });
        if (active) {
          setCareer(
            response.content.find((item) => item.id === jobId) ?? null,
          );
        }
      } catch (err) {
        if (active) {
          setError(
            err instanceof Error ? err.message : "Unable to load this role.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    return () => {
      active = false;
    };
  }, [jobId]);

  if (loading) {
    return (
      <div className="container py-16" aria-live="polite">
        <div className="mx-auto max-w-3xl space-y-4">
          <div className="h-6 w-32 animate-pulse rounded bg-[var(--corp-sage,#e9eef1)]" />
          <div className="h-12 w-3/4 animate-pulse rounded bg-[var(--corp-sage,#e9eef1)]" />
          <div className="h-4 w-1/2 animate-pulse rounded bg-[var(--corp-sage,#e9eef1)]" />
          <div className="h-40 animate-pulse rounded bg-[var(--corp-sage,#e9eef1)]" />
        </div>
        <span className="sr-only">Loading role</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="container py-16">
        <div className="mx-auto max-w-2xl rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center">
          <h1 className="text-2xl font-bold">This role could not be loaded</h1>
          <p className="mt-3 text-[var(--corp-body,#59636d)]">{error}</p>
          <Link
            href="/careers"
            className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            Back to careers
          </Link>
        </div>
      </div>
    );
  }

  if (!career) {
    return (
      <div className="container py-16">
        <div className="mx-auto max-w-2xl rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center">
          <Briefcase
            className="mx-auto h-10 w-10 text-[var(--corp-primary,#34495e)]"
            aria-hidden="true"
          />
          <h1 className="mt-4 text-2xl font-bold">
            This opportunity is no longer available
          </h1>
          <p className="mt-3 text-[var(--corp-body,#59636d)]">
            The role may have been filled or withdrawn. Explore current openings
            or send us a general application.
          </p>
          <Link
            href="/careers#opportunities"
            className="mt-6 inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden="true" />
            View current openings
          </Link>
        </div>
      </div>
    );
  }

  const requirements = (career.requirements ?? "")
    .split(/\r?\n/)
    .map((item) => item.replace(/^[-•*]\s*/, "").trim())
    .filter(Boolean);

  return (
    <div className="container py-12 md:py-16">
      <div className="mx-auto max-w-3xl">
        <Link
          href="/careers"
          className="inline-flex items-center gap-2 text-sm font-medium text-[var(--corp-body,#59636d)] transition-colors hover:text-[var(--corp-primary,#34495e)] dark:hover:text-[var(--corp-accent-light,#e9dad0)]"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          Back to careers
        </Link>

        <h1 className="mt-6 text-4xl font-bold tracking-tight md:text-5xl">
          {career.title}
        </h1>

        <div className="mt-5 flex flex-wrap items-center gap-3 text-sm text-[var(--corp-body,#59636d)]">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1">
            <Briefcase className="h-4 w-4" aria-hidden="true" />
            {career.department}
          </span>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1">
            <MapPin className="h-4 w-4" aria-hidden="true" />
            {career.location}
          </span>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1">
            <CalendarDays className="h-4 w-4" aria-hidden="true" />
            Posted {formatDate(career.postedAt)}
          </span>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1">
            {career.jobType.replace(/_/g, " ")}
          </span>
        </div>

        <div className="mt-10 space-y-8">
          <section>
            <h2 className="text-2xl font-bold tracking-tight">About the role</h2>
            <p className="mt-3 whitespace-pre-line text-lg leading-relaxed text-[var(--corp-body,#59636d)]">
              {career.description}
            </p>
          </section>

          {requirements.length > 0 ? (
            <section>
              <h2 className="text-2xl font-bold tracking-tight">
                Requirements
              </h2>
              <ul className="mt-3 list-disc space-y-2 ps-5 text-[var(--corp-body,#59636d)]">
                {requirements.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
            </section>
          ) : null}

          {career.expiresAt ? (
            <p className="text-sm text-[var(--corp-secondary,#77838e)]">
              Application deadline: {formatDate(career.expiresAt)}
            </p>
          ) : null}

          <a
            href="#apply"
            className="inline-flex items-center justify-center rounded-md bg-[var(--corp-accent,#b77d5b)] px-8 py-3 text-sm font-semibold text-[var(--corp-dark-background,#17232d)] transition-colors hover:bg-[var(--corp-accent-hover,#986347)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
          >
            Apply Now
          </a>
        </div>
      </div>

      <div id="apply" className="mx-auto mt-16 max-w-3xl scroll-mt-24">
        <ApplicationForm
          positions={[{ id: career.id, title: career.title }]}
          defaultPosition={career.title}
          jobId={career.id}
        />
      </div>
    </div>
  );
}
