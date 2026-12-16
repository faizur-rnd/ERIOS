"use client";

import { useState } from "react";
import { useCart } from "@/lib/cartStore";
import { useOrderStore } from "@/lib/orderStore";
import { formatPrice } from "@/lib/format";

export default function CheckoutPage() {
  const lines = useCart((state) => state.lines);
  const clear = useCart((state) => state.clear);
  const placeOrder = useOrderStore((state) => state.placeOrder);

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [address, setAddress] = useState("");
  const [city, setCity] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("card");
  const [placedId, setPlacedId] = useState<string | null>(null);

  const total = lines.reduce(
    (sum, l) => sum + l.product.price * l.quantity,
    0,
  );

  if (placedId) {
    return (
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-bold text-shop-heading">Order placed</h1>
        <p className="text-shop-body">Order {placedId} has been recorded.</p>
      </div>
    );
  }

  if (lines.length === 0) {
    return (
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-bold text-shop-heading">Checkout</h1>
        <p className="text-shop-muted">Your cart is empty.</p>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6 max-w-xl">
      <h1 className="text-2xl font-bold text-shop-heading">Checkout</h1>
      <div className="flex flex-col gap-4">
        <label className="flex flex-col gap-1">
          Full name
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          Email
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          Address
          <input
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          City
          <input
            value={city}
            onChange={(e) => setCity(e.target.value)}
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          Payment method
          <select
            value={paymentMethod}
            onChange={(e) => setPaymentMethod(e.target.value)}
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          >
            <option value="card">Card</option>
            <option value="wallet">Wallet</option>
            <option value="cod">Cash on delivery</option>
          </select>
        </label>
      </div>
      <button
        type="button"
        onClick={() => {
          const id = `ORD-${Date.now().toString(36).toUpperCase()}`;
          placeOrder({
            id,
            items: lines,
            total,
            customer: { name, email, address, city, paymentMethod },
            placedAt: new Date().toISOString(),
          });
          clear();
          setPlacedId(id);
        }}
        className="bg-shop-brand-primary text-white rounded-md px-4 py-2"
      >
        Place order
      </button>
      <p className="text-sm text-shop-muted">
        Total: {formatPrice(total)}
      </p>
    </div>
  );
}
