import { useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { fetchCategories, fetchProducts } from '@/services/api'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { ProductCard } from '@/components/store/ProductCard'

export function ProductsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const categoryIdParam = searchParams.get('category')
  const pageParam = searchParams.get('page')
  const categoryId = categoryIdParam ? Number(categoryIdParam) : undefined
  const page = pageParam ? Math.max(0, Number(pageParam)) : 0

  const productsQuery = useQuery({
    queryKey: ['products', { page, categoryId }],
    queryFn: () => fetchProducts(page, 24, categoryId),
  })
  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => fetchCategories(0, 100),
  })

  const setPage = (next: number) => {
    const params = new URLSearchParams(searchParams)
    if (next === 0) {
      params.delete('page')
    } else {
      params.set('page', String(next))
    }
    setSearchParams(params)
  }

  const setCategory = (id: number | undefined) => {
    const params = new URLSearchParams(searchParams)
    if (id === undefined) {
      params.delete('category')
    } else {
      params.set('category', String(id))
    }
    params.delete('page')
    setSearchParams(params)
  }

  const data = productsQuery.data

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-3xl font-bold tracking-tight">Shop all products</h1>

      <div className="mb-8 flex flex-wrap gap-2">
        <Button
          variant={categoryId === undefined ? 'default' : 'outline'}
          size="sm"
          onClick={() => setCategory(undefined)}
        >
          All
        </Button>
        {(categoriesQuery.data?.content ?? []).map((category) => (
          <Button
            key={category.id}
            variant={categoryId === category.id ? 'default' : 'outline'}
            size="sm"
            onClick={() => setCategory(category.id)}
          >
            {category.name}
          </Button>
        ))}
      </div>

      {productsQuery.isLoading ? (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
          {Array.from({ length: 8 }).map((_, i) => (
            <Skeleton key={i} className="h-72 rounded-lg" />
          ))}
        </div>
      ) : data && data.content.length > 0 ? (
        <>
          <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
            {data.content.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>
          {data.totalPages > 1 && (
            <div className="mt-10 flex items-center justify-center gap-2">
              <Button
                variant="outline"
                size="sm"
                disabled={data.first}
                onClick={() => setPage(page - 1)}
              >
                Previous
              </Button>
              <span className="text-sm text-muted-foreground">
                Page {page + 1} of {data.totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={data.last}
                onClick={() => setPage(page + 1)}
              >
                Next
              </Button>
            </div>
          )}
        </>
      ) : (
        <div className="py-20 text-center">
          <p className="text-lg font-medium">No products found</p>
          <p className="mt-1 text-sm text-muted-foreground">
            Try a different category or check back later.
          </p>
        </div>
      )}
    </div>
  )
}
