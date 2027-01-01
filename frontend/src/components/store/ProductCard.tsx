import { Link } from 'react-router-dom'
import type { Product } from '@/types'
import { formatPrice } from '@/lib/format'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { ProductImage } from '@/components/store/ProductImage'

export function ProductCard({ product }: { product: Product }) {
  const lowestPrice = product.variants?.length
    ? Math.min(...product.variants.map((v) => Number(v.price)))
    : 0
  const hasStock = product.variants?.some((v) => v.stockQuantity > 0)

  return (
    <Link to={`/products/${product.id}`} className="group block h-full">
      <Card className="h-full overflow-hidden transition-all hover:shadow-md">
        <ProductImage
          productId={product.id}
          name={product.name}
          imageUrl={product.imageUrls?.[0]}
          className="aspect-square w-full"
        />
        <CardContent className="flex flex-col gap-1 p-4">
          <div className="flex items-start justify-between gap-2">
            <h3 className="line-clamp-1 font-semibold">{product.name}</h3>
            {!product.enabled && <Badge variant="secondary">Hidden</Badge>}
          </div>
          <p className="text-sm text-muted-foreground">{product.categoryName}</p>
          <div className="mt-2 flex items-center justify-between">
            <span className="text-lg font-bold">
              {formatPrice(lowestPrice)}
            </span>
            <span
              className={`text-xs font-medium ${
                hasStock ? 'text-emerald-600' : 'text-muted-foreground'
              }`}
            >
              {hasStock ? 'In stock' : 'Out of stock'}
            </span>
          </div>
        </CardContent>
      </Card>
    </Link>
  )
}