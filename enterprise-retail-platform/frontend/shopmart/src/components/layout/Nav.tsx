"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useCart } from "@/lib/cartStore";
import { shopApi, type StoreOption } from "@/lib/shopApi";

export function Nav() {
  const lines = useCart((state) => state.lines);
  const selectedStoreId = useCart((state) => state.selectedStoreId);
  const setSelectedStore = useCart((state) => state.setSelectedStore);
  const [stores, setStores] = useState<StoreOption[]>([]);

  const itemCount = lines.reduce((sum, l) => sum + l.quantity, 0);

  useEffect(() => {
    let active = true;
    shopApi.listStores().then((list) => {
      if (!active) return;
      setStores(list);
      if (!selectedStoreId && list.length > 0) {
        setSelectedStore(list[0].id, list[0].name);
      }
    });
    return () => {
      active = false;
    };
  }, [selectedStoreId, setSelectedStore]);

  return (
    <header className="bg-shop-surface border-b border-shop-default">
      <nav
        aria-label="Storefront navigation"
        className="max-w-7xl mx-auto px-4 py-3 flex flex-wrap gap-4 items-center justify-between"
      >
        <div className="flex flex-wrap gap-5 items-center">
          <Link href="/" className="text-shop-heading font-semibold text-lg">
            ShopMart
          </Link>
          <Link href="/products" className="text-shop-body hover:text-shop-heading">
            Products
          </Link>
          <Link href="/cart" className="text-shop-body hover:text-shop-heading">
            Cart{itemCount > 0 ? ` (${itemCount})` : ""}
          </Link>
          <Link href="/checkout" className="text-shop-body hover:text-shop-heading">
            Checkout
          </Link>
          <Link href="/account" className="text-shop-body hover:text-shop-heading">
            Account
          </Link>
        </div>

        {stores.length > 0 ? (
          <label className="flex items-center gap-2 text-xs text-shop-muted">
            <span>Store:</span>
            <select
              aria-label="Select store"
              value={selectedStoreId ?? stores[0].id}
              onChange={(e) => {
                const chosen = stores.find((s) => s.id === e.target.value);
                setSelectedStore(chosen?.id ?? null, chosen?.name ?? null);
              }}
              className="bg-shop-surface border border-shop-default rounded-md px-2 py-1 text-xs text-shop-heading"
            >
              {stores.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name} ({s.code})
                </option>
              ))}
            </select>
          </label>
        ) : null}
      </nav>
    </header>
  );
}
