import { Nav } from "@/components/layout/Nav";

export default function ShopLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className="min-h-screen bg-shop-app flex flex-col">
      <Nav />
      <main id="main-content" className="flex-1 w-full max-w-7xl mx-auto px-4 py-8">
        {children}
      </main>
      <footer className="border-t border-shop-default py-6 text-center text-sm text-shop-muted">
        ShopMart — ERIOS Connected Commerce Storefront
      </footer>
    </div>
  );
}
