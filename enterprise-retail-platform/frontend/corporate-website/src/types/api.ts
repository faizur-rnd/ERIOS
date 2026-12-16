export type UUID = string;

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  message?: string;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

export interface TenantDto {
  id: string;
  code: string;
  name: string;
  displayName: string;
  description?: string;
  branding?: Record<string, unknown>;
}

export interface LegalEntityDto {
  id: string;
  code: string;
  name: string;
  legalName: string;
  registrationNumber?: string;
  vatNumber?: string;
  address?: AddressDto;
}

export interface CountryDto {
  id: string;
  code: string;
  name: string;
  currencyCode: string;
  locale: string;
  timezone: string;
}

export interface StoreLocatorDto {
  id: string;
  code: string;
  name: string;
  displayName: string;
  storeType: string;
  address?: AddressDto;
  phone?: string;
  email?: string;
  openingHours?: Record<string, unknown>;
  latitude?: number;
  longitude?: number;
  distanceKm?: number;
  features?: string[];
}

export interface AddressDto {
  line1?: string;
  line2?: string;
  city?: string;
  stateProvince?: string;
  postalCode?: string;
  countryCode?: string;
  formattedAddress?: string;
}

export interface InquiryRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  subject: string;
  message: string;
  tenantCode?: string;
  storeCode?: string;
  inquiryType?: "GENERAL" | "SUPPORT" | "SALES" | "PARTNERSHIP" | "CAREERS" | "COMPLIANCE";
}

export interface InquiryResponseDto {
  referenceId: string;
  status: string;
  message: string;
}

export interface CareerDto {
  id: string;
  title: string;
  department: string;
  location: string;
  jobType: "FULL_TIME" | "PART_TIME" | "CONTRACT" | "INTERN";
  description: string;
  requirements: string;
  tenantCode: string;
  tenantName: string;
  postedAt: string;
  expiresAt: string;
}

export interface StoreSearchParams {
  tenantCode?: string;
  countryCode?: string;
  city?: string;
  storeType?: string;
  latitude?: number;
  longitude?: number;
  radiusKm?: number;
  search?: string;
  page?: number;
  size?: number;
}

export interface UserDto {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  tenantCode: string;
  tenantName: string;
  roleAssignments?: UserRoleAssignmentDto[];
  storeAssignments?: UserStoreAssignmentDto[];
  createdAt: string;
  updatedAt: string;
  status: string;
}

export interface UserContext {
  user: {
    id: string;
    email: string;
    firstName: string;
    lastName: string;
    roles: RoleDto[];
    permissions: PermissionDto[];
    tenantCode: string;
    tenantName: string;
  };
  tenant: {
    id: string;
    code: string;
    name: string;
  };
  roles: RoleDto[];
  permissions: PermissionDto[];
}

export interface UserRoleAssignmentDto {
  id: string;
  userId: string;
  roleId: string;
  roleName: string;
  scopeType: string;
  scopeId?: string;
  grantedAt: string;
}

export interface UserStoreAssignmentDto {
  id: string;
  userId: string;
  storeId: string;
  storeCode: string;
  roleName: string;
  assignedAt: string;
}

export interface RoleDto {
  id: string;
  name: string;
  description?: string;
  scopeType: string;
  scopeId?: string;
  createdAt: string;
}

export interface PermissionDto {
  id: string;
  name: string;
  resource: string;
  action: string;
  description?: string;
}

export interface ApplicationDto {
  id: string;
  name: string;
  description?: string;
  clientId: string;
  clientSecret?: string;
  redirectUris: string[];
  postLogoutUris: string[];
  scopes: string[];
  revoked: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CmsAuthSession {
  accessToken: string;
  expiresAt: number;
  user: CmsAuthUser;
}

export interface CmsAuthUser {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  username: string;
  roles: string[];
  permissions: string[];
}