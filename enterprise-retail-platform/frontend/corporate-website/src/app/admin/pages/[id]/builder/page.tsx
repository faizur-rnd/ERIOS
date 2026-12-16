"use client";

import React from "react";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { SectionBuilder } from "@/components/cms/SectionBuilder";

export default function AdminPageBuilderDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = React.use(params);
  return (
    <div className="space-y-4">
      <Link
        href="/admin/pages"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-[var(--corp-primary,#34495e)] hover:underline"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Corporate Pages
      </Link>
      <SectionBuilder pageId={id} />
    </div>
  );
}
