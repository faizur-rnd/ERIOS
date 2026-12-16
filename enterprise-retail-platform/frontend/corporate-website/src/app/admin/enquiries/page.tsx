"use client";

import React, { useEffect, useState } from "react";
import { Inbox } from "lucide-react";
import { cmsAdminApi } from "@/lib/cmsApi";
import type { ContactEnquiryDto } from "@/types/cms";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadingSkeleton } from "@/components/common/LoadingSkeleton";

export default function AdminEnquiriesPage() {
  const [enquiries, setEnquiries] = useState<ContactEnquiryDto[]>([]);
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    const data = await cmsAdminApi.listEnquiries();
    setEnquiries(data);
    setLoading(false);
  };

  useEffect(() => {
    load();
  }, []);

  const updateStatus = async (id: string, status: string) => {
    await cmsAdminApi.updateEnquiryStatus(id, status);
    await load();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Enquiry Inbox</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Manage corporate, partnership, supplier, and business-specific enquiries.
        </p>
      </div>

      {loading ? (
        <LoadingSkeleton cards={3} />
      ) : enquiries.length === 0 ? (
        <EmptyState
          icon={Inbox}
          title="No enquiries available"
          description="Submitted enquiries from the public website will appear here for authenticated ENQUIRY_MANAGER or CMS_ADMIN users."
        />
      ) : (
        <div className="space-y-4">
          {enquiries.map((item) => (
            <div
              key={item.id}
              className="rounded-xl border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] p-5"
            >
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div>
                  <span className="font-mono text-sm text-[var(--corp-primary,#34495e)]">
                    {item.referenceNumber}
                  </span>
                  <h2 className="mt-1 font-semibold">{item.subject}</h2>
                  <p className="text-sm text-[var(--corp-secondary,#77838e)]">
                    {item.name} ({item.email}) • {item.enquiryType}
                  </p>
                </div>
                <select
                  value={item.status}
                  onChange={(e) => updateStatus(item.id, e.target.value)}
                  className="rounded-lg border border-[var(--corp-border,#e5e3df)] bg-transparent px-3 py-1.5 text-sm font-medium"
                >
                  <option value="NEW">NEW</option>
                  <option value="IN_REVIEW">IN_REVIEW</option>
                  <option value="ASSIGNED">ASSIGNED</option>
                  <option value="RESPONDED">RESPONDED</option>
                  <option value="CLOSED">CLOSED</option>
                </select>
              </div>
              <p className="mt-3 text-sm text-[var(--corp-body,#59636d)]">{item.message}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
