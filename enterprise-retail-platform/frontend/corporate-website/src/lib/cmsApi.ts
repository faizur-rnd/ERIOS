import axios from "axios";
import type {
  BrandCategoryDto,
  BusinessCapabilityDto,
  BusinessCategoryDto,
  BusinessDivisionDto,
  BusinessLocationDto,
  BusinessServiceDto,
  CareerVacancyDto,
  CmsAuditLogDto,
  CmsBrandDto,
  CmsDashboardStatsDto,
  CmsModuleDto,
  CmsStoreProfileDto,
  ContactEnquiryDto,
  ContentApprovalDto,
  ContentRevisionDto,
  CorporateInitiativeDto,
  CorporatePageDto,
  CorporateProfileDto,
  CountryDto,
  EnquiryCommentDto,
  GovernanceDocumentDto,
  JobApplicationDto,
  LeadershipProfileDto,
  MediaAssetDto,
  NewsArticleDto,
  PageSectionDto,
  TranslationItemDto,
  TranslationStatus,
  PolicyDto,
  RiskDto,
  PolicyRequest,
  RiskRequest,
  AccessReviewDto,
  ReviewDecisionDto,
  ReviewDecisionRequest,
} from "@/types/cms";
import type {
  ApplicationDto,
  PageResponse,
  PermissionDto,
  RoleDto,
  TenantDto,
  UserContext,
  UserDto,
  UserRoleAssignmentDto,
  UserStoreAssignmentDto,
  FeatureFlagViewDto,
  AnalyticsOrgScopesDto,
  ScopedAnalyticsSummaryDto,
  BillingPlanDto,
  SubscriptionDto,
  BillingInvoiceDto,
  BillingPaymentDto,
  BillingUsageSummaryDto,
  UUID,
} from "@/types/api";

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

const publicClient = axios.create({
  baseURL: `${apiOrigin}/api/cms/public`,
  timeout: 10000,
});

const adminClient = axios.create({
  baseURL: `${apiOrigin}/api/cms/admin`,
  timeout: 15000,
  withCredentials: true,
});

const identityClient = axios.create({
  baseURL: `${apiOrigin}/api/identity`,
  timeout: 15000,
  withCredentials: true,
});

const platformClient = axios.create({
  baseURL: `${apiOrigin}/api`,
  timeout: 15000,
  withCredentials: true,
});

let currentAccessToken: string | null = null;
let inFlightTokenRefresh: Promise<string | null> | null = null;

async function refreshAccessTokenSingleFlight(): Promise<string | null> {
  if (inFlightTokenRefresh) {
    return inFlightTokenRefresh;
  }
  inFlightTokenRefresh = (async () => {
    try {
      const refreshRes = await axios.post<{
        data?: { accessToken?: string };
      }>("/api/auth/refresh", {}, { withCredentials: true });
      const nextToken = refreshRes.data?.data?.accessToken ?? null;
      cmsAdminApi.setToken(nextToken);
      return nextToken;
    } catch {
      cmsAdminApi.setToken(null);
      return null;
    } finally {
      inFlightTokenRefresh = null;
    }
  })();
  return inFlightTokenRefresh;
}

function attachAuthInterceptors(client: typeof adminClient) {
  if (typeof window === "undefined") {
    return;
  }

  client.interceptors.request.use((config) => {
    if (!config.headers.Authorization && currentAccessToken) {
      config.headers.Authorization = `Bearer ${currentAccessToken}`;
    }
    return config;
  });

  client.interceptors.response.use(
    (response) => response,
    async (error) => {
      const original = error?.config as { _retried?: boolean; headers?: Record<string, string> } | undefined;
      if (error?.response?.status === 401 && original && !original._retried) {
        original._retried = true;
        const nextToken = await refreshAccessTokenSingleFlight();
        if (nextToken) {
          if (original.headers) {
            original.headers.Authorization = `Bearer ${nextToken}`;
          }
          return client(original);
        }
        if (!window.location.pathname.startsWith("/admin/login")) {
          const next = encodeURIComponent(window.location.pathname + window.location.search);
          window.location.replace(`/admin/login?next=${next}`);
        }
      }
      return Promise.reject(error);
    },
  );
}

attachAuthInterceptors(adminClient);
attachAuthInterceptors(identityClient);
attachAuthInterceptors(platformClient);

export function pickLocalized(
  locale: string,
  en?: string | null,
  ar?: string | null,
): string {
  if (locale === "ar" && ar && ar.trim().length > 0) return ar;
  return en ?? "";
}

async function safeGetList<T>(url: string, params?: Record<string, string>): Promise<T[]> {
  if (ssrBackendDisabled) {
    return [];
  }
  try {
    const res = await publicClient.get<{ data: T[] }>(url, { params });
    return Array.isArray(res.data?.data) ? res.data.data : [];
  } catch {
    return [];
  }
}

async function safeGetOne<T>(url: string): Promise<T | null> {
  if (ssrBackendDisabled) {
    return null;
  }
  try {
    const res = await publicClient.get<{ data: T }>(url);
    return res.data?.data ?? null;
  } catch {
    return null;
  }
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
    try {
      const res = await publicClient.get<{
        data: { page: CorporatePageDto; sections: PageSectionDto[] };
      }>(`/pages/${slug}/preview`, {
        headers: secret ? { "X-CMS-Preview-Secret": secret } : undefined,
      });
      return res.data?.data ?? null;
    } catch {
      return null;
    }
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
    const res = await publicClient.post<{ data: { applicationId: string; status: string } }>(
      `/careers/${slug}/applications`,
      payload,
    );
    return res.data.data;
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
    const res = await safeGetOne<{
      businesses: BusinessDivisionDto[];
      brands: CmsBrandDto[];
      news: NewsArticleDto[];
      careers: CareerVacancyDto[];
    }>(`/search?q=${encodeURIComponent(q)}`);
    return res ?? { businesses: [], brands: [], news: [], careers: [] };
  },
  async listNews(): Promise<NewsArticleDto[]> {
    try {
      const res = await publicClient.get<{ data: { content?: NewsArticleDto[] } }>(
        "/news",
      );
      return Array.isArray(res.data?.data?.content) ? res.data.data.content : [];
    } catch {
      return [];
    }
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
    const res = await publicClient.post<{
      data: { referenceNumber: string; status: string };
    }>("/enquiries", payload);
    return res.data.data;
  },
};

export const cmsAdminApi = {
  setToken(token: string | null) {
    currentAccessToken = token;
    const clients = [adminClient, identityClient, platformClient];
    for (const c of clients) {
      if (token) {
        c.defaults.headers.common.Authorization = `Bearer ${token}`;
      } else {
        delete c.defaults.headers.common.Authorization;
      }
    }
  },
  async getDashboard(): Promise<CmsDashboardStatsDto | null> {
    try {
      const res = await adminClient.get<{ data: CmsDashboardStatsDto }>("/dashboard");
      return res.data.data;
    } catch {
      return null;
    }
  },
  async listBusinesses(): Promise<BusinessDivisionDto[]> {
    try {
      const res = await adminClient.get<{ data: BusinessDivisionDto[] }>("/businesses");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createBusiness(payload: Partial<BusinessDivisionDto>): Promise<BusinessDivisionDto> {
    const res = await adminClient.post<{ data: BusinessDivisionDto }>("/businesses", payload);
    return res.data.data;
  },
  async publishBusiness(id: string): Promise<BusinessDivisionDto> {
    const res = await adminClient.post<{ data: BusinessDivisionDto }>(`/businesses/${id}/publish`);
    return res.data.data;
  },
  async listBrands(): Promise<CmsBrandDto[]> {
    try {
      const res = await adminClient.get<{ data: CmsBrandDto[] }>("/brands");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createBrand(payload: Partial<CmsBrandDto>): Promise<CmsBrandDto> {
    const res = await adminClient.post<{ data: CmsBrandDto }>("/brands", payload);
    return res.data.data;
  },
  async listEnquiries(): Promise<ContactEnquiryDto[]> {
    try {
      const res = await adminClient.get<{ data: ContactEnquiryDto[] }>("/enquiries");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async updateEnquiryStatus(id: string, status: string): Promise<ContactEnquiryDto> {
    const res = await adminClient.patch<{ data: ContactEnquiryDto }>(
      `/enquiries/${id}/status`,
      { status },
    );
    return res.data.data;
  },
  async listMedia(): Promise<MediaAssetDto[]> {
    try {
      const res = await adminClient.get<{ data: MediaAssetDto[] }>("/media");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async listAuditLogs(): Promise<CmsAuditLogDto[]> {
    try {
      const res = await adminClient.get<{ data: CmsAuditLogDto[] }>("/audit-logs");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async updateBusiness(id: string, payload: Partial<BusinessDivisionDto>): Promise<BusinessDivisionDto> {
    const res = await adminClient.put<{ data: BusinessDivisionDto }>(`/businesses/${id}`, payload);
    return res.data.data;
  },
  async deleteBusiness(id: string): Promise<void> {
    await adminClient.delete(`/businesses/${id}`);
  },
  async unpublishBusiness(id: string): Promise<BusinessDivisionDto> {
    const res = await adminClient.post<{ data: BusinessDivisionDto }>(`/businesses/${id}/unpublish`);
    return res.data.data;
  },
  async listPages(): Promise<CorporatePageDto[]> {
    try {
      const res = await adminClient.get<{ data: CorporatePageDto[] }>("/pages");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async getPage(id: string): Promise<CorporatePageDto | null> {
    try {
      const res = await adminClient.get<{ data: CorporatePageDto }>(`/pages/${id}`);
      return res.data.data ?? null;
    } catch {
      return null;
    }
  },
  async createPage(payload: Partial<CorporatePageDto>): Promise<CorporatePageDto> {
    const res = await adminClient.post<{ data: CorporatePageDto }>("/pages", payload);
    return res.data.data;
  },
  async updatePage(id: string, payload: Partial<CorporatePageDto>): Promise<CorporatePageDto> {
    const res = await adminClient.put<{ data: CorporatePageDto }>(`/pages/${id}`, payload);
    return res.data.data;
  },
  async deletePage(id: string): Promise<void> {
    await adminClient.delete(`/pages/${id}`);
  },
  async publishPage(id: string): Promise<CorporatePageDto> {
    const res = await adminClient.post<{ data: CorporatePageDto }>(`/pages/${id}/publish`);
    return res.data.data;
  },
  async unpublishPage(id: string): Promise<CorporatePageDto> {
    const res = await adminClient.post<{ data: CorporatePageDto }>(`/pages/${id}/unpublish`);
    return res.data.data;
  },
  async schedulePage(id: string, scheduledAt: string, comment?: string): Promise<CorporatePageDto> {
    const res = await adminClient.post<{ data: CorporatePageDto }>(`/pages/${id}/schedule`, {
      scheduledAt,
      comment,
    });
    return res.data.data;
  },
  async listPageSections(pageId: string): Promise<PageSectionDto[]> {
    try {
      const res = await adminClient.get<{ data: PageSectionDto[] }>(`/pages/${pageId}/sections`);
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async addPageSection(pageId: string, payload: Partial<PageSectionDto>): Promise<PageSectionDto> {
    const res = await adminClient.post<{ data: PageSectionDto }>(`/pages/${pageId}/sections`, payload);
    return res.data.data;
  },
  async updatePageSection(
    pageId: string,
    sectionId: string,
    payload: Partial<PageSectionDto>,
  ): Promise<PageSectionDto> {
    const res = await adminClient.put<{ data: PageSectionDto }>(
      `/pages/${pageId}/sections/${sectionId}`,
      payload,
    );
    return res.data.data;
  },
  async deletePageSection(pageId: string, sectionId: string): Promise<void> {
    await adminClient.delete(`/pages/${pageId}/sections/${sectionId}`);
  },
  async reorderPageSections(pageId: string, sectionIds: string[]): Promise<PageSectionDto[]> {
    const res = await adminClient.post<{ data: PageSectionDto[] }>(
      `/pages/${pageId}/sections/reorder`,
      sectionIds,
    );
    return res.data.data ?? [];
  },
  async duplicatePageSection(pageId: string, sectionId: string): Promise<PageSectionDto> {
    const res = await adminClient.post<{ data: PageSectionDto }>(
      `/pages/${pageId}/sections/${sectionId}/duplicate`,
    );
    return res.data.data;
  },
  async listNews(): Promise<NewsArticleDto[]> {
    try {
      const res = await adminClient.get<{ data: NewsArticleDto[] }>("/news");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createNews(payload: Partial<NewsArticleDto>): Promise<NewsArticleDto> {
    const res = await adminClient.post<{ data: NewsArticleDto }>("/news", payload);
    return res.data.data;
  },
  async updateNews(id: string, payload: Partial<NewsArticleDto>): Promise<NewsArticleDto> {
    const res = await adminClient.put<{ data: NewsArticleDto }>(`/news/${id}`, payload);
    return res.data.data;
  },
  async publishNews(id: string): Promise<NewsArticleDto> {
    const res = await adminClient.post<{ data: NewsArticleDto }>(`/news/${id}/publish`);
    return res.data.data;
  },
  async deleteNews(id: string): Promise<void> {
    await adminClient.delete(`/news/${id}`);
  },
  async listCareers(): Promise<CareerVacancyDto[]> {
    try {
      const res = await adminClient.get<{ data: CareerVacancyDto[] }>("/careers");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createCareer(payload: Partial<CareerVacancyDto>): Promise<CareerVacancyDto> {
    const res = await adminClient.post<{ data: CareerVacancyDto }>("/careers", payload);
    return res.data.data;
  },
  async updateCareer(id: string, payload: Partial<CareerVacancyDto>): Promise<CareerVacancyDto> {
    const res = await adminClient.put<{ data: CareerVacancyDto }>(`/careers/${id}`, payload);
    return res.data.data;
  },
  async deleteCareer(id: string): Promise<void> {
    await adminClient.delete(`/careers/${id}`);
  },
  async listCareerApplications(vacancyId: string): Promise<JobApplicationDto[]> {
    try {
      const res = await adminClient.get<{ data: JobApplicationDto[] }>(
        `/careers/${vacancyId}/applications`,
      );
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async uploadMedia(
    file: File,
    metadata?: {
      category?: string;
      altTextEn?: string;
      altTextAr?: string;
      captionEn?: string;
      captionAr?: string;
    },
  ): Promise<MediaAssetDto> {
    const form = new FormData();
    form.append("file", file);
    if (metadata?.category) form.append("category", metadata.category);
    if (metadata?.altTextEn) form.append("altTextEn", metadata.altTextEn);
    if (metadata?.altTextAr) form.append("altTextAr", metadata.altTextAr);
    if (metadata?.captionEn) form.append("captionEn", metadata.captionEn);
    if (metadata?.captionAr) form.append("captionAr", metadata.captionAr);
    const res = await adminClient.post<{ data: MediaAssetDto }>("/media/upload", form, {
      headers: { "Content-Type": "multipart/form-data" },
    });
    return res.data.data;
  },
  async deleteMedia(id: string): Promise<void> {
    await adminClient.delete(`/media/${id}`);
  },
  async getEnquiryDetail(
    id: string,
  ): Promise<{ enquiry: ContactEnquiryDto; comments: EnquiryCommentDto[] } | null> {
    try {
      const res = await adminClient.get<{
        data: { enquiry: ContactEnquiryDto; comments: EnquiryCommentDto[] };
      }>(`/enquiries/${id}`);
      return res.data.data;
    } catch {
      return null;
    }
  },
  async addEnquiryComment(id: string, comment: string, isInternal = true): Promise<EnquiryCommentDto> {
    const res = await adminClient.post<{ data: EnquiryCommentDto }>(`/enquiries/${id}/comments`, {
      comment,
      isInternal,
    });
    return res.data.data;
  },
  async listResources(): Promise<GovernanceDocumentDto[]> {
    try {
      const res = await adminClient.get<{ data: GovernanceDocumentDto[] }>("/resources");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createResource(payload: Partial<GovernanceDocumentDto>): Promise<GovernanceDocumentDto> {
    const res = await adminClient.post<{ data: GovernanceDocumentDto }>("/resources", payload);
    return res.data.data;
  },
  async deleteResource(id: string): Promise<void> {
    await adminClient.delete(`/resources/${id}`);
  },
  async getCorporateProfile(): Promise<CorporateProfileDto | null> {
    try {
      const res = await adminClient.get<{ data: CorporateProfileDto }>("/corporate-profile");
      return res.data.data ?? null;
    } catch {
      return null;
    }
  },
  async updateCorporateProfile(payload: Partial<CorporateProfileDto>): Promise<CorporateProfileDto> {
    const res = await adminClient.put<{ data: CorporateProfileDto }>("/corporate-profile", payload);
    return res.data.data;
  },
  async getTranslationStatus(): Promise<TranslationItemDto[]> {
    try {
      const res = await adminClient.get<{ data: TranslationItemDto[] }>("/translations/status");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async updateTranslationStatus(
    entityType: string,
    entityId: string,
    status: TranslationStatus,
  ): Promise<void> {
    await adminClient.put(`/translations/${entityType}/${entityId}/status`, { status });
  },
  async transitionWorkflow(
    entityType: string,
    entityId: string,
    toStatus: string,
    comment?: string,
    scheduledAt?: string,
  ): Promise<unknown> {
    const res = await adminClient.post<{ data: unknown }>(
      `/workflow/${entityType}/${entityId}/transition`,
      { toStatus, comment, scheduledAt },
    );
    return res.data.data;
  },
  async listModules(): Promise<CmsModuleDto[]> {
    try {
      const res = await adminClient.get<{ data: CmsModuleDto[] }>("/modules");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async toggleModule(id: string, isEnabled: boolean): Promise<CmsModuleDto> {
    const res = await adminClient.put<{ data: CmsModuleDto }>(`/modules/${id}/toggle`, {
      isEnabled,
    });
    return res.data.data;
  },
  async listApplications(): Promise<ApplicationDto[]> {
    try {
      const res = await platformClient.get<{ data: ApplicationDto[] }>("/applications");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createApplication(payload: Partial<ApplicationDto>): Promise<ApplicationDto> {
    const res = await platformClient.post<{ data: ApplicationDto }>("/applications", payload);
    return res.data.data;
  },
  async resolveContext(): Promise<UserContext | null> {
    try {
      const res = await identityClient.get<{ data: UserContext }>("/context");
      return res.data.data ?? null;
    } catch {
      return null;
    }
  },
  async listUsers(): Promise<UserDto[]> {
    try {
      const res = await identityClient.get<{ data: PageResponse<UserDto> }>("/users");
      return res.data.data?.content ?? [];
    } catch {
      return [];
    }
  },
  async createUser(payload: { email: string; firstName?: string; lastName?: string; username?: string }): Promise<UserDto> {
    const res = await identityClient.post<{ data: UserDto }>("/users", payload);
    return res.data.data;
  },
  async getUser(id: UUID): Promise<UserDto | null> {
    try {
      const res = await identityClient.get<{ data: UserDto }>(`/users/${id}`);
      return res.data.data ?? null;
    } catch {
      return null;
    }
  },
  async updateUser(id: UUID, payload: Partial<UserDto>): Promise<UserDto> {
    const res = await identityClient.put<{ data: UserDto }>(`/users/${id}`, payload);
    return res.data.data;
  },
  async deleteUser(id: UUID): Promise<void> {
    await identityClient.delete(`/users/${id}`);
  },
  async listRoles(): Promise<RoleDto[]> {
    try {
      const res = await identityClient.get<{ data: RoleDto[] }>("/roles");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async listPermissions(): Promise<PermissionDto[]> {
    try {
      const res = await identityClient.get<{ data: PermissionDto[] }>("/permissions");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async assignRole(userId: UUID, payload: { roleId: UUID; scopeType: string; scopeId?: UUID }): Promise<UserRoleAssignmentDto> {
    const res = await identityClient.post<{ data: UserRoleAssignmentDto }>(`/users/${userId}/roles`, payload);
    return res.data.data;
  },
  async getUserRoleAssignments(userId: UUID): Promise<UserRoleAssignmentDto[]> {
    try {
      const res = await identityClient.get<{ data: UserRoleAssignmentDto[] }>(`/users/${userId}/roles`);
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async assignStore(userId: UUID, payload: { storeId: UUID; roleName?: string }): Promise<UserStoreAssignmentDto> {
    const res = await identityClient.post<{ data: UserStoreAssignmentDto }>(`/users/${userId}/store-assignments`, payload);
    return res.data.data;
  },
  async getUserStoreAssignments(userId: UUID): Promise<UserStoreAssignmentDto[]> {
    try {
      const res = await identityClient.get<{ data: UserStoreAssignmentDto[] }>(`/users/${userId}/store-assignments`);
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async removeRole(userId: UUID, roleId: UUID, scopeType?: string, scopeId?: UUID): Promise<void> {
    await identityClient.delete(`/users/${userId}/roles/${roleId}`, {
      params: { scopeType, scopeId },
    });
  },
  async removeStoreAssignment(userId: UUID, storeId: UUID): Promise<void> {
    await identityClient.delete(`/users/${userId}/store-assignments/${storeId}`);
  },
  async listStoreProfiles(): Promise<CmsStoreProfileDto[]> {
    try {
      const res = await adminClient.get<{ data: CmsStoreProfileDto[] }>("/stores");
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createStoreProfile(payload: Partial<CmsStoreProfileDto>): Promise<CmsStoreProfileDto> {
    const res = await adminClient.post<{ data: CmsStoreProfileDto }>("/stores", payload);
    return res.data.data;
  },
  async updateStoreProfile(id: string, payload: Partial<CmsStoreProfileDto>): Promise<CmsStoreProfileDto> {
    const res = await adminClient.put<{ data: CmsStoreProfileDto }>(`/stores/${id}`, payload);
    return res.data.data;
  },
  async publishStoreProfile(id: string): Promise<CmsStoreProfileDto> {
    const res = await adminClient.post<{ data: CmsStoreProfileDto }>(`/stores/${id}/publish`);
    return res.data.data;
  },
  async unpublishStoreProfile(id: string): Promise<CmsStoreProfileDto> {
    const res = await adminClient.post<{ data: CmsStoreProfileDto }>(`/stores/${id}/unpublish`);
    return res.data.data;
  },
  async deleteStoreProfile(id: string): Promise<void> {
    await adminClient.delete(`/stores/${id}`);
  },
  async updateModule(id: string, payload: Partial<CmsModuleDto>): Promise<CmsModuleDto> {
    const res = await adminClient.put<{ data: CmsModuleDto }>(`/modules/${id}`, payload);
    return res.data.data;
  },
  async createModule(payload: Partial<CmsModuleDto>): Promise<CmsModuleDto> {
    const res = await adminClient.post<{ data: CmsModuleDto }>("/modules", payload);
    return res.data.data;
  },
  async deleteModule(id: string): Promise<void> {
    await adminClient.delete(`/modules/${id}`);
  },
  async listTenants(): Promise<TenantDto[]> {
    try {
      const res = await platformClient.get<{ data: PageResponse<TenantDto> | TenantDto[] }>("/tenants");
      const data = res.data?.data;
      if (Array.isArray(data)) return data;
      return data?.content ?? [];
    } catch {
      return [];
    }
  },
  async createTenant(payload: Partial<TenantDto>): Promise<TenantDto> {
    const res = await platformClient.post<{ data: TenantDto }>("/tenants", payload);
    return res.data.data;
  },
  async getRevisions(entityType: string, entityId: string): Promise<ContentRevisionDto[]> {
    try {
      const res = await adminClient.get<{ data: ContentRevisionDto[] }>(
        `/revisions/${entityType}/${entityId}`,
      );
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async getApprovals(entityType: string, entityId: string): Promise<ContentApprovalDto[]> {
    try {
      const res = await adminClient.get<{ data: ContentApprovalDto[] }>(
        `/approvals/${entityType}/${entityId}`,
      );
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async listPolicies(): Promise<PolicyDto[]> {
    try {
      const res = await platformClient.get<{ data: PageResponse<PolicyDto> | PolicyDto[] }>("/grc/policies");
      const data = res.data?.data;
      if (Array.isArray(data)) return data;
      return data?.content ?? [];
    } catch {
      return [];
    }
  },
  async createPolicy(payload: PolicyRequest): Promise<PolicyDto> {
    const res = await platformClient.post<{ data: PolicyDto }>("/grc/policies", payload);
    return res.data.data;
  },
  async listRisks(): Promise<RiskDto[]> {
    try {
      const res = await platformClient.get<{ data: PageResponse<RiskDto> | RiskDto[] }>("/grc/risks");
      const data = res.data?.data;
      if (Array.isArray(data)) return data;
      return data?.content ?? [];
    } catch {
      return [];
    }
  },
  async createRisk(payload: RiskRequest): Promise<RiskDto> {
    const res = await platformClient.post<{ data: RiskDto }>("/grc/risks", payload);
    return res.data.data;
  },
  async updateRiskStatus(riskId: string, status: string): Promise<RiskDto> {
    const res = await platformClient.post<{ data: RiskDto }>(`/grc/risks/${riskId}/status`, { status });
    return res.data.data;
  },
  async getComplianceSummary(): Promise<Record<string, unknown>> {
    try {
      const res = await platformClient.get<{ data: Record<string, unknown> }>("/grc/summary");
      return res.data.data ?? {};
    } catch {
      return {};
    }
  },
  async listAccessReviews(): Promise<AccessReviewDto[]> {
    try {
      const res = await platformClient.get<{ data: PageResponse<AccessReviewDto> | AccessReviewDto[] }>("/access-reviews");
      const data = res.data?.data;
      if (Array.isArray(data)) return data;
      return data?.content ?? [];
    } catch {
      return [];
    }
  },
  async createAccessReview(payload: {
    name: string;
    description?: string;
    scopeType: string;
    scopeId?: string;
    reviewerIds: string[];
    dueDate: string;
  }): Promise<AccessReviewDto> {
    const res = await platformClient.post<{ data: AccessReviewDto }>("/access-reviews", payload);
    return res.data.data;
  },
  async submitReviewDecision(
    decisionId: string,
    payload: ReviewDecisionRequest,
  ): Promise<ReviewDecisionDto> {
    const res = await platformClient.post<{ data: ReviewDecisionDto }>(
      `/access-reviews/decisions/${decisionId}`,
      payload,
    );
    return res.data.data;
  },
  async listFeatureFlags(tenantId?: string): Promise<FeatureFlagViewDto[]> {
    try {
      const res = await platformClient.get<{ data: FeatureFlagViewDto[] }>("/feature-flags", {
        params: tenantId ? { tenantId } : undefined,
      });
      return res.data.data ?? [];
    } catch {
      return [];
    }
  },
  async createFeatureFlag(payload: {
    flagKey: string;
    name: string;
    description?: string;
    category?: string;
    defaultEnabled?: boolean;
    rolloutPercentage?: number;
    environmentScope?: string;
  }): Promise<FeatureFlagViewDto> {
    const res = await platformClient.post<{ data: FeatureFlagViewDto }>("/feature-flags", payload);
    return res.data.data;
  },
  async setTenantFeatureFlag(
    flagKey: string,
    payload: { enabled: boolean; rolloutPercentage?: number; reason?: string },
    tenantId?: string,
  ): Promise<FeatureFlagViewDto> {
    const res = await platformClient.put<{ data: FeatureFlagViewDto }>(
      `/feature-flags/${encodeURIComponent(flagKey)}/tenant`,
      payload,
      { params: tenantId ? { tenantId } : undefined },
    );
    return res.data.data;
  },
  async resetTenantFeatureFlag(flagKey: string, tenantId?: string): Promise<void> {
    await platformClient.delete(`/feature-flags/${encodeURIComponent(flagKey)}/tenant`, {
      params: tenantId ? { tenantId } : undefined,
    });
  },
  async getAnalyticsOrgScopes(): Promise<AnalyticsOrgScopesDto | null> {
    try {
      const res = await platformClient.get<{ data: AnalyticsOrgScopesDto }>("/analytics/org-scopes");
      return res.data.data ?? null;
    } catch {
      return null;
    }
  },
  async getScopedAnalyticsSummary(params: {
    scopeType: "TENANT" | "COUNTRY" | "REGION" | "LEGAL_ENTITY" | "STORE";
    scopeId?: string;
    startDate?: string;
    endDate?: string;
  }): Promise<ScopedAnalyticsSummaryDto | null> {
    const res = await platformClient.get<{ data: ScopedAnalyticsSummaryDto }>(
      "/analytics/scoped-summary",
      { params },
    );
    return res.data.data ?? null;
  },
  async getBillingUsage(): Promise<BillingUsageSummaryDto | null> {
    try {
      const res = await platformClient.get<BillingUsageSummaryDto>("/billing/usage");
      return res.data ?? null;
    } catch {
      return null;
    }
  },
  async listBillingPlans(): Promise<BillingPlanDto[]> {
    try {
      const res = await platformClient.get<BillingPlanDto[]>("/billing/plans");
      return Array.isArray(res.data) ? res.data : [];
    } catch {
      return [];
    }
  },
  async createSubscription(
    planId: string,
    billingCycle: "MONTHLY" | "ANNUAL" = "MONTHLY",
    quantity = 1,
  ): Promise<SubscriptionDto> {
    const res = await platformClient.post<SubscriptionDto>("/billing/subscription", null, {
      params: { planId, billingCycle, quantity },
    });
    return res.data;
  },
  async upgradeSubscription(
    planId: string,
    billingCycle: "MONTHLY" | "ANNUAL" = "MONTHLY",
  ): Promise<SubscriptionDto> {
    const res = await platformClient.put<SubscriptionDto>("/billing/subscription/upgrade", null, {
      params: { planId, billingCycle },
    });
    return res.data;
  },
  async cancelSubscription(cancelAtPeriodEnd = true): Promise<SubscriptionDto> {
    const res = await platformClient.post<SubscriptionDto>("/billing/subscription/cancel", null, {
      params: { cancelAtPeriodEnd },
    });
    return res.data;
  },
  async pauseSubscription(): Promise<SubscriptionDto> {
    const res = await platformClient.post<SubscriptionDto>("/billing/subscription/pause");
    return res.data;
  },
  async resumeSubscription(): Promise<SubscriptionDto> {
    const res = await platformClient.post<SubscriptionDto>("/billing/subscription/resume");
    return res.data;
  },
  async listInvoices(): Promise<BillingInvoiceDto[]> {
    try {
      const res = await platformClient.get<PageResponse<BillingInvoiceDto>>("/billing/invoices");
      return res.data?.content ?? [];
    } catch {
      return [];
    }
  },
  async payInvoice(
    invoiceId: string,
    paymentMethod = "card",
    paymentProvider = "stripe",
  ): Promise<BillingPaymentDto> {
    const res = await platformClient.post<BillingPaymentDto>(
      `/billing/invoices/${invoiceId}/pay`,
      null,
      { params: { paymentMethod, paymentProvider } },
    );
    return res.data;
  },
  async listPayments(): Promise<BillingPaymentDto[]> {
    try {
      const res = await platformClient.get<PageResponse<BillingPaymentDto>>("/billing/payments");
      return res.data?.content ?? [];
    } catch {
      return [];
    }
  },
};