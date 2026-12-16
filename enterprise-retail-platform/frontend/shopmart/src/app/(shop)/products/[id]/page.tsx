"use client";

import { useParams } from "next/navigation";
import { PRODUCTS } from "@/lib/products";
import { ProductCard } from "@/components/product/ProductCard";
import { useCart } from "@/lib/cartStore";
import { formatPrice } from "@/lib/format";

export default function ProductDetailPage() {
  const params = useParams<{ id: string }>();
  const product = PRODUCTS.find((p) => p.id === params?.id);
  const add = useCart((state) => state.add);

  if (!product) {
    return <p className="text-shop-muted">Product not found.</p>;
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="bg-shop-surface border border-shop-default rounded-lg p-6">
        <h1 className="text-2xl font-bold text-shop-heading">{product.name}</h1>
        <p className="text-shop-muted mt-1">
          {product.brand} · {product.category}
        </p>
        <p className="mt-4 text-shop-body">{product.description}</p>
        <p className="mt-2 text-shop-body">
          ★ {product.rating.toFixed(1)} ({product.reviews} reviews) ·{" "}
          {product.stock} in stock
        </p>
        <p className="mt-2 text-shop-brand-primary font-semibold text-lg">
          {formatPrice(product.price)}
          {product.originalPrice && (
            <span className="text-shop-muted line-through ml-2">
              {formatPrice(product.originalPrice)}
            </span>
          )}
        </p>
        <button
          type="button"
          onClick={() => add(product.id)}
          className="bg-shop-brand-primary text-white rounded-md px-4 py-2"
        >
          Add to cart
        </button>
      </div>
    </div>
  );
}
