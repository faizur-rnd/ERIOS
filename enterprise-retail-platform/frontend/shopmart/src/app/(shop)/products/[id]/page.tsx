"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { PRODUCTS, type Product } from "@/lib/products";
import { useCart } from "@/lib/cartStore";
import { formatPrice } from "@/lib/format";
import { shopApi } from "@/lib/shopApi";

export default function ProductDetailPage() {
  const params = useParams<{ id: string }>();
  const productId = params?.id ?? "";
  const selectedStoreId = useCart((state) => state.selectedStoreId);
  const add = useCart((state) => state.add);
  const [product, setProduct] = useState<Product | null>(
    () => PRODUCTS.find((p) => p.id === productId) ?? null,
  );
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!productId) {
      setLoading(false);
      return;
    }
    let active = true;
    setLoading(true);
    shopApi
      .getProduct(productId, selectedStoreId)
      .then((res) => {
        if (!active) return;
        setProduct(res.product);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [productId, selectedStoreId]);

  if (loading && !product) {
    return <p className="text-shop-muted">Loading product...</p>;
  }

  if (!product) {
    return <p className="text-shop-muted">Product not found.</p>;
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="bg-shop-surface border border-shop-default rounded-lg p-6">
        <h1 className="text-2xl font-bold text-shop-heading">{product.name}</h1>
        <p className="text-shop-muted mt-1">
          {product.brand} · {product.category}
          {product.sku ? ` · SKU ${product.sku}` : ""}
        </p>
        <p className="mt-4 text-shop-body">{product.description}</p>
        <p className="mt-2 text-shop-body">
          ★ {product.rating.toFixed(1)} ({product.reviews} reviews) ·{" "}
          {product.stock} in stock
        </p>
        <p className="mt-2 text-shop-brand-primary font-semibold text-lg">
          {formatPrice(product.price, product.currencyCode)}
          {product.originalPrice ? (
            <span className="text-shop-muted line-through ml-2">
              {formatPrice(product.originalPrice, product.currencyCode)}
            </span>
          ) : null}
        </p>
        <button
          type="button"
          onClick={() => add(product)}
          className="mt-4 bg-shop-brand-primary text-white rounded-md px-4 py-2"
        >
          Add to cart
        </button>
      </div>
    </div>
  );
}
