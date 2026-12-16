"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { ArrowRight, Briefcase, CalendarDays, MapPin } from "lucide-react";
import { publicApi } from "@/lib/api";
import type { CareerDto } from "@/types/api";
import { formatDate } from "@/lib/utils";
import { ApplicationForm } from "@/components/careers/ApplicationForm";

const JOB_TYPES = [
  { value: "", label: "All types" },
  { value: "FULL_TIME", label: "Full time" },
  { value: "PART_TIME", label: "Part time" },
  { value: "CONTRACT", label: "Contract" },
  { value: "INTERN", label: "Internship" },
];

const PAGE_SIZE = 10;

const jobTypeLabel = (value: string) =>
  JOB_TYPES.find((item) => item.value === value)?.label ??
  value.replace(/_/g, " ");

export function CareersBrowser() {
  const [careers, setCareers] = useState<CareerDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [department, setDepartment] = useState("");
  const [jobType, setJobType] = useState("");
  const [page, setPage] = useState(0);

  useEffect(() => {
    let active = true;
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const response = await publicApi.listCareers({ size: 100 });
        if (active) setCareers(response.content);
      } catch (err) {
        if (active) {
          setError(
            err instanceof Error
              ? err.message
              : "Unable to load current openings.",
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
  }, []);

  const departments = useMemo(
    () =>
      Array.from(new Set(careers.map((career) => career.department))).filter(
        Boolean,
      ),
    [careers],
  );

  const filtered = useMemo(
    () =>
      careers.filter(
        (career) =>
          (!department || career.department === department) &&
          (!jobType || career.jobType === jobType),
      ),
    [careers, department, jobType],
  );

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const safePage = Math.min(page, totalPages - 1);
  const visible = filtered.slice(
    safePage * PAGE_SIZE,
    safePage * PAGE_SIZE + PAGE_SIZE,
  );

  const positions = careers.map((career) => ({
    id: career.id,
    title: career.title,
  }));

  return (
    <>
      <section
        id="opportunities"
        aria-labelledby="opportunities-heading"
        className="scroll-mt-24 bg-[var(--corp-background,#f3f1ed)] py-20 md:py-28"
      >
        <div className="container">
          <div className="mx-auto max-w-3xl text-center">
            <h2
              id="opportunities-heading"
              className="text-3xl font-bold tracking-tight md:text-4xl"
            >
              Explore Career Opportunities
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              Current openings are published from our recruitment system. If no
              roles are listed, you are welcome to submit a general application
              below.
            </p>
          </div>

          <div className="mt-10 grid gap-4 md:grid-cols-2">
            <div>
              <label
                htmlFor="department-filter"
                className="mb-2 block text-sm font-medium"
              >
                Department
              </label>
              <select
                id="department-filter"
                value={department}
                onChange={(event) => {
                  setDepartment(event.target.value);
                  setPage(0);
                }}
                className="h-11 w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
              >
                <option value="">All departments</option>
                {departments.map((item) => (
                  <option key={item} value={item}>
                    {item}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label
                htmlFor="job-type-filter"
                className="mb-2 block text-sm font-medium"
              >
                Job type
              </label>
              <select
                id="job-type-filter"
                value={jobType}
                onChange={(event) => {
                  setJobType(event.target.value);
                  setPage(0);
                }}
                className="h-11 w-full rounded-md border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)]"
              >
                {JOB_TYPES.map((item) => (
                  <option key={item.value} value={item.value}>
                    {item.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="mt-10">
            {loading ? (
              <div className="space-y-4" aria-live="polite">
                {[0, 1, 2].map((item) => (
                  <div
                    key={item}
                    className="h-32 animate-pulse rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)]"
                  />
                ))}
                <span className="sr-only">Loading opportunities</span>
              </div>
            ) : error ? (
              <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6">
                <p className="font-medium">Current openings could not be loaded.</p>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  You can still submit a general application using the form
                  below, or{" "}
                  <Link href="/contact" className="underline">
                    contact our team
                  </Link>
                  .
                </p>
              </div>
            ) : visible.length === 0 ? (
              <div className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-8 text-center">
                <Briefcase
                  className="mx-auto h-10 w-10 text-[var(--corp-primary,#34495e)]"
                  aria-hidden="true"
                />
                <p className="mt-4 text-lg font-semibold">
                  There are no open positions at this time.
                </p>
                <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                  We are always interested in hearing from thoughtful people.
                  Submit a general application below and we will keep your
                  details on file.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                {visible.map((career) => (
                  <article
                    key={career.id}
                    className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6"
                  >
                    <div className="flex flex-col gap-4 md:flex-row md:items-start md:justify-between">
                      <div>
                        <h3 className="text-xl font-semibold">{career.title}</h3>
                        <div className="mt-3 flex flex-wrap items-center gap-4 text-sm text-[var(--corp-body,#59636d)]">
                          <span className="inline-flex items-center gap-1.5">
                            <Briefcase className="h-4 w-4" aria-hidden="true" />
                            {career.department}
                          </span>
                          <span className="inline-flex items-center gap-1.5">
                            <MapPin className="h-4 w-4" aria-hidden="true" />
                            {career.location}
                          </span>
                          <span className="inline-flex items-center gap-1.5">
                            <CalendarDays
                              className="h-4 w-4"
                              aria-hidden="true"
                            />
                            Posted {formatDate(career.postedAt)}
                          </span>
                        </div>
                        <p className="mt-3 text-sm text-[var(--corp-body,#59636d)]">
                          {career.description}
                        </p>
                      </div>
                      <div className="flex flex-none flex-col items-start gap-2">
                        <span className="rounded-full border border-[var(--corp-border,#e5e3df)] px-3 py-1 text-sm font-medium text-[var(--corp-body,#59636d)]">
                          {jobTypeLabel(career.jobType)}
                        </span>
                        <Link
                          href={`/careers/${career.id}`}
                          className="inline-flex items-center gap-2 text-sm font-semibold text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]"
                        >
                          View Details
                          <ArrowRight
                            className="h-4 w-4 rtl:rotate-180"
                            aria-hidden="true"
                          />
                        </Link>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}

            {totalPages > 1 ? (
              <nav
                className="mt-8 flex items-center justify-center gap-4"
                aria-label="Careers pagination"
              >
                <button
                  type="button"
                  onClick={() => setPage((current) => Math.max(0, current - 1))}
                  disabled={safePage === 0}
                  className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)] disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Previous
                </button>
                <span className="text-sm text-[var(--corp-body,#59636d)]">
                  Page {safePage + 1} of {totalPages}
                </span>
                <button
                  type="button"
                  onClick={() =>
                    setPage((current) => Math.min(totalPages - 1, current + 1))
                  }
                  disabled={safePage >= totalPages - 1}
                  className="rounded-md border border-[var(--corp-border,#e5e3df)] px-4 py-2 text-sm font-medium transition-colors hover:bg-[var(--corp-sage,#e9eef1)] disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Next
                </button>
              </nav>
            ) : null}
          </div>
        </div>
      </section>

      <section
        id="apply"
        aria-labelledby="application-heading"
        className="scroll-mt-24 bg-[var(--corp-sage,#e9eef1)] py-20 md:py-28"
      >
        <div className="container max-w-4xl">
          <div className="mx-auto mb-8 max-w-2xl text-center">
            <h2
              id="application-heading"
              className="text-3xl font-bold tracking-tight md:text-4xl"
            >
              Application Form
            </h2>
            <p className="mt-4 text-lg text-[var(--corp-body,#59636d)]">
              If you do not see a suitable role, you can still introduce
              yourself. We will keep your details on file for future
              opportunities.
            </p>
          </div>
          <ApplicationForm positions={positions} />
        </div>
      </section>
    </>
  );
}
