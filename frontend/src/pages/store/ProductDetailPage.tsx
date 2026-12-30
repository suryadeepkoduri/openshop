import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, Minus, Plus, ShoppingCart } from 'lucide-react'
import { fetchProduct } from '@/services/api'
import { useCart } from '@/hooks/use-cart'
import { useAuth } from '@/lib/auth'
import { formatPrice } from '@/lib/format'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'
import { ProductImage } from '@/components/store/ProductImage'
import { toast } from 'sonner'

export function ProductDetailPage() {
  const { productId } = useParams()
  const navigate = useNavigate()
  const location = useLocation()
  const { token } = useAuth()
  const { addToCart } = useCart()
  const [variantId, setVariantId] = useState<number | undefined>(undefined)
  const [quantity, setQuantity] = useState(1)

  const query = useQuery({
    queryKey: ['product', Number(productId)],
    queryFn: () => fetchProduct(Number(productId)),
    enabled: !!productId,
  })

  const product = query.data
  const selectedVariant =
    product?.variants?.find((v) => v.id === variantId) ?? product?.variants?.[0]

  const handleAddToCart = () => {
    if (!selectedVariant) return
    if (!token) {
      toast.info('Please sign in to add items to your cart')
      navigate('/login', { state: { from: location.pathname } })
      return
    }
    addToCart({ variantId: selectedVariant.id, quantity })
  }

  if (query.isLoading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
        <Skeleton className="h-96 rounded-xl" />
      </div>
    )
  }

  if (!product) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-24 text-center sm:px-6">
        <p className="text-lg font-medium">Product not found</p>
        <Button asChild variant="link" className="mt-2">
          <Link to="/products">Back to shop</Link>
        </Button>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <Button asChild variant="ghost" size="sm" className="mb-6 -ml-2">
        <Link to="/products">
          <ChevronLeft className="size-4" /> Back to shop
        </Link>
      </Button>

      <div className="grid gap-10 lg:grid-cols-2">
        <ProductImage
          productId={product.id}
          name={product.name}
          imageUrl={product.imageUrls?.[0]}
          className="aspect-square w-full rounded-xl"
        />

        <div className="flex flex-col gap-6">
          <div>
            <div className="mb-2 flex items-center gap-2">
              <Badge variant="secondary">{product.categoryName}</Badge>
              {!product.enabled && <Badge variant="outline">Hidden</Badge>}
            </div>
            <h1 className="text-3xl font-bold tracking-tight">{product.name}</h1>
            <p className="mt-4 leading-relaxed text-muted-foreground">
              {product.description || 'No description available.'}
            </p>
          </div>

          <div className="rounded-lg bg-muted/50 p-4">
            <p className="text-2xl font-bold">
              {selectedVariant ? formatPrice(selectedVariant.price) : '—'}
            </p>
            <p className="mt-1 text-sm text-muted-foreground">
              {selectedVariant
                ? selectedVariant.stockQuantity > 0
                  ? `${selectedVariant.stockQuantity} in stock`
                  : 'Out of stock'
                : 'Select a variant'}
            </p>
          </div>

          {product.variants?.length > 0 && (
            <div className="space-y-2">
              <Label>Variant</Label>
              <div className="flex flex-wrap gap-2">
                {product.variants.map((variant) => (
                  <Button
                    key={variant.id}
                    type="button"
                    variant={variantId === variant.id || (!variantId && variant === selectedVariant) ? 'default' : 'outline'}
                    onClick={() => {
                      setVariantId(variant.id)
                      setQuantity(1)
                    }}
                  >
                    {variant.name}
                    <span className="ml-2 text-xs opacity-70">
                      {formatPrice(variant.price)}
                    </span>
                  </Button>
                ))}
              </div>
            </div>
          )}

          <div className="flex items-center gap-4">
            <div className="flex items-center rounded-lg border">
              <Button
                type="button"
                variant="ghost"
                size="icon"
                className="rounded-none"
                disabled={quantity <= 1}
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
              >
                <Minus className="size-4" />
              </Button>
              <span className="w-10 text-center font-medium">{quantity}</span>
              <Button
                type="button"
                variant="ghost"
                size="icon"
                className="rounded-none"
                disabled={selectedVariant ? quantity >= selectedVariant.stockQuantity : false}
                onClick={() => setQuantity((q) => q + 1)}
              >
                <Plus className="size-4" />
              </Button>
            </div>

            <Button
              size="lg"
              className="flex-1"
              disabled={!selectedVariant || selectedVariant.stockQuantity <= 0}
              onClick={handleAddToCart}
            >
              <ShoppingCart className="size-4" />
              Add to cart
            </Button>
          </div>
        </div>
      </div>

      {product.variants?.length > 0 && (
        <div className="mt-12">
          <h2 className="mb-4 text-xl font-semibold">Available variants</h2>
          <Card>
            <CardContent className="p-0">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b text-left text-muted-foreground">
                    <th className="px-4 py-3 font-medium">Variant</th>
                    <th className="px-4 py-3 font-medium">Price</th>
                    <th className="px-4 py-3 font-medium">Stock</th>
                  </tr>
                </thead>
                <tbody>
                  {product.variants.map((variant) => (
                    <tr key={variant.id} className="border-b last:border-0">
                      <td className="px-4 py-3">{variant.name}</td>
                      <td className="px-4 py-3 font-medium">
                        {formatPrice(variant.price)}
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={
                            variant.stockQuantity > 0
                              ? 'text-emerald-600'
                              : 'text-muted-foreground'
                          }
                        >
                          {variant.stockQuantity > 0
                            ? `${variant.stockQuantity} in stock`
                            : 'Out of stock'}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  )
}
