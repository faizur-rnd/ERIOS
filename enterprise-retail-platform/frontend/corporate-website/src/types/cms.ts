export type PublishingStatus =
  | "DRAFT"
  | "REVIEW"
  | "APPROVED"
  | "SCHEDULED"
  | "PUBLISHED"
  | "ARCHIVED";

export type TranslationStatus = "NOT_STARTED" | "IN_PROGRESS" | "COMPLETED";

export interface BusinessDivisionDto {
  id: string;
  slug: string;
  categoryId?: string;
  nameEn: string;
  nameAr?: string;
  taglineEn?: string;
  taglineAr?: string;
  introEn?: string;
  introAr?: string;
  overviewEn?: string;
  overviewAr?: string;
  logoUrl?: string;
  bannerUrl?: string;
  contactEmail?: string;
  contactPhone?: string;
  whatsappNumber?: string;
  seoTitleEn?: string;
  seoTitleAr?: string;
  seoDescriptionEn?: string;
  seoDescriptionAr?: string;
  translationStatusAr: TranslationStatus;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
  displayOrder: number;
}

export interface BusinessLocationDto {
  id: string;
  businessId: string;
  nameEn: string;
  nameAr?: string;
  addressEn?: string;
  addressAr?: string;
  city: string;
  countryCode: string;
  countryNameEn: string;
  countryNameAr?: string;
  latitude?: number;
  longitude?: number;
  locationCategory: string;
  descriptionEn?: string;
  descriptionAr?: string;
  phone?: string;
  email?: string;
  publishingStatus: PublishingStatus;
}

export interface CmsBrandDto {
  id: string;
  slug: string;
  categoryId?: string;
  nameEn: string;
  nameAr?: string;
  shortDescEn?: string;
  shortDescAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  logoUrl?: string;
  coverUrl?: string;
  websiteUrl?: string;
  seoTitleEn?: string;
  seoTitleAr?: string;
  translationStatusAr: TranslationStatus;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
  displayOrder: number;
}

export interface CmsStoreProfileDto {
  id: string;
  slug: string;
  nameEn: string;
  nameAr?: string;
  shortDescEn?: string;
  shortDescAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  logoUrl?: string;
  coverUrl?: string;
  storefrontUrl: string;
  brandingJson: Record<string, unknown>;
  contentJson: Record<string, unknown>;
  translationStatusAr: TranslationStatus;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
  displayOrder: number;
}

export interface NewsArticleDto {
  id: string;
  slug: string;
  categoryId?: string;
  titleEn: string;
  titleAr?: string;
  summaryEn?: string;
  summaryAr?: string;
  contentEn?: string;
  contentAr?: string;
  authorName?: string;
  featuredImageUrl?: string;
  isFeatured: boolean;
  languageCode: string;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
}

export interface CareerVacancyDto {
  id: string;
  slug: string;
  businessId?: string;
  titleEn: string;
  titleAr?: string;
  department: string;
  countryCode: string;
  locationEn: string;
  locationAr?: string;
  employmentType: string;
  descriptionEn: string;
  descriptionAr?: string;
  responsibilitiesEn?: string;
  responsibilitiesAr?: string;
  requirementsEn?: string;
  requirementsAr?: string;
  expiresAt?: string;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
}

export interface GovernanceDocumentDto {
  id: string;
  titleEn: string;
  titleAr?: string;
  category: string;
  fileUrl: string;
  fileType: string;
  version: string;
  languageCode: string;
  accessLevel: string;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
}

export interface LeadershipProfileDto {
  id: string;
  fullNameEn: string;
  fullNameAr?: string;
  roleTitleEn: string;
  roleTitleAr?: string;
  boardType: "BOARD" | "EXECUTIVE" | "GOVERNANCE";
  bioEn?: string;
  bioAr?: string;
  photoUrl?: string;
  displayOrder: number;
  publishingStatus: PublishingStatus;
}

export interface CorporateInitiativeDto {
  id: string;
  slug: string;
  initiativeType: "ENVIRONMENTAL" | "SOCIAL" | "GOVERNANCE" | "CULTURE";
  titleEn: string;
  titleAr?: string;
  summaryEn?: string;
  summaryAr?: string;
  contentEn?: string;
  contentAr?: string;
  coverImageUrl?: string;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
}

export interface CmsDashboardStatsDto {
  totalBusinesses: number;
  publishedBusinesses: number;
  totalBrands: number;
  publishedBrands: number;
  corporatePages: number;
  newsArticles: number;
  activeVacancies: number;
  pendingEnquiries: number;
  draftContent: number;
  scheduledPublications: number;
}

export interface ContactEnquiryDto {
  id: string;
  referenceNumber: string;
  name: string;
  company?: string;
  email: string;
  phone?: string;
  countryCode?: string;
  enquiryType: string;
  businessId?: string;
  subject: string;
  message: string;
  status: string;
  createdAt: string;
}

export interface MediaAssetDto {
  id: string;
  fileName: string;
  originalName: string;
  mimeType: string;
  fileSize: number;
  publicUrl: string;
  category: string;
  altTextEn?: string;
  altTextAr?: string;
  createdAt: string;
}

export interface CmsAuditLogDto {
  id: string;
  actorName?: string;
  action: string;
  entityType: string;
  entityId?: string;
  details: Record<string, unknown>;
  createdAt: string;
}

export type SectionType =
  | "HERO"
  | "HERO_SLIDER"
  | "RICH_TEXT"
  | "IMAGE_TEXT"
  | "FEATURE_GRID"
  | "BUSINESS_CARDS"
  | "BRAND_CARDS"
  | "STATISTICS"
  | "TIMELINE"
  | "TESTIMONIALS"
  | "GALLERY"
  | "VIDEO"
  | "CTA"
  | "DOCUMENT_LIBRARY"
  | "NEWS_LISTING"
  | "CONTACT_SECTION"
  | "MAP"
  | "LEADERSHIP_GRID"
  | "COUNTRY_SELECTOR"
  | "REGIONAL_LIST";

export interface CmsModuleDto {
  id: string;
  moduleKey: string;
  moduleNameEn: string;
  moduleNameAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  routePath?: string;
  isEnabled: boolean;
  isCore: boolean;
  requiredRole?: string;
  displayOrder: number;
}

export interface CorporatePageDto {
  id: string;
  slug: string;
  pageType: string;
  titleEn: string;
  titleAr?: string;
  subtitleEn?: string;
  subtitleAr?: string;
  seoTitleEn?: string;
  seoTitleAr?: string;
  seoDescriptionEn?: string;
  seoDescriptionAr?: string;
  canonicalUrl?: string;
  ogImageUrl?: string;
  isIndexable: boolean;
  isEnabled?: boolean;
  allowedSectionTypes?: SectionType[];
  translationStatusAr: TranslationStatus;
  publishingStatus: PublishingStatus;
  scheduledAt?: string;
  publishedAt?: string;
  updatedAt?: string;
}

export interface PageSectionDto {
  id: string;
  pageId: string;
  sectionKey: string;
  sectionType: SectionType;
  displayOrder: number;
  isVisible: boolean;
  isLocked?: boolean;
  schemaVersion: number;
  payloadEn: Record<string, unknown>;
  payloadAr: Record<string, unknown>;
}

export interface CorporateProfileDto {
  id: string;
  orgNameEn: string;
  orgNameAr?: string;
  taglineEn?: string;
  taglineAr?: string;
  overviewEn?: string;
  overviewAr?: string;
  philosophyEn?: string;
  philosophyAr?: string;
  historyEn?: string;
  historyAr?: string;
  visionEn?: string;
  visionAr?: string;
  missionEn?: string;
  missionAr?: string;
  valuesJson: Array<Record<string, unknown>>;
  logoUrl?: string;
  faviconUrl?: string;
  publishingStatus: PublishingStatus;
}

export interface BusinessCategoryDto {
  id: string;
  slug: string;
  nameEn: string;
  nameAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  displayOrder: number;
}

export interface BrandCategoryDto {
  id: string;
  slug: string;
  nameEn: string;
  nameAr?: string;
  displayOrder: number;
}

export interface BusinessCapabilityDto {
  id: string;
  businessId: string;
  titleEn: string;
  titleAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  iconName?: string;
  displayOrder: number;
}

export interface BusinessServiceDto {
  id: string;
  businessId: string;
  titleEn: string;
  titleAr?: string;
  descriptionEn?: string;
  descriptionAr?: string;
  category?: string;
  displayOrder: number;
}

export interface CountryDto {
  code: string;
  nameEn: string;
  nameAr?: string;
  currencyCode?: string;
  timezone?: string;
  isGcc: boolean;
  isActive: boolean;
}

export interface TranslationItemDto {
  entityType: string;
  entityId: string;
  slug: string;
  titleEn: string;
  titleAr: string;
  translationStatusAr: TranslationStatus;
  publishingStatus: PublishingStatus;
}

export interface ContentRevisionDto {
  id: string;
  entityType: string;
  entityId: string;
  versionNumber: number;
  snapshot: Record<string, unknown>;
  changeNote?: string;
  createdAt: string;
}

export interface ContentApprovalDto {
  id: string;
  entityType: string;
  entityId: string;
  fromStatus: string;
  toStatus: string;
  reviewerName?: string;
  comment?: string;
  createdAt: string;
}

export interface EnquiryCommentDto {
  id: string;
  enquiryId: string;
  authorName?: string;
  comment: string;
  isInternal: boolean;
  createdAt: string;
}

export interface JobApplicationDto {
  id: string;
  vacancyId: string;
  applicantName: string;
  applicantEmail: string;
  phone?: string;
  countryCode?: string;
  coverLetter?: string;
  cvFileUrl?: string;
  cvFileName?: string;
  status: string;
  createdAt: string;
}

export interface PolicyDto {
  id: string;
  code: string;
  title: string;
  category: string;
  status: string;
  ownerUserId?: string;
  reviewDueAt?: string;
  description?: string;
  createdAt: string;
}

export interface RiskDto {
  id: string;
  code: string;
  title: string;
  category: string;
  likelihood: number;
  impact: number;
  riskScore: number;
  status: string;
  ownerUserId?: string;
  description?: string;
  createdAt: string;
}

export interface PolicyRequest {
  code: string;
  title: string;
  category?: string;
  status?: string;
  ownerUserId?: string;
  reviewDueAt?: string;
  description?: string;
}

export interface RiskRequest {
  code: string;
  title: string;
  category?: string;
  likelihood?: number;
  impact?: number;
  status?: string;
  ownerUserId?: string;
  description?: string;
}

export interface AccessReviewDto {
  id: string;
  name: string;
  description?: string;
  scopeType: string;
  scopeId?: string;
  reviewerIds: string[];
  status: "DRAFT" | "ACTIVE" | "COMPLETED" | "CANCELLED";
  dueDate: string;
  createdAt: string;
  completedAt?: string;
  decisions: ReviewDecisionDto[];
}

export interface ReviewDecisionDto {
  id: string;
  reviewId: string;
  userId: string;
  userName: string;
  roleId: string;
  roleName: string;
  decision: "APPROVE" | "REVOKE" | "PENDING";
  comment?: string;
  decidedAt?: string;
}

export interface ReviewDecisionRequest {
  decision: "APPROVE" | "REVOKE";
  comment?: string;
}
