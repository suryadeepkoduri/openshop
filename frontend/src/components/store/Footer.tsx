import { Link } from 'react-router-dom'
import { ShoppingBag } from 'lucide-react'

export function Footer() {
  return (
    <footer className="border-t bg-muted/40">
      <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-4 px-4 py-8 sm:flex-row sm:px-6">
        <div className="flex items-center gap-2">
          <ShoppingBag className="size-5 text-primary" />
          <span className="font-semibold">OpenShop</span>
        </div>
        <p className="text-sm text-muted-foreground">
          © {new Date().getFullYear()} OpenShop. All rights reserved.
        </p>
        <nav className="flex gap-6 text-sm text-muted-foreground">
          <Link to="/products" className="transition-colors hover:text-foreground">
            Shop
          </Link>
          <Link to="/login" className="transition-colors hover:text-foreground">
            Sign in
          </Link>
        </nav>
      </div>
    </footer>
  )
}
