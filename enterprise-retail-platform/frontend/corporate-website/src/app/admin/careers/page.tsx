"use client";

import React, { useEffect, useState } from "react";
import { Briefcase, Plus, Send, Trash2, Users } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { CareerVacancyDto, JobApplicationDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminCareersPage() {
  const [vacancies, setVacancies] = useState<CareerVacancyDto[]>([]);
  const [applications, setApplications] = useState<Record<string, JobApplicationDto[]>>({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [slug, setSlug] = useState("");
  const [titleEn, setTitleEn] = useState("");
  const [department, setDepartment] = useState("");
  const [countryCode, setCountryCode] = useState("");
  const [locationEn, setLocationEn] = useState("");
  const [descriptionEn, setDescriptionEn] = useState("");

  const load = async () => {
    setLoading(true);
    setVacancies(await cmsAdminApi.listCareers());
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await cmsAdminApi.createCareer({
        slug,
        titleEn,
        department,
        countryCode,
        locationEn,
        descriptionEn,
        employmentType: "FULL_TIME",
      });
      setSlug("");
      setTitleEn("");
      setDepartment("");
      setCountryCode("");
      setLocationEn("");
      setDescriptionEn("");
      await load();
    } finally {
      setSaving(false);
    }
  };

  const publish = async (vacancy: CareerVacancyDto) => {
    await cmsAdminApi.updateCareer(vacancy.id, { ...vacancy, publishingStatus: "PUBLISHED" });
    await load();
  };

  const remove = async (id: string) => {
    await cmsAdminApi.deleteCareer(id);
    await load();
  };

  const loadApplications = async (id: string) => {
    const data = await cmsAdminApi.listCareerApplications(id);
    setApplications((prev) => ({ ...prev, [id]: data }));
  };

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold">Careers &amp; Recruitment</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage business division vacancies, expiry dates, and applicant reviews.
        </p>
      </div>

      <form
        onSubmit={handleCreate}
        className="grid gap-4 rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-6 md:grid-cols-3 lg:grid-cols-7"
      >
        <input
          type="text"
          required
          placeholder="Slug"
          value={slug}
          onChange={(e) => setSlug(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Title (EN)"
          value={titleEn}
          onChange={(e) => setTitleEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Department"
          value={department}
          onChange={(e) => setDepartment(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          maxLength={2}
          placeholder="Country (e.g. AE)"
          value={countryCode}
          onChange={(e) => setCountryCode(e.target.value.toUpperCase())}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Location (EN)"
          value={locationEn}
          onChange={(e) => setLocationEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <input
          type="text"
          required
          placeholder="Description (EN)"
          value={descriptionEn}
          onChange={(e) => setDescriptionEn(e.target.value)}
          className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-2 text-sm"
        />
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-[var(--corp-accent,#b77d5b)] px-4 py-2 text-sm font-semibold text-[var(--corp-deep-slate,#263746)]"
        >
          <Plus className="h-4 w-4" aria-hidden="true" />
          <span>{saving ? "Saving..." : "Create Draft"}</span>
        </button>
      </form>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : vacancies.length === 0 ? (
        <EmptyState
          icon={Briefcase}
          title="No vacancies yet"
          description="Create a vacancy above to begin accepting applications."
        />
      ) : (
        <div className="space-y-4">
          {vacancies.map((vacancy) => (
            <div
              key={vacancy.id}
              className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <h2 className="font-semibold">{vacancy.titleEn}</h2>
                  <p className="text-sm text-[var(--corp-secondary,#77838e)]">
                    {vacancy.department} · {vacancy.locationEn} · {vacancy.countryCode}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="rounded-full bg-corp-accent-15 px-2 py-0.5 text-sm">
                    {vacancy.publishingStatus}
                  </span>
                  <button
                    onClick={() => loadApplications(vacancy.id)}
                    className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                  >
                    <Users className="h-3.5 w-3.5" aria-hidden="true" />
                    Applications
                  </button>
                  {vacancy.publishingStatus !== "PUBLISHED" && (
                    <button
                      onClick={() => publish(vacancy)}
                      className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                    >
                      <Send className="h-3.5 w-3.5" aria-hidden="true" />
                      Publish
                    </button>
                  )}
                  <button
                    onClick={() => remove(vacancy.id)}
                    aria-label="Delete vacancy"
                    className="inline-flex items-center gap-1 rounded-lg border border-[var(--corp-border,#e5e3df)] px-3 py-1.5 text-sm font-medium"
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                  </button>
                </div>
              </div>

              {applications[vacancy.id] && (
                <div className="mt-4 space-y-2 border-t border-[var(--corp-border,#e5e3df)] pt-4">
                  {applications[vacancy.id].length === 0 ? (
                    <p className="text-sm text-[var(--corp-secondary,#77838e)]">
                      No applications received yet.
                    </p>
                  ) : (
                    applications[vacancy.id].map((application) => (
                      <div key={application.id} className="flex items-center justify-between text-sm">
                        <span>
                          {application.applicantName} ({application.applicantEmail})
                        </span>
                        <span className="rounded-full bg-corp-accent-15 px-2 py-0.5">
                          {application.status}
                        </span>
                      </div>
                    ))
                  )}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
