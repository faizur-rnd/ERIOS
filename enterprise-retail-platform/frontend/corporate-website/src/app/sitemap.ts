import type { MetadataRoute } from "next";
import { INSIGHTS, SOLUTIONS } from "@/lib/siteContent";
import { cmsPublicApi } from "@/lib/cmsApi";

const siteUrl = process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai";

// Check if we're in a build environment without a live backend
const isBuildTime = !process.env.NEXT_PUBLIC_API_URL || process.env.NEXT_PUBLIC_API_URL === "http://localhost:8080";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const now = new Date();

  let businesses: any[] = [];
  let brands: any[] = [];
  let news: any[] = [];
  let careers: any[] = [];
  let cmsPages: any[] = [];

  if (!isBuildTime) {
    try {
      const results = await Promise.allSettled([
        cmsPublicApi.listBusinesses(),
        cmsPublicApi.listBrands(),
        cmsPublicApi.listNews(),
        cmsPublicApi.listCareers(),
        cmsPublicApi.listPublishedPages(),
      ]);
      businesses = results[0].status === "fulfilled" ? results[0].value : [];
      brands = results[1].status === "fulfilled" ? results[1].value : [];
      news = results[2].status === "fulfilled" ? results[2].value : [];
      careers = results[3].status === "fulfilled" ? results[3].value : [];
      cmsPages = results[4].status === "fulfilled" ? results[4].value : [];
    } catch {
      // Ignore errors during build
    }
  }

  const mainPages = [
    { path: "", priority: 1, changeFrequency: "daily" as const },
    { path: "/about", priority: 0.9, changeFrequency: "monthly" as const },
    { path: "/solutions", priority: 0.9, changeFrequency: "weekly" as const },
    { path: "/insights", priority: 0.9, changeFrequency: "weekly" as const },
    { path: "/careers", priority: 0.8, changeFrequency: "weekly" as const },
    { path: "/contact", priority: 0.8, changeFrequency: "monthly" as const },
  ];

  const solutionPages = SOLUTIONS.map((solution) => ({
    path: `/solutions/${solution.slug}`,
    priority: 0.8,
    changeFrequency: "monthly" as const,
  }));

  const insightPages = INSIGHTS.map((insight) => ({
    path: `/insights/${insight.slug}`,
    priority: 0.7,
    changeFrequency: "monthly" as const,
  }));

  const legalPages = [
    { path: "/privacy", priority: 0.4, changeFrequency: "yearly" as const },
    { path: "/terms", priority: 0.4, changeFrequency: "yearly" as const },
    { path: "/cookies", priority: 0.4, changeFrequency: "yearly" as const },
    {
      path: "/accessibility",
      priority: 0.4,
      changeFrequency: "yearly" as const,
    },
  ];

  const legacyPages = [
    "/demo",
    "/products",
    "/industries",
    "/enterprise-solutions",
    "/enterprise-integrations",
    "/products/ai-assistant",
    "/products/retail-analytics",
    "/products/inventory-intelligence",
    "/products/procurement-intelligence",
    "/products/demand-forecasting",
    "/products/knowledge-hub",
    "/products/executive-intelligence",
    "/products/store-operations",
    "/products/ai-agents",
  ].map((path) => ({
    path,
    priority: 0.6,
    changeFrequency: "monthly" as const,
  }));

  const localizedPaths = [
    "",
    "/company",
    "/company/leadership",
    "/company/culture",
    "/business",
    "/brands",
    "/sustainability",
    "/news",
    "/careers",
    "/corporate-resources",
    "/gcc-presence",
    "/partnerships",
    "/contact",
    "/search",
  ];

  const localizedPages = localizedPaths.flatMap((subPath) =>
    (["en", "ar"] as const).map((locale) => ({
      path: `/${locale}${subPath}`,
      priority: subPath === "" ? 1 : 0.85,
      changeFrequency: "weekly" as const,
      alternates: {
        languages: {
          en: `${siteUrl}/en${subPath}`,
          ar: `${siteUrl}/ar${subPath}`,
        },
      },
    })),
  );

  const dynamicCmsEntries = [
    ...businesses.flatMap((b) =>
      (["en", "ar"] as const).map((locale) => ({
        path: `/${locale}/business/${b.slug}`,
        priority: 0.8,
        changeFrequency: "weekly" as const,
      })),
    ),
    ...brands.flatMap((b) =>
      (["en", "ar"] as const).map((locale) => ({
        path: `/${locale}/brands/${b.slug}`,
        priority: 0.75,
        changeFrequency: "weekly" as const,
      })),
    ),
    ...news.flatMap((n) =>
      (["en", "ar"] as const).map((locale) => ({
        path: `/${locale}/news/${n.slug}`,
        priority: 0.7,
        changeFrequency: "monthly" as const,
      })),
    ),
    ...careers.flatMap((c) =>
      (["en", "ar"] as const).map((locale) => ({
        path: `/${locale}/careers/${c.slug}`,
        priority: 0.7,
        changeFrequency: "weekly" as const,
      })),
    ),
    ...cmsPages
      .filter((p) => p.isIndexable !== false && p.slug !== "home")
      .flatMap((p) =>
        (["en", "ar"] as const).map((locale) => ({
          path: `/${locale}/${p.slug.replace(/^\/+/, "")}`,
          priority: 0.8,
          changeFrequency: "weekly" as const,
        })),
      ),
  ];

  const allPages = [
    ...localizedPages,
    ...dynamicCmsEntries,
    ...mainPages,
    ...solutionPages,
    ...insightPages,
    ...legalPages,
    ...legacyPages,
  ];

  return allPages.map((page) => ({
    url: `${siteUrl}${page.path}`,
    lastModified: now,
    changeFrequency: page.changeFrequency,
    priority: page.priority,
  }));
}
