import { Link, useNavigate } from 'react-router-dom'
import { Minus, Plus, ShoppingBag, Trash2 } from 'lucide-react'
import { useCart } from '@/hooks/use-cart'
import { useAuth } from '@/lib/auth'
import { formatPrice } from '@/lib/format'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { ProductImage } from '@/components/store/ProductImage'

export function CartPage() {
  const { token } = useAuth()
  const navigate = useNavigate()
  const { items, total, isLoading, updateItem, removeItem, isUpdating } = useCart()

  if (isLoading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
        <Skeleton className="h-40 rounded-xl" />
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-3xl font-bold tracking-tight">Shopping cart</h1>

      {!token ? (
        <Card>
          <CardContent className="flex flex-col items-center gap-4 py-16 text-center">
            <ShoppingBag className="size-12 text-muted-foreground" />
            <p className="text-lg font-medium">You need an account to shop</p>
            <p className="text-sm text-muted-foreground">
              Sign in to add items to your cart and place orders.
            </p>
            <Button asChild>
              <Link to="/login">Sign in</Link>
            </Button>
          </CardContent>
        </Card>
      ) : items.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center gap-4 py-16 text-center">
            <ShoppingBag className="size-12 text-muted-foreground" />
            <p className="text-lg font-medium">Your cart is empty</p>
            <p className="text-sm text-muted-foreground">
              Browse the catalog and find something you like.
            </p>
            <Button asChild>
              <Link to="/products">Start shopping</Link>
            </Button>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-8 lg:grid-cols-[1fr_320px]">
          <div className="space-y-4">
            {items.map((item) => (
              <Card key={item.id}>
                <CardContent className="flex gap-4 p-4">
                  <Link to={`/products/${item.product?.id}`} className="shrink-0">
                    <ProductImage
                      productId={item.product?.id ?? 0}
                      name={item.product?.name ?? 'Product'}
                      imageUrl={item.product?.imageUrls?.[0]}
                      className="size-24 rounded-lg"
                    />
                  </Link>
                  <div className="flex flex-1 flex-col justify-between">
                    <div className="flex items-start justify-between gap-4">
                      <div>
                        <Link
                          to={`/products/${item.product?.id}`}
                          className="font-semibold hover:underline"
                        >
                          {item.product?.name ?? 'Unknown product'}
                        </Link>
                        <p className="text-sm text-muted-foreground">
                          {item.variant?.name ?? `Variant #${item.variantId}`}
                        </p>
                      </div>
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label="Remove item"
                        disabled={isUpdating}
                        onClick={() => removeItem(item.id)}
                      >
                        <Trash2 className="size-4" />
                      </Button>
                    </div>
                    <div className="flex items-center justify-between">
                      <div className="flex items-center rounded-lg border">
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon"
                          className="rounded-none"
                          disabled={isUpdating || item.quantity <= 1}
                          onClick={() =>
                            updateItem({
                              cartItemId: item.id,
                              variantId: item.variantId,
                              quantity: item.quantity - 1,
                            })
                          }
                        >
                          <Minus className="size-4" />
                        </Button>
                        <span className="w-10 text-center text-sm font-medium">
                          {item.quantity}
                        </span>
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon"
                          className="rounded-none"
                          disabled={isUpdating}
                          onClick={() =>
                            updateItem({
                              cartItemId: item.id,
                              variantId: item.variantId,
                              quantity: item.quantity + 1,
                            })
                          }
                        >
                          <Plus className="size-4" />
                        </Button>
                      </div>
                      <span className="font-bold">{formatPrice(item.lineTotal)}</span>
                    </div>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>

          <div>
            <Card className="sticky top-24">
              <CardContent className="space-y-4 p-6">
                <h2 className="text-lg font-semibold">Order summary</h2>
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Subtotal</span>
                  <span className="font-medium">{formatPrice(total)}</span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Shipping</span>
                  <span className="font-medium">Calculated at checkout</span>
                </div>
                <div className="border-t pt-4">
                  <div className="flex justify-between text-lg font-bold">
                    <span>Total</span>
                    <span>{formatPrice(total)}</span>
                  </div>
                </div>
                <Button className="w-full" size="lg" onClick={() => navigate('/checkout')}>
                  Proceed to checkout
                </Button>
              </CardContent>
            </Card>
          </div>
        </div>
      )}
    </div>
  )
}
