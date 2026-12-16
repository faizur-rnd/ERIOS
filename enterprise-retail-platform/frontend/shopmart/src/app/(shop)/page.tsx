"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ProductCard } from "@/components/product/ProductCard";
import { PRODUCTS, type Product } from "@/lib/products";
import { useCart } from "@/lib/cartStore";
import { shopApi } from "@/lib/shopApi";

export default function ShopHome() {
  const selectedStoreId = useCart((state) => state.selectedStoreId);
  const selectedStoreName = useCart((state) => state.selectedStoreName);
  const [featured, setFeatured] = useState<Product[]>(PRODUCTS.slice(0, 4));
  const [isLiveCatalog, setIsLiveCatalog] = useState<boolean>(false);

  useEffect(() => {
    let active = true;
    shopApi.listProducts({ storeId: selectedStoreId, size: 8 }).then((res) => {
      if (!active) return;
      setFeatured(res.products.slice(0, 4));
      setIsLiveCatalog(res.live);
    });
    return () => {
      active = false;
    };
  }, [selectedStoreId]);

  return (
    <div className="flex flex-col gap-8">
      <section className="bg-shop-secondary-surface rounded-lg p-8 text-center">
        <h1 className="text-3xl font-bold text-shop-heading">Welcome to ShopMart</h1>
        <p className="mt-2 text-shop-body">
          Discover products across fashion, electronics, home, lifestyle,
          specialty and beauty.
        </p>
        <div className="mt-4 flex flex-wrap items-center justify-center gap-3">
          <Link
            href="/products"
            className="bg-shop-brand-primary text-white rounded-md px-4 py-2 text-sm font-medium"
          >
            Browse Catalog
          </Link>
          <span className="text-xs text-shop-muted">
            {selectedStoreName ? `Fulfillment store: ${selectedStoreName}` : "Catalog ready"}
            {isLiveCatalog ? " · Live Catalog" : " · Preview Catalog"}
          </span>
        </div>
      </section>
      <section>
        <h2 className="text-xl font-semibold text-shop-heading mb-4">
          Featured products
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {featured.map((p) => (
            <ProductCard key={p.id} product={p} />
          ))}
        </div>
      </section>
    </div>
  );
}
