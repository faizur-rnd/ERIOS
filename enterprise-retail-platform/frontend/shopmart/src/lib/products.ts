export type Product = {
  id: string;
  sku?: string;
  name: string;
  category: string;
  brand: string;
  price: number;
  originalPrice?: number;
  currencyCode?: string;
  rating: number;
  reviews: number;
  stock: number;
  description: string;
  tags: string[];
};

export const CATEGORIES = [
  "Fashion",
  "Electronics",
  "Home",
  "Lifestyle",
  "Specialty",
  "Beauty",
] as const;

// Offline UI preview fallback only used when backend catalog API is unavailable
export const PRODUCTS: Product[] = [
  {
    id: "p-001",
    sku: "SKU-DENIM-001",
    name: "Aurora Denim Jacket",
    category: "Fashion",
    brand: "Northwind",
    price: 129.99,
    originalPrice: 179.99,
    currencyCode: "USD",
    rating: 4.6,
    reviews: 214,
    stock: 34,
    description:
      "Classic-fit denim jacket with a modern stretch weave, machine washable.",
    tags: ["bestseller", "sale"],
  },
  {
    id: "p-002",
    sku: "SKU-AUDIO-002",
    name: "Pulse Wireless Headphones",
    category: "Electronics",
    brand: "Soniq",
    price: 249.0,
    currencyCode: "USD",
    rating: 4.8,
    reviews: 512,
    stock: 58,
    description:
      "Over-ear wireless headphones with active noise cancellation and 40h battery.",
    tags: ["bestseller", "new"],
  },
  {
    id: "p-003",
    sku: "SKU-HOME-003",
    name: "Haven Ceramic Dinner Set",
    category: "Home",
    brand: "Lumina",
    price: 189.5,
    originalPrice: 240.0,
    currencyCode: "USD",
    rating: 4.4,
    reviews: 96,
    stock: 12,
    description:
      "16-piece glazed ceramic dinner set for four, dishwasher safe.",
    tags: ["sale"],
  },
  {
    id: "p-004",
    sku: "SKU-LIFE-004",
    name: "Terra Yoga Mat",
    category: "Lifestyle",
    brand: "Summit",
    price: 45.0,
    currencyCode: "USD",
    rating: 4.7,
    reviews: 340,
    stock: 120,
    description:
      "Non-slip 6mm yoga mat with alignment lines and carry strap.",
    tags: ["new"],
  },
  {
    id: "p-005",
    sku: "SKU-ELEC-005",
    name: "Vertex Mechanical Keyboard",
    category: "Electronics",
    brand: "KeyForge",
    price: 159.99,
    originalPrice: 199.99,
    currencyCode: "USD",
    rating: 4.5,
    reviews: 178,
    stock: 41,
    description:
      "Hot-swappable mechanical keyboard with tactile switches and RGB.",
    tags: ["sale"],
  },
  {
    id: "p-006",
    sku: "SKU-HOME-006",
    name: "Lumen Desk Lamp",
    category: "Home",
    brand: "Lumina",
    price: 69.95,
    currencyCode: "USD",
    rating: 4.2,
    reviews: 87,
    stock: 66,
    description:
      "Dimmable LED desk lamp with 5 color temperatures and USB charging port.",
    tags: [],
  },
];
