import type {
  BrandCategoryDto,
  BusinessCapabilityDto,
  BusinessCategoryDto,
  BusinessDivisionDto,
  BusinessLocationDto,
  BusinessServiceDto,
  CareerVacancyDto,
  CmsBrandDto,
  CmsStoreProfileDto,
  CorporateInitiativeDto,
  CorporatePageDto,
  CorporateProfileDto,
  CountryDto,
  GovernanceDocumentDto,
  LeadershipProfileDto,
  NewsArticleDto,
  PageSectionDto,
} from "@/types/cms";

const explicitBackendOrigin = (
  process.env.INTERNAL_API_URL ||
  process.env.NEXT_PUBLIC_API_URL ||
  ""
).replace(/\/api\/?$/, "");

const isPreviewWithoutBackend =
  !explicitBackendOrigin &&
  Boolean(process.env.APPLET_ID || process.env.NGINX_PORT === "8080");

const apiOrigin =
  typeof window === "undefined"
    ? (isPreviewWithoutBackend ? "" : explicitBackendOrigin || "http://localhost:8080")
    : "";

const ssrBackendDisabled = typeof window === "undefined" && !apiOrigin;
const publicBaseUrl = `${apiOrigin}/api/cms/public`;

export function pickLocalized(
  locale: string,
  en?: string | null,
  ar?: string | null,
): string {
  if (locale === "ar" && ar && ar.trim().length > 0) return ar;
  return en ?? "";
}

function buildUrl(path: string, params?: Record<string, string>): string {
  const base = `${publicBaseUrl}${path}`;
  if (!params) return base;
  const search = new URLSearchParams(params).toString();
  return search ? `${base}?${search}` : base;
}

async function fetchPublicJson<T>(
  path: string,
  options?: {
    params?: Record<string, string>;
    headers?: Record<string, string>;
    noStore?: boolean;
  },
): Promise<T | null> {
  if (typeof window === "undefined" && ssrBackendDisabled) {
    return null;
  }

  try {
    const signal =
      typeof AbortSignal !== "undefined" && "timeout" in AbortSignal
        ? AbortSignal.timeout(10000)
        : undefined;

    const init: RequestInit & { next?: { revalidate?: number } } = {
      method: "GET",
      headers: options?.headers,
      signal,
    };

    if (typeof window === "undefined") {
      if (options?.noStore) {
        init.cache = "no-store";
      } else {
        init.next = { revalidate: 60 };
      }
    }

    const res = await fetch(buildUrl(path, options?.params), init);
    if (!res.ok) return null;
    const json = (await res.json()) as { data?: T };
    return json?.data ?? null;
  } catch {
    return null;
  }
}

async function safeGetList<T>(url: string, params?: Record<string, string>): Promise<T[]> {
  const data = await fetchPublicJson<T[]>(url, { params });
  return Array.isArray(data) ? data : [];
}

async function safeGetOne<T>(url: string): Promise<T | null> {
  return fetchPublicJson<T>(url);
}

async function postPublicJson<TResponse>(
  path: string,
  payload: unknown,
): Promise<TResponse> {
  const signal =
    typeof AbortSignal !== "undefined" && "timeout" in AbortSignal
      ? AbortSignal.timeout(10000)
      : undefined;

  const res = await fetch(`${publicBaseUrl}${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
    signal,
  });

  if (!res.ok) {
    throw new Error(`Request failed with status ${res.status}`);
  }

  const json = (await res.json()) as { data: TResponse };
  return json.data;
}

export const cmsPublicApi = {
  listBusinesses: () => safeGetList<BusinessDivisionDto>("/businesses"),
  getBusiness: (slug: string) => safeGetOne<BusinessDivisionDto>(`/businesses/${slug}`),
  getBusinessBrands: (slug: string) => safeGetList<CmsBrandDto>(`/businesses/${slug}/brands`),
  getBusinessCapabilities: (slug: string) =>
    safeGetList<BusinessCapabilityDto>(`/businesses/${slug}/capabilities`),
  getBusinessServices: (slug: string) =>
    safeGetList<BusinessServiceDto>(`/businesses/${slug}/services`),
  getBusinessLocations: (slug: string) =>
    safeGetList<BusinessLocationDto>(`/businesses/${slug}/locations`),
  getBusinessNews: (slug: string) => safeGetList<NewsArticleDto>(`/businesses/${slug}/news`),
  listBusinessCategories: () => safeGetList<BusinessCategoryDto>("/business-categories"),
  listBrands: (categoryId?: string) =>
    safeGetList<CmsBrandDto>("/brands", categoryId ? { categoryId } : undefined),
  getBrand: (slug: string) => safeGetOne<CmsBrandDto>(`/brands/${slug}`),
  listBrandCategories: () => safeGetList<BrandCategoryDto>("/brands/categories"),
  listStores: () => safeGetList<CmsStoreProfileDto>("/stores"),
  getStore: (slug: string) => safeGetOne<CmsStoreProfileDto>(`/stores/${slug}`),
  listPublishedPages: () => safeGetList<CorporatePageDto>("/pages"),
  getEnabledModules: () => safeGetList<string>("/modules/enabled"),
  getPage: (slug: string) =>
    safeGetOne<{ page: CorporatePageDto; sections: PageSectionDto[] }>(`/pages/${slug}`),
  async previewPage(
    slug: string,
    secret = process.env.CMS_PREVIEW_SECRET,
  ): Promise<{ page: CorporatePageDto; sections: PageSectionDto[] } | null> {
    return fetchPublicJson<{ page: CorporatePageDto; sections: PageSectionDto[] }>(
      `/pages/${slug}/preview`,
      {
        headers: secret ? { "X-CMS-Preview-Secret": secret } : undefined,
        noStore: true,
      },
    );
  },
  getCompanyProfile: () => safeGetOne<CorporateProfileDto>("/company"),
  listLeadership: () => safeGetList<LeadershipProfileDto>("/leadership"),
  listInitiatives: () => safeGetList<CorporateInitiativeDto>("/sustainability"),
  listResources: () => safeGetList<GovernanceDocumentDto>("/resources"),
  listCareers: () => safeGetList<CareerVacancyDto>("/careers"),
  getCareer: (slug: string) => safeGetOne<CareerVacancyDto>(`/careers/${slug}`),
  async applyToCareer(
    slug: string,
    payload: {
      applicantName: string;
      applicantEmail: string;
      phone?: string;
      countryCode?: string;
      coverLetter?: string;
      cvFileUrl?: string;
      cvFileName?: string;
      consentGiven: boolean;
    },
  ): Promise<{ applicationId: string; status: string }> {
    return postPublicJson<{ applicationId: string; status: string }>(
      `/careers/${slug}/applications`,
      payload,
    );
  },
  listLocations: (countryCode?: string) =>
    safeGetList<BusinessLocationDto>(
      "/locations",
      countryCode ? { countryCode } : undefined,
    ),
  listCountries: () => safeGetList<CountryDto>("/countries"),
  getBusinessesByCountry: (code: string) =>
    safeGetList<BusinessDivisionDto>(`/countries/${code}/businesses`),
  async search(q: string): Promise<{
    businesses: BusinessDivisionDto[];
    brands: CmsBrandDto[];
    news: NewsArticleDto[];
    careers: CareerVacancyDto[];
  }> {
    const res = await fetchPublicJson<{
      businesses: BusinessDivisionDto[];
      brands: CmsBrandDto[];
      news: NewsArticleDto[];
      careers: CareerVacancyDto[];
    }>(`/search?q=${encodeURIComponent(q)}`, { noStore: true });
    return res ?? { businesses: [], brands: [], news: [], careers: [] };
  },
  async listNews(): Promise<NewsArticleDto[]> {
    const data = await fetchPublicJson<{ content?: NewsArticleDto[] }>("/news");
    return Array.isArray(data?.content) ? data.content : [];
  },
  getArticle: (slug: string) => safeGetOne<NewsArticleDto>(`/news/${slug}`),
  async submitEnquiry(payload: {
    name: string;
    company?: string;
    email: string;
    phone?: string;
    countryCode?: string;
    enquiryType: string;
    businessId?: string;
    subject: string;
    message: string;
    consentGiven: boolean;
  }): Promise<{ referenceNumber: string; status: string }> {
    return postPublicJson<{ referenceNumber: string; status: string }>("/enquiries", payload);
  },
};
