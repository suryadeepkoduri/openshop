import { Link, useNavigate, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { ChevronLeft, Download, MapPin, X } from 'lucide-react'
import { cancelOrder, fetchOrder } from '@/services/api'
import { downloadAsFile, getErrorMessage } from '@/lib/api'
import { formatDate, formatPrice } from '@/lib/format'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Separator } from '@/components/ui/separator'
import { Skeleton } from '@/components/ui/skeleton'

const CANCELLABLE = new Set(['PENDING', 'CONFIRMED', 'PROCESSING'])

export function OrderDetailPage() {
  const { orderId } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const query = useQuery({
    queryKey: ['order', Number(orderId)],
    queryFn: () => fetchOrder(Number(orderId)),
    enabled: !!orderId,
  })

  const cancelMutation = useMutation({
    mutationFn: () => cancelOrder(Number(orderId)),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['order', Number(orderId)] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      toast.success('Order cancelled')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const order = query.data

  if (query.isLoading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
        <Skeleton className="h-96 rounded-xl" />
      </div>
    )
  }

  if (!order) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-24 text-center sm:px-6">
        <p className="text-lg font-medium">Order not found</p>
        <Button asChild variant="link" className="mt-2">
          <Link to="/orders">Back to orders</Link>
        </Button>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
      <Button asChild variant="ghost" size="sm" className="mb-6 -ml-2">
        <Link to="/orders">
          <ChevronLeft className="size-4" /> Back to orders
        </Link>
      </Button>

      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Order #{order.id}</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            Placed on {formatDate(order.orderDate)} · Ref {order.paymentRefNo}
          </p>
        </div>
        <div className="flex gap-2">
          <Button
            variant="outline"
            onClick={async () => {
              try {
                await downloadAsFile(
                  `/api/orders/${order.id}/invoice`,
                  `order-${order.id}-invoice.txt`,
                )
              } catch {
                toast.error('Could not download invoice')
              }
            }}
          >
            <Download className="size-4" /> Invoice
          </Button>
          {CANCELLABLE.has(order.orderStatus) && (
            <Button
              variant="destructive"
              disabled={cancelMutation.isPending}
              onClick={() => cancelMutation.mutate()}
            >
              <X className="size-4" /> Cancel order
            </Button>
          )}
        </div>
      </div>

      <div className="mb-6 flex flex-wrap gap-2">
        <Badge>{order.orderStatus}</Badge>
        <Badge variant="secondary">Payment: {order.paymentStatus}</Badge>
        {order.trackingId && (
          <Badge variant="outline">
            Tracking: {order.trackingId} {order.courierName ? `(${order.courierName})` : ''}
          </Badge>
        )}
      </div>

      <div className="grid gap-6 lg:grid-cols-[1fr_320px]">
        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Items</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              {(order.items ?? []).map((item) => (
                <div key={item.id} className="flex items-center justify-between gap-4">
                  <div>
                    <p className="font-medium">
                      {item.variant?.name ?? `Variant #${item.variant?.id ?? '?'}`}
                    </p>
                    <p className="text-sm text-muted-foreground">
                      Qty {item.quantity} ×{' '}
                      {formatPrice(
                        item.quantity > 0
                          ? Number(item.price) / item.quantity
                          : Number(item.price),
                      )}
                    </p>
                  </div>
                  <span className="font-semibold">
                    {formatPrice(item.price)}
                  </span>
                </div>
              ))}
            </CardContent>
          </Card>

          {order.orderNotes && (
            <Card>
              <CardHeader>
                <CardTitle>Order notes</CardTitle>
              </CardHeader>
              <CardContent>
                <p className="text-sm text-muted-foreground">{order.orderNotes}</p>
              </CardContent>
            </Card>
          )}
        </div>

        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <MapPin className="size-4 text-primary" /> Shipping address
              </CardTitle>
            </CardHeader>
            <CardContent className="text-sm">
              <p className="font-medium">{order.shippingAddress.addressLine}</p>
              <p className="text-muted-foreground">
                {order.shippingAddress.city}, {order.shippingAddress.state}{' '}
                {order.shippingAddress.pincode}
              </p>
              <p className="text-muted-foreground">{order.shippingAddress.country}</p>
            </CardContent>
          </Card>

          <Card>
            <CardContent className="space-y-3 p-6">
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Items total</span>
                <span>{formatPrice(order.totalItemPrice)}</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Shipping</span>
                <span>{formatPrice(order.totalShippingPrice)}</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-muted-foreground">Tax</span>
                <span>{formatPrice(order.taxAmount)}</span>
              </div>
              <Separator />
              <div className="flex justify-between text-lg font-bold">
                <span>Total</span>
                <span>{formatPrice(order.totalPrice)}</span>
              </div>
            </CardContent>
          </Card>

          <Button
            variant="ghost"
            className="w-full"
            onClick={() => navigate('/orders')}
          >
            View all orders
          </Button>
        </div>
      </div>
    </div>
  )
}