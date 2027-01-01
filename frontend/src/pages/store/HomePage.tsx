import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowRight, ShoppingBag } from 'lucide-react'
import { fetchCategories, fetchProducts } from '@/services/api'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { ProductCard } from '@/components/store/ProductCard'

export function HomePage() {
  const productsQuery = useQuery({
    queryKey: ['products', 'home'],
    queryFn: () => fetchProducts(0, 8),
  })
  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => fetchCategories(0, 12),
  })

  return (
    <div>
      <section className="relative overflow-hidden bg-gradient-to-br from-primary via-primary/80 to-primary/60 text-primary-foreground">
        <div className="mx-auto max-w-7xl px-4 py-20 sm:px-6 sm:py-28">
          <div className="max-w-2xl space-y-6">
            <h1 className="text-4xl font-bold tracking-tight sm:text-5xl">
              Everything you need, delivered fast
            </h1>
            <p className="text-lg text-primary-foreground/80">
              Browse a curated catalog of products across categories. Add to cart,
              checkout in seconds, and track your orders in real time.
            </p>
            <div className="flex gap-3">
              <Button asChild variant="secondary" size="lg">
                <Link to="/products">
                  Shop now <ArrowRight className="size-4" />
                </Link>
              </Button>
              <Button
                asChild
                size="lg"
                variant="outline"
                className="border-primary-foreground/40 text-primary-foreground hover:bg-primary-foreground/10 hover:text-primary-foreground"
              >
                <Link to="/register">Create account</Link>
              </Button>
            </div>
          </div>
        </div>
      </section>

      <section className="mx-auto max-w-7xl px-4 py-12 sm:px-6">
        <div className="mb-6 flex items-center justify-between">
          <h2 className="text-2xl font-semibold">Shop by category</h2>
        </div>
        {categoriesQuery.isLoading ? (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
            {Array.from({ length: 6 }).map((_, i) => (
              <Skeleton key={i} className="h-28 rounded-lg" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
            {(categoriesQuery.data?.content ?? []).map((category) => (
              <Link key={category.id} to={`/products?category=${category.id}`}>
                <Card className="group h-full transition-all hover:border-primary/50 hover:shadow-md">
                  <CardContent className="flex h-28 flex-col items-center justify-center gap-2 p-4">
                    <span className="text-sm font-medium text-center group-hover:text-primary transition-colors">
                      {category.name}
                    </span>
                    <span className="text-xs text-muted-foreground line-clamp-2 text-center">
                      {category.description}
                    </span>
                  </CardContent>
                </Card>
              </Link>
            ))}
          </div>
        )}
      </section>

      <section className="mx-auto max-w-7xl px-4 pb-16 sm:px-6">
        <div className="mb-6 flex items-center justify-between">
          <h2 className="text-2xl font-semibold">Featured products</h2>
          <Button asChild variant="ghost">
            <Link to="/products">
              View all <ArrowRight className="size-4" />
            </Link>
          </Button>
        </div>
        {productsQuery.isLoading ? (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
            {Array.from({ length: 8 }).map((_, i) => (
              <Skeleton key={i} className="h-72 rounded-lg" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
            {(productsQuery.data?.content ?? []).map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
        )}
      </section>

      <section className="border-t bg-muted/40">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-6 px-4 py-12 sm:flex-row sm:px-6">
          <div className="flex items-center gap-4">
            <div className="flex size-14 items-center justify-center rounded-full bg-primary/10">
              <ShoppingBag className="size-7 text-primary" />
            </div>
            <div>
              <h3 className="text-lg font-semibold">Ready to start shopping?</h3>
              <p className="text-sm text-muted-foreground">
                {productsQuery.data?.totalElements
                  ? `${productsQuery.data.totalElements}+ products available`
                  : 'Browse our catalog'}
              </p>
            </div>
          </div>
          <Button asChild size="lg">
            <Link to="/products">
              Explore products <ArrowRight className="size-4" />
            </Link>
          </Button>
        </div>
      </section>
    </div>
  )
}
