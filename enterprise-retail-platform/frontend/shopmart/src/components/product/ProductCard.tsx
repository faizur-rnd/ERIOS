"use client";

import { useCart } from "@/lib/cartStore";
import { formatPrice } from "@/lib/format";
import type { Product } from "@/lib/products";

export function ProductCard({ product }: { product: Product }) {
  const add = useCart((state) => state.add);
  const lines = useCart((state) => state.lines);
  const quantity = lines.find((l) => l.product.id === product.id)?.quantity ?? 0;

  return (
    <div className="bg-shop-surface border border-shop-default rounded-lg p-4 flex flex-col gap-2">
      <div className="h-40 rounded-md bg-shop-secondary-surface flex items-center justify-center text-shop-muted">
        {product.category}
      </div>
      <div className="font-semibold text-shop-heading">{product.name}</div>
      <div className="text-sm text-shop-muted">
        {product.brand} · {product.category}
      </div>
      <div className="flex items-center gap-2 text-sm">
        <span className="text-shop-brand-primary font-semibold">
          {formatPrice(product.price)}
        </span>
        {product.originalPrice && (
          <span className="text-shop-muted line-through">
            {formatPrice(product.originalPrice)}
          </span>
        )}
      </div>
      <div className="text-sm text-shop-body">
        ★ {product.rating.toFixed(1)} ({product.reviews} reviews)
      </div>
      <button
        type="button"
        onClick={() => add(product.id)}
        className="bg-shop-brand-primary text-white rounded-md px-3 py-2 text-sm"
      >
        {quantity > 0 ? `In cart (${quantity})` : "Add to cart"}
      </button>
    </div>
  );
}
