import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Package, ShoppingBag } from 'lucide-react'
import { fetchOrders } from '@/services/api'
import { useAuth } from '@/lib/auth'
import { formatDate, formatPrice } from '@/lib/format'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'

export function OrdersPage() {
  const { token } = useAuth()
  const query = useQuery({
    queryKey: ['orders'],
    queryFn: fetchOrders,
    enabled: !!token,
  })

  if (!token) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-24 text-center sm:px-6">
        <p className="text-lg font-medium">Sign in to view your orders</p>
        <Button asChild className="mt-4">
          <Link to="/login">Sign in</Link>
        </Button>
      </div>
    )
  }

  if (query.isLoading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
        <Skeleton className="h-64 rounded-xl" />
      </div>
    )
  }

  const orders = query.data ?? []

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-3xl font-bold tracking-tight">My orders</h1>

      {orders.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center gap-4 py-16 text-center">
            <ShoppingBag className="size-12 text-muted-foreground" />
            <p className="text-lg font-medium">No orders yet</p>
            <p className="text-sm text-muted-foreground">
              When you place an order, it will show up here.
            </p>
            <Button asChild>
              <Link to="/products">Start shopping</Link>
            </Button>
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <Link key={order.id} to={`/orders/${order.id}`}>
              <Card className="transition-all hover:border-primary/50 hover:shadow-md">
                <CardContent className="flex flex-wrap items-center gap-4 p-5">
                  <div className="flex size-12 items-center justify-center rounded-lg bg-muted">
                    <Package className="size-6 text-muted-foreground" />
                  </div>
                  <div className="min-w-32 flex-1">
                    <p className="font-semibold">Order #{order.id}</p>
                    <p className="text-sm text-muted-foreground">
                      {(order.items ?? []).length} item{(order.items ?? []).length === 1 ? '' : 's'} ·{' '}
                      {formatDate(order.orderDate)}
                    </p>
                  </div>
                  <div className="flex items-center gap-4">
                    <div className="text-right">
                      <p className="font-bold">{formatPrice(order.totalPrice)}</p>
                      <p className="text-xs text-muted-foreground">
                        {order.paymentStatus}
                      </p>
                    </div>
                    <Badge>{order.orderStatus}</Badge>
                  </div>
                </CardContent>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}