"use client";

import { useEffect, useMemo, useState } from "react";
import { CATEGORIES, PRODUCTS, type Product } from "@/lib/products";
import { ProductCard } from "@/components/product/ProductCard";
import { useCart } from "@/lib/cartStore";
import { shopApi } from "@/lib/shopApi";

export default function ProductsPage() {
  const selectedStoreId = useCart((state) => state.selectedStoreId);
  const [catalog, setCatalog] = useState<Product[]>(PRODUCTS);
  const [isLiveCatalog, setIsLiveCatalog] = useState(false);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState<string>("all");
  const [brand, setBrand] = useState<string>("all");

  useEffect(() => {
    let active = true;
    setLoading(true);
    shopApi
      .listProducts({ storeId: selectedStoreId, size: 50 })
      .then((res) => {
        if (!active) return;
        setCatalog(res.products);
        setIsLiveCatalog(res.live);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selectedStoreId]);

  const categoryOptions = useMemo(() => {
    const dynamic = catalog.map((p) => p.category).filter(Boolean);
    return Array.from(new Set([...CATEGORIES, ...dynamic]));
  }, [catalog]);

  const brands = useMemo(
    () => Array.from(new Set(catalog.map((p) => p.brand).filter(Boolean))),
    [catalog],
  );

  const filtered = useMemo(() => {
    return catalog.filter((p) => {
      const q = search.trim().toLowerCase();
      const matchesSearch =
        q === "" ||
        p.name.toLowerCase().includes(q) ||
        p.description.toLowerCase().includes(q) ||
        (p.sku ?? "").toLowerCase().includes(q);
      const matchesCategory = category === "all" || p.category === category;
      const matchesBrand = brand === "all" || p.brand === brand;
      return matchesSearch && matchesCategory && matchesBrand;
    });
  }, [catalog, search, category, brand]);

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-2xl font-bold text-shop-heading">Products</h1>
        <span className="text-xs text-shop-muted">
          {loading ? "Syncing catalog..." : isLiveCatalog ? "Live Backend Catalog" : "Offline Preview Catalog"}
        </span>
      </div>
      <div className="flex flex-wrap gap-4">
        <input
          type="search"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search products"
          className="bg-shop-surface border border-shop-default rounded-md px-3 py-2 text-shop-heading"
        />
        <select
          aria-label="Filter by category"
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="bg-shop-surface border border-shop-default rounded-md px-3 py-2 text-shop-heading"
        >
          <option value="all">All categories</option>
          {categoryOptions.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>
        <select
          aria-label="Filter by brand"
          value={brand}
          onChange={(e) => setBrand(e.target.value)}
          className="bg-shop-surface border border-shop-default rounded-md px-3 py-2 text-shop-heading"
        >
          <option value="all">All brands</option>
          {brands.map((b) => (
            <option key={b} value={b}>
              {b}
            </option>
          ))}
        </select>
      </div>
      {filtered.length === 0 ? (
        <p className="text-shop-muted">No products match the filters.</p>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {filtered.map((p) => (
            <ProductCard key={p.id} product={p} />
          ))}
        </div>
      )}
    </div>
  );
}
