import axios, { AxiosInstance, AxiosError } from "axios";
import type { ApiResponse, PageResponse, TenantDto, LegalEntityDto, CountryDto, StoreLocatorDto, StoreSearchParams, InquiryRequest, InquiryResponseDto, CareerDto } from "@/types/api";

class PublicApiClient {
  private client: AxiosInstance;

  constructor() {
    this.client = axios.create({
      baseURL: "/api/public",
      timeout: 30000,
      headers: {
        "Content-Type": "application/json",
      },
    });

    this.setupInterceptors();
  }

  private setupInterceptors() {
    this.client.interceptors.response.use(
      (response) => response,
      (error: AxiosError) => {
        return Promise.reject(this.normalizeError(error));
      }
    );
  }

  private normalizeError(error: AxiosError): Error {
    if (error.response?.data) {
      const data = error.response.data as { message?: string; code?: string };
      return new Error(data.message || "An error occurred");
    }
    return new Error(error.message || "Network error");
  }

  // Tenant/Brand Information
  async getTenant(tenantCode: string): Promise<TenantDto> {
    const response = await this.client.get<ApiResponse<TenantDto>>(`/tenants/${tenantCode}`);
    return response.data.data;
  }

  async getTenantLegalEntities(tenantCode: string): Promise<LegalEntityDto[]> {
    const response = await this.client.get<ApiResponse<LegalEntityDto[]>>(`/tenants/${tenantCode}/legal-entities`);
    return response.data.data;
  }

  // Store Locator
  async findStores(params: StoreSearchParams): Promise<PageResponse<StoreLocatorDto>> {
    const response = await this.client.get<ApiResponse<PageResponse<StoreLocatorDto>>>("/stores", { params });
    return response.data.data;
  }

  async getStore(storeId: string): Promise<StoreLocatorDto> {
    const response = await this.client.get<ApiResponse<StoreLocatorDto>>(`/stores/${storeId}`);
    return response.data.data;
  }

  // Countries
  async listCountries(): Promise<CountryDto[]> {
    const response = await this.client.get<ApiResponse<CountryDto[]>>("/countries");
    return response.data.data;
  }

  async getCountry(countryCode: string): Promise<CountryDto> {
    const response = await this.client.get<ApiResponse<CountryDto>>(`/countries/${countryCode}`);
    return response.data.data;
  }

  // Inquiry/Contact Form
  async submitInquiry(request: InquiryRequest): Promise<InquiryResponseDto> {
    const response = await this.client.post<ApiResponse<InquiryResponseDto>>("/inquiries", request);
    return response.data.data;
  }

  // Career Opportunities
  async listCareers(params?: {
    tenantCode?: string;
    countryCode?: string;
    department?: string;
    jobType?: string;
    page?: number;
    size?: number;
  }): Promise<PageResponse<CareerDto>> {
    const response = await this.client.get<ApiResponse<PageResponse<CareerDto>>>("/careers", { params });
    return response.data.data;
  }
}

export const publicApi = new PublicApiClient();