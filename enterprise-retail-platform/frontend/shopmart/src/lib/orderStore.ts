import { create } from "zustand";
import type { Product } from "./products";

export type OrderItem = {
  product: Product;
  quantity: number;
};

export type Order = {
  id: string;
  items: OrderItem[];
  total: number;
  customer: {
    name: string;
    email: string;
    address: string;
    city: string;
    paymentMethod: string;
  };
  placedAt: string;
};

type OrderState = {
  orders: Order[];
  placeOrder: (order: Order) => void;
};

const orderStore = create<OrderState>((set) => ({
  orders: [],
  placeOrder: (order) =>
    set((state) => ({ orders: [order, ...state.orders] })),
}));

export const useOrderStore = orderStore;
