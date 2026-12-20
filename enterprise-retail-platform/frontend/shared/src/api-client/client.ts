import axios, { AxiosInstance, AxiosError, InternalAxiosRequestConfig } from "axios";

export interface ApiError {
  message: string;
  code?: string;
  status: number;
  details?: Record<string, unknown>;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

class ApiClient {
  private client: AxiosInstance;
  private baseURL: string;
  private onUnauthorized?: () => void;

  constructor(baseURL: string = "/api/backend", options?: { onUnauthorized?: () => void }) {
    this.baseURL = baseURL;
    this.onUnauthorized = options?.onUnauthorized;
    this.client = axios.create({
      baseURL,
      timeout: 30000,
      withCredentials: true,
      headers: {
        "Content-Type": "application/json",
      },
    });

    this.setupInterceptors();
  }

  setUnauthorizedHandler(handler: (() => void) | undefined) {
    this.onUnauthorized = handler;
  }

  private setupInterceptors() {
    // Request interceptor
    this.client.interceptors.request.use(
      (config: InternalAxiosRequestConfig) => {
        // Add tenant header if available
        const tenantId = this.getTenantId();
        if (tenantId) {
          config.headers["X-Tenant-ID"] = tenantId;
        }

        // Add store header if available
        const storeId = this.getStoreId();
        if (storeId) {
          config.headers["X-Store-ID"] = storeId;
        }

        // Add request ID for tracing
        config.headers["X-Request-ID"] =
          typeof crypto !== "undefined" && typeof crypto.randomUUID === "function"
            ? crypto.randomUUID()
            : `req-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;

        return config;
      },
      (error) => Promise.reject(error)
    );

    // Response interceptor
    this.client.interceptors.response.use(
      (response) => response,
      (error: AxiosError<ApiError>) => {
        if (error.response?.status === 401 && this.onUnauthorized) {
          this.onUnauthorized();
        }
        return Promise.reject(this.normalizeError(error));
      }
    );
  }

  private getTenantId(): string | null {
    if (typeof window !== "undefined") {
      return localStorage.getItem("tenantId") || sessionStorage.getItem("tenantId");
    }
    return null;
  }

  private getStoreId(): string | null {
    if (typeof window !== "undefined") {
      return localStorage.getItem("storeId") || sessionStorage.getItem("storeId");
    }
    return null;
  }

  private normalizeError(error: AxiosError<ApiError>): ApiError {
    if (error.response?.data) {
      return {
        message: error.response.data.message || "An error occurred",
        code: error.response.data.code,
        status: error.response.status,
        details: error.response.data.details,
      };
    }

    return {
      message: error.message || "Network error",
      code: error.code,
      status: error.response?.status || 0,
    };
  }

  // Generic HTTP methods
  async get<T>(url: string, params?: Record<string, unknown>): Promise<T> {
    const response = await this.client.get<T>(url, { params });
    return response.data;
  }

  async post<T>(url: string, data?: unknown): Promise<T> {
    const response = await this.client.post<T>(url, data);
    return response.data;
  }

  async put<T>(url: string, data?: unknown): Promise<T> {
    const response = await this.client.put<T>(url, data);
    return response.data;
  }

  async patch<T>(url: string, data?: unknown): Promise<T> {
    const response = await this.client.patch<T>(url, data);
    return response.data;
  }

  async delete<T>(url: string): Promise<T> {
    const response = await this.client.delete<T>(url);
    return response.data;
  }

  // Paginated requests
  async getPaginated<T>(
    url: string,
    params?: Record<string, unknown>
  ): Promise<PaginatedResponse<T>> {
    const response = await this.client.get<PaginatedResponse<T>>(url, { params });
    return response.data;
  }

  // File upload
  async uploadFile<T>(url: string, file: File, onProgress?: (progress: number) => void): Promise<T> {
    const formData = new FormData();
    formData.append("file", file);

    const response = await this.client.post<T>(url, formData, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (progressEvent) => {
        if (onProgress && progressEvent.total) {
          onProgress(Math.round((progressEvent.loaded * 100) / progressEvent.total));
        }
      },
    });
    return response.data;
  }

  // Set auth token
  setAuthToken(token: string | null) {
    if (token) {
      this.client.defaults.headers.common["Authorization"] = `Bearer ${token}`;
    } else {
      delete this.client.defaults.headers.common["Authorization"];
    }
  }

  // Set tenant context
  setTenantContext(tenantId: string) {
    if (typeof window !== "undefined") {
      localStorage.setItem("tenantId", tenantId);
    }
  }

  // Set store context
  setStoreContext(storeId: string) {
    if (typeof window !== "undefined") {
      localStorage.setItem("storeId", storeId);
    }
  }

  clearTenantContext() {
    if (typeof window !== "undefined") {
      localStorage.removeItem("tenantId");
      sessionStorage.removeItem("tenantId");
    }
  }

  clearStoreContext() {
    if (typeof window !== "undefined") {
      localStorage.removeItem("storeId");
      sessionStorage.removeItem("storeId");
    }
  }

  clearContext() {
    this.clearTenantContext();
    this.clearStoreContext();
  }
}

// Singleton instance
export const apiClient = new ApiClient();

// Export class for testing
export { ApiClient };