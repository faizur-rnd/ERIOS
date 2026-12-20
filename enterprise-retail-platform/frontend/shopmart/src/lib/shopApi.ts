import { PRODUCTS, type Product } from "./products";

export interface StoreOption {
  id: string;
  code: string;
  name: string;
  displayName?: string;
  city?: string;
  countryCode?: string;
}

export interface PlaceOrderPayload {
  storeId?: string;
  customerName: string;
  customerEmail: string;
  address: string;
  city: string;
  paymentMethod: string;
  lines: Array<{ productId: string; quantity: number }>;
}

export interface PlacedOrderResponse {
  id: string;
  orderNumber: string;
  storeId?: string | null;
  customerEmail: string;
  status: string;
  currencyCode?: string;
  total: number;
  placedAt: string;
}

type BackendProductDto = {
  id: string;
  sku?: string;
  name: string;
  description?: string;
  shortDescription?: string;
  category?: string;
  brand?: string;
  price?: number;
  currencyCode?: string;
  stock?: number;
  tags?: string[];
};

const apiOrigin =
  typeof window === "undefined"
    ? (process.env.INTERNAL_API_URL || process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080").replace(/\/api\/?$/, "")
    : "";

function mapProduct(dto: BackendProductDto): Product {
  return {
    id: dto.id,
    sku: dto.sku,
    name: dto.name,
    category: dto.category || "General",
    brand: dto.brand || "ERIOS",
    price: Number(dto.price ?? 0),
    currencyCode: dto.currencyCode || "USD",
    rating: 4.8,
    reviews: 0,
    stock: Number(dto.stock ?? 0),
    description: dto.description || dto.shortDescription || "Enterprise retail catalog item.",
    tags: Array.isArray(dto.tags) ? dto.tags : [],
  };
}

export const shopApi = {
  async listStores(): Promise<StoreOption[]> {
    try {
      const res = await fetch(`${apiOrigin}/api/public/stores?size=50`, {
        cache: "no-store",
        signal: AbortSignal.timeout(8000),
      });
      if (!res.ok) return [];
      const json = (await res.json()) as {
        data?: { content?: Array<{ id: string; code: string; name: string; displayName?: string; address?: { city?: string; countryCode?: string } }> };
      };
      const items = json.data?.content ?? [];
      return items.map((s) => ({
        id: s.id,
        code: s.code,
        name: s.displayName || s.name,
        displayName: s.displayName,
        city: s.address?.city,
        countryCode: s.address?.countryCode,
      }));
    } catch {
      return [];
    }
  },

  async listProducts(params?: {
    storeId?: string | null;
    category?: string;
    search?: string;
    size?: number;
  }): Promise<{ products: Product[]; live: boolean }> {
    try {
      const qs = new URLSearchParams();
      if (params?.storeId) qs.set("storeId", params.storeId);
      if (params?.category && params.category !== "all") qs.set("category", params.category);
      if (params?.search && params.search.trim()) qs.set("search", params.search.trim());
      qs.set("size", String(params?.size ?? 24));

      const res = await fetch(`${apiOrigin}/api/public/storefront/products?${qs.toString()}`, {
        cache: "no-store",
        signal: AbortSignal.timeout(8000),
      });
      if (!res.ok) {
        return { products: PRODUCTS, live: false };
      }
      const json = (await res.json()) as { data?: { content?: BackendProductDto[] } };
      const items = json.data?.content;
      if (Array.isArray(items) && items.length > 0) {
        return { products: items.map(mapProduct), live: true };
      }
      return { products: PRODUCTS, live: false };
    } catch {
      return { products: PRODUCTS, live: false };
    }
  },

  async getProduct(id: string, storeId?: string | null): Promise<{ product: Product | null; live: boolean }> {
    try {
      const qs = storeId ? `?storeId=${encodeURIComponent(storeId)}` : "";
      const res = await fetch(
        `${apiOrigin}/api/public/storefront/products/${encodeURIComponent(id)}${qs}`,
        { cache: "no-store", signal: AbortSignal.timeout(8000) },
      );
      if (res.ok) {
        const json = (await res.json()) as { data?: BackendProductDto };
        if (json.data) {
          return { product: mapProduct(json.data), live: true };
        }
      }
    } catch {
      // Fallback checked below for non-UUID preview items
    }
    const fallback = PRODUCTS.find((p) => p.id === id) ?? null;
    return { product: fallback, live: false };
  },

  async placeOrder(payload: PlaceOrderPayload): Promise<PlacedOrderResponse> {
    const res = await fetch(`${apiOrigin}/api/public/storefront/orders`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      signal: AbortSignal.timeout(12000),
    });
    const json = (await res.json().catch(() => ({}))) as {
      success?: boolean;
      message?: string;
      data?: PlacedOrderResponse;
    };
    if (!res.ok || !json.data) {
      throw new Error(
        json.message || `Checkout failed (HTTP ${res.status}). Ensure backend API and store inventory are active.`,
      );
    }
    return json.data;
  },
};
