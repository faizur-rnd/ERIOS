import Link from "next/link";

export function Nav() {
  return (
    <header className="bg-shop-surface border-b border-shop-default">
      <nav className="max-w-7xl mx-auto px-4 py-3 flex flex-wrap gap-4 items-center">
        <Link href="/" className="text-shop-heading font-semibold text-lg">
          ShopMart
        </Link>
        <Link href="/products" className="text-shop-body hover:text-shop-heading">
          Products
        </Link>
        <Link href="/cart" className="text-shop-body hover:text-shop-heading">
          Cart
        </Link>
        <Link href="/account" className="text-shop-body hover:text-shop-heading">
          Account
        </Link>
      </nav>
    </header>
  );
}
