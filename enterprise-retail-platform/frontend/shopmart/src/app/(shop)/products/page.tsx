"use client";

import { useMemo, useState } from "react";
import { PRODUCTS, CATEGORIES } from "@/lib/products";
import { ProductCard } from "@/components/product/ProductCard";

export default function ProductsPage() {
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState<string>("all");
  const [brand, setBrand] = useState<string>("all");

  const brands = useMemo(
    () => Array.from(new Set(PRODUCTS.map((p) => p.brand))),
    [],
  );

  const filtered = useMemo(() => {
    return PRODUCTS.filter((p) => {
      const matchesSearch =
        search.trim() === "" ||
        p.name.toLowerCase().includes(search.trim().toLowerCase()) ||
        p.description.toLowerCase().includes(search.trim().toLowerCase());
      const matchesCategory = category === "all" || p.category === category;
      const matchesBrand = brand === "all" || p.brand === brand;
      return matchesSearch && matchesCategory && matchesBrand;
    });
  }, [search, category, brand]);

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-shop-heading">Products</h1>
      <div className="flex flex-wrap gap-4">
        <input
          type="search"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search products"
          className="bg-shop-surface border border-shop-default rounded-md px-3 py-2 text-shop-heading"
        />
        <select
          value={category}
          onChange={(e) => setCategory(e.target.value)}
          className="bg-shop-surface border border-shop-default rounded-md px-3 py-2 text-shop-heading"
        >
          <option value="all">All categories</option>
          {CATEGORIES.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>
        <select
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
