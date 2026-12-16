import { PRODUCTS } from "@/lib/products";
import { ProductCard } from "@/components/product/ProductCard";

export default function ShopHome() {
  const featured = PRODUCTS.slice(0, 4);
  return (
    <div className="flex flex-col gap-8">
      <section className="bg-shop-secondary-surface rounded-lg p-8 text-center">
        <h1 className="text-3xl font-bold text-shop-heading">Welcome to ShopMart</h1>
        <p className="mt-2 text-shop-body">
          Discover products across fashion, electronics, home, lifestyle,
          specialty and beauty.
        </p>
      </section>
      <section>
        <h2 className="text-xl font-semibold text-shop-heading mb-4">
          Featured products
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {featured.map((p) => (
            <ProductCard key={p.id} product={p} />
          ))}
        </div>
      </section>
    </div>
  );
}
