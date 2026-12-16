"use client";

import Link from "next/link";
import { useCart } from "@/lib/cartStore";
import { formatPrice } from "@/lib/format";

export default function CartPage() {
  const lines = useCart((state) => state.lines);
  const remove = useCart((state) => state.remove);
  const setQuantity = useCart((state) => state.setQuantity);
  const clear = useCart((state) => state.clear);

  const currency = lines[0]?.product.currencyCode || "USD";
  const total = lines.reduce(
    (sum, l) => sum + l.product.price * l.quantity,
    0,
  );

  if (lines.length === 0) {
    return (
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-bold text-shop-heading">Cart</h1>
        <p className="text-shop-muted">Your cart is empty.</p>
        <div>
          <Link
            href="/products"
            className="inline-block bg-shop-brand-primary text-white rounded-md px-4 py-2 text-sm"
          >
            Browse products
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-shop-heading">Cart</h1>
      <div className="flex flex-col gap-4">
        {lines.map((line) => (
          <div
            key={line.product.id}
            className="bg-shop-surface border border-shop-default rounded-lg p-4 flex items-center gap-4"
          >
            <div className="flex-1">
              <div className="font-semibold text-shop-heading">
                {line.product.name}
              </div>
              <div className="text-sm text-shop-muted">
                {line.product.brand} · {formatPrice(line.product.price, line.product.currencyCode)} each
              </div>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                aria-label={`Decrease quantity of ${line.product.name}`}
                onClick={() => setQuantity(line.product.id, line.quantity - 1)}
                className="rounded-md border border-shop-default px-2 py-1"
              >
                -
              </button>
              <span className="w-8 text-center">{line.quantity}</span>
              <button
                type="button"
                aria-label={`Increase quantity of ${line.product.name}`}
                onClick={() => setQuantity(line.product.id, line.quantity + 1)}
                className="rounded-md border border-shop-default px-2 py-1"
              >
                +
              </button>
            </div>
            <div className="w-24 text-right text-shop-heading">
              {formatPrice(line.product.price * line.quantity, line.product.currencyCode)}
            </div>
            <button
              type="button"
              onClick={() => remove(line.product.id)}
              className="text-shop-brand-primary"
            >
              Remove
            </button>
          </div>
        ))}
      </div>
      <div className="flex flex-wrap items-center justify-between gap-4 bg-shop-surface border border-shop-default rounded-lg p-4">
        <button
          type="button"
          onClick={clear}
          className="text-shop-body"
        >
          Clear cart
        </button>
        <div className="flex items-center gap-4">
          <div className="font-semibold text-shop-heading">
            Total: {formatPrice(total, currency)}
          </div>
          <Link
            href="/checkout"
            className="bg-shop-brand-primary text-white rounded-md px-4 py-2 text-sm font-medium"
          >
            Proceed to checkout
          </Link>
        </div>
      </div>
    </div>
  );
}
