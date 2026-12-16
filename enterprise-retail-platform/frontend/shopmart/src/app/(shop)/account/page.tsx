"use client";

import { useOrderStore } from "@/lib/orderStore";
import { formatPrice } from "@/lib/format";

export default function AccountPage() {
  const orders = useOrderStore((state) => state.orders);

  if (orders.length === 0) {
    return (
      <div className="flex flex-col gap-4">
        <h1 className="text-2xl font-bold text-shop-heading">Account</h1>
        <p className="text-shop-muted">No orders yet.</p>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-2xl font-bold text-shop-heading">Account</h1>
      <div className="flex flex-col gap-4">
        {orders.map((order) => (
          <div
            key={order.id}
            className="bg-shop-surface border border-shop-default rounded-lg p-4"
          >
            <div className="font-semibold text-shop-heading">
              {order.id} — {order.customer.name}
            </div>
            <div className="text-sm text-shop-muted">
              {order.placedAt}
            </div>
            <ul className="mt-2 text-sm text-shop-body">
              {order.items.map((item) => (
                <li key={item.product.id}>
                  {item.product.name} × {item.quantity} —{" "}
                  {formatPrice(item.product.price * item.quantity)}
                </li>
              ))}
            </ul>
            <div className="mt-2 font-semibold text-shop-heading">
              Total: {formatPrice(order.total)}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
