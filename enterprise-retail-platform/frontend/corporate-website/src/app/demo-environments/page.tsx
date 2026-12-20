"use client";

import { useEffect, useState } from "react";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { Card, CardContent } from "@/components/ui/Card";
import { CmsImage } from "@/components/common/CmsImage";
import { cmsPublicApi, pickLocalized } from "@/lib/cmsPublicApi";
import type { CmsStoreProfileDto } from "@/types/cms";

export default function StoresPage() {
  const [stores, setStores] = useState<CmsStoreProfileDto[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    cmsPublicApi.listStores().then((items) => {
      setStores(items);
      setLoading(false);
    });
  }, []);

  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1">
        <div className="container mx-auto px-4 py-12">
          <div className="mb-8">
            <h1 className="text-3xl font-bold tracking-tight md:text-4xl">Our Stores</h1>
            <p className="mt-2 text-[var(--corp-body,#59636d)]">
              Explore our retail brands and visit a dedicated storefront.
            </p>
          </div>

          {loading ? (
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3" aria-label="Loading stores">
              {[1, 2, 3].map((item) => (
                <div key={item} className="h-72 animate-pulse rounded-xl bg-[var(--corp-border,#e5e3df)]" />
              ))}
            </div>
          ) : stores.length === 0 ? (
            <div className="rounded-xl border border-[var(--corp-border,#e5e3df)] py-16 text-center">
              <h2 className="text-lg font-semibold">No stores available</h2>
              <p className="mt-2 text-sm text-[var(--corp-body,#59636d)]">
                Storefront profiles will appear here once they are published.
              </p>
            </div>
          ) : (
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
              {stores.map((store) => (
                <a
                  key={store.id}
                  href={store.storefrontUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="group block focus:outline-none"
                  aria-label={`Visit ${pickLocalized("en", store.nameEn, store.nameAr)} storefront`}
                >
                  <Card className="h-full overflow-hidden transition-transform group-hover:-translate-y-1 group-focus-visible:ring-2 group-focus-visible:ring-[var(--corp-accent,#b77d5b)]">
                    {store.coverUrl ? (
                      <div className="relative h-44 w-full overflow-hidden">
                        <CmsImage
                          src={store.coverUrl}
                          alt=""
                          fill
                          sizes="(max-width: 768px) 100vw, (max-width: 1024px) 50vw, 33vw"
                          className="object-cover"
                        />
                      </div>
                    ) : (
                      <div className="h-44 bg-[var(--corp-pale-copper,#e9dad0)]" />
                    )}
                    <CardContent className="p-6">
                      <div className="flex items-center gap-3">
                        {store.logoUrl ? (
                          <CmsImage
                            src={store.logoUrl}
                            alt=""
                            width={48}
                            height={48}
                            className="h-12 w-12 rounded-lg border border-[var(--corp-border,#e5e3df)] bg-white object-contain"
                          />
                        ) : null}
                        <h2 className="text-xl font-semibold">
                          {pickLocalized("en", store.nameEn, store.nameAr)}
                        </h2>
                      </div>
                      {store.shortDescEn ? (
                        <p className="mt-4 line-clamp-3 text-sm text-[var(--corp-body,#59636d)]">
                          {pickLocalized("en", store.shortDescEn, store.shortDescAr)}
                        </p>
                      ) : null}
                      <span className="mt-5 inline-flex font-semibold text-[var(--corp-accent,#b77d5b)]">
                        Visit store <span aria-hidden="true" className="ms-2">-&gt;</span>
                      </span>
                    </CardContent>
                  </Card>
                </a>
              ))}
            </div>
          )}
        </div>
      </main>
      <Footer />
    </div>
  );
}
