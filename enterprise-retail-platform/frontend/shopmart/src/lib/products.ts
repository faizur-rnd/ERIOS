export type Product = {
  id: string;
  name: string;
  category: string;
  brand: string;
  price: number;
  originalPrice?: number;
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

export const PRODUCTS: Product[] = [
  {
    id: "p-001",
    name: "Aurora Denim Jacket",
    category: "Fashion",
    brand: "Northwind",
    price: 129.99,
    originalPrice: 179.99,
    rating: 4.6,
    reviews: 214,
    stock: 34,
    description:
      "Classic-fit denim jacket with a modern stretch weave, machine washable.",
    tags: ["bestseller", "sale"],
  },
  {
    id: "p-002",
    name: "Pulse Wireless Headphones",
    category: "Electronics",
    brand: "Soniq",
    price: 249.0,
    rating: 4.8,
    reviews: 512,
    stock: 58,
    description:
      "Over-ear wireless headphones with active noise cancellation and 40h battery.",
    tags: ["bestseller", "new"],
  },
  {
    id: "p-003",
    name: "Haven Ceramic Dinner Set",
    category: "Home",
    brand: "Lumina",
    price: 189.5,
    originalPrice: 240.0,
    rating: 4.4,
    reviews: 96,
    stock: 12,
    description:
      "16-piece glazed ceramic dinner set for four, dishwasher safe.",
    tags: ["sale"],
  },
  {
    id: "p-004",
    name: "Terra Yoga Mat",
    category: "Lifestyle",
    brand: "Summit",
    price: 45.0,
    rating: 4.7,
    reviews: 340,
    stock: 120,
    description:
      "Non-slip 6mm yoga mat with alignment lines and carry strap.",
    tags: ["new"],
  },
  {
    id: "p-005",
    name: "Vertex Mechanical Keyboard",
    category: "Electronics",
    brand: "KeyForge",
    price: 159.99,
    originalPrice: 199.99,
    rating: 4.5,
    reviews: 178,
    stock: 41,
    description:
      "Hot-swappable mechanical keyboard with tactile switches and RGB.",
    tags: ["sale"],
  },
  {
    id: "p-006",
    name: "Lumen Desk Lamp",
    category: "Home",
    brand: "Lumina",
    price: 69.95,
    rating: 4.2,
    reviews: 87,
    stock: 66,
    description:
      "Dimmable LED desk lamp with 5 color temperatures and USB charging port.",
    tags: [],
  },
  {
    id: "p-007",
    name: "Velvet Matte Lipstick Set",
    category: "Beauty",
    brand: "Rouge",
    price: 54.0,
    rating: 4.3,
    reviews: 203,
    stock: 89,
    description:
      "Set of 6 velvet matte lipsticks with long-wear formula.",
    tags: ["bestseller"],
  },
  {
    id: "p-008",
    name: "Orbit Smart Watch",
    category: "Electronics",
    brand: "Soniq",
    price: 199.0,
    originalPrice: 249.0,
    rating: 4.1,
    reviews: 145,
    stock: 27,
    description:
      "Fitness tracking, notifications and heart-rate monitoring with 14-day battery.",
    tags: ["sale"],
  },
  {
    id: "p-009",
    name: "Atlas Leather Backpack",
    category: "Fashion",
    brand: "Northwind",
    price: 139.0,
    rating: 4.6,
    reviews: 132,
    stock: 19,
    description:
      "Water-resistant laptop backpack with padded 15.6\" sleeve.",
    tags: [],
  },
  {
    id: "p-010",
    name: "Ember Scented Candle Trio",
    category: "Specialty",
    brand: "Rouge",
    price: 32.5,
    rating: 4.4,
    reviews: 76,
    stock: 150,
    description:
      "Set of 3 soy candles in warm, woody and citrus scents.",
    tags: ["new"],
  },
];
