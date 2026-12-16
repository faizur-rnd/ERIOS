"use client";

import React from "react";
import { TranslationEditor } from "@/components/cms/TranslationEditor";

export default function AdminTranslationsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Multilingual Translation Matrix</h1>
        <p className="mt-1 text-sm text-[var(--corp-body,#59636d)]">
          Track English (en) and Arabic (ar) translation completeness and independent publication status.
        </p>
      </div>
      <TranslationEditor />
    </div>
  );
}
