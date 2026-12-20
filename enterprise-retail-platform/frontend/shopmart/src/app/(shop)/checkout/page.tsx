"use client";

import { useState } from "react";
import Link from "next/link";
import { useCart } from "@/lib/cartStore";
import { useOrderStore } from "@/lib/orderStore";
import { formatPrice } from "@/lib/format";
import { shopApi } from "@/lib/shopApi";

export default function CheckoutPage() {
  const lines = useCart((state) => state.lines);
  const selectedStoreId = useCart((state) => state.selectedStoreId);
  const selectedStoreName = useCart((state) => state.selectedStoreName);
  const clear = useCart((state) => state.clear);
  const placeOrder = useOrderStore((state) => state.placeOrder);

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [address, setAddress] = useState("");
  const [city, setCity] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("card");
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [placedOrderNumber, setPlacedOrderNumber] = useState<string | null>(null);

  const currency = lines[0]?.product.currencyCode || "USD";
  const total = lines.reduce(
    (sum, l) => sum + l.product.price * l.quantity,
    0,
  );

  if (placedOrderNumber) {
    return (
      <div className="flex flex-col gap-4 max-w-xl">
        <h1 className="text-2xl font-bold text-shop-heading">Order placed</h1>
        <p className="text-shop-body">
          Order <span className="font-mono font-semibold">{placedOrderNumber}</span> has been recorded.
        </p>
        <div className="flex gap-3">
          <Link
            href="/account"
            className="bg-shop-brand-primary text-white rounded-md px-4 py-2 text-sm"
          >
            View order in Account
          </Link>
          <Link
            href="/products"
            className="border border-shop-default rounded-md px-4 py-2 text-sm text-shop-heading"
          >
            Continue shopping
          </Link>
        </div>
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

  const handleSubmit = async () => {
    setErrorMsg(null);
    if (!name.trim() || !email.trim() || !address.trim() || !city.trim()) {
      setErrorMsg("Please complete name, email, shipping address, and city before placing your order.");
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setErrorMsg("Please enter a valid email address.");
      return;
    }

    setSubmitting(true);
    try {
      const serverOrder = await shopApi.placeOrder({
        storeId: selectedStoreId ?? undefined,
        customerName: name.trim(),
        customerEmail: email.trim(),
        address: address.trim(),
        city: city.trim(),
        paymentMethod,
        lines: lines.map((l) => ({
          productId: l.product.id,
          quantity: l.quantity,
        })),
      });

      placeOrder({
        id: serverOrder.id,
        orderNumber: serverOrder.orderNumber,
        status: serverOrder.status,
        currencyCode: serverOrder.currencyCode || currency,
        storeName: selectedStoreName,
        items: lines,
        total: Number(serverOrder.total ?? total),
        customer: { name: name.trim(), email: email.trim(), address: address.trim(), city: city.trim(), paymentMethod },
        placedAt: serverOrder.placedAt || new Date().toISOString(),
      });
      clear();
      setPlacedOrderNumber(serverOrder.orderNumber);
    } catch (err: unknown) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Unable to submit order to backend checkout service.",
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex flex-col gap-6 max-w-xl">
      <h1 className="text-2xl font-bold text-shop-heading">Checkout</h1>
      {selectedStoreName ? (
        <p className="text-sm text-shop-muted">
          Fulfillment store: <strong className="text-shop-heading">{selectedStoreName}</strong>
        </p>
      ) : null}

      {errorMsg ? (
        <div
          role="alert"
          className="rounded-md border border-shop-default border-l-4 border-l-[var(--shop-brand-berry,#b91c1c)] bg-shop-surface px-4 py-3 text-sm text-shop-heading"
        >
          {errorMsg}
        </div>
      ) : null}

      <div className="flex flex-col gap-4">
        <label className="flex flex-col gap-1">
          Full name
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          Email
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          Address
          <input
            value={address}
            onChange={(e) => setAddress(e.target.value)}
            required
            className="bg-shop-surface border border-shop-default rounded-md px-3 py-2"
          />
        </label>
        <label className="flex flex-col gap-1">
          City
          <input
            value={city}
            onChange={(e) => setCity(e.target.value)}
            required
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
      <div className="rounded-md border border-shop-default bg-shop-surface p-4 space-y-2">
        <h2 className="text-sm font-semibold text-shop-heading">Order Summary</h2>
        <ul className="space-y-1 text-sm text-shop-body">
          {lines.map((l) => (
            <li key={l.product.id} className="flex justify-between gap-2">
              <span className="truncate">
                {l.product.name} × {l.quantity}
              </span>
              <span className="shrink-0 font-medium">
                {formatPrice(l.product.price * l.quantity, currency)}
              </span>
            </li>
          ))}
        </ul>
        <div className="flex justify-between border-t border-shop-default pt-2 text-sm font-semibold text-shop-heading">
          <span>Total</span>
          <span>{formatPrice(total, currency)}</span>
        </div>
      </div>
      <button
        type="button"
        disabled={submitting}
        onClick={handleSubmit}
        className="bg-shop-brand-primary text-white rounded-md px-4 py-2 disabled:opacity-50"
      >
        {submitting ? "Submitting order..." : "Place order"}
      </button>
    </div>
  );
}
