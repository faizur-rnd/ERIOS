import { create } from "zustand";
import { PRODUCTS, type Product } from "./products";

export type CartLine = {
  product: Product;
  quantity: number;
};

type CartState = {
  lines: CartLine[];
  add: (productId: string, quantity?: number) => void;
  remove: (productId: string) => void;
  setQuantity: (productId: string, quantity: number) => void;
  clear: () => void;
};

const useCartStore = create<CartState>((set) => ({
  lines: [],
  add: (productId, quantity = 1) => {
    const product = PRODUCTS.find((p) => p.id === productId);
    if (!product) return;
    set((state) => {
      const existing = state.lines.find((l) => l.product.id === productId);
      if (existing) {
        return {
          lines: state.lines.map((l) =>
            l.product.id === productId
              ? { ...l, quantity: l.quantity + quantity }
              : l,
          ),
        };
      }
      return { lines: [...state.lines, { product, quantity }] };
    });
  },
  remove: (productId) => {
    set((state) => ({
      lines: state.lines.filter((l) => l.product.id !== productId),
    }));
  },
  setQuantity: (productId, quantity) => {
    set((state) => ({
      lines: state.lines
        .map((l) => (l.product.id === productId ? { ...l, quantity } : l))
        .filter((l) => l.quantity > 0),
    }));
  },
  clear: () => set({ lines: [] }),
}));

export const useCart = useCartStore;
