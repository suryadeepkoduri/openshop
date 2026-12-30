import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  fetchAdminOrders,
  fetchAdminOrdersByStatus,
  updateOrderStatus,
} from '@/services/api'
import { getErrorMessage } from '@/lib/api'
import { formatDate, formatPrice } from '@/lib/format'
import { ORDER_STATUSES } from '@/types'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'

type Filter = 'ALL' | (typeof ORDER_STATUSES)[number]

const NEXT_STATUSES: Record<string, string[]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['PROCESSING', 'CANCELLED'],
  PROCESSING: ['SHIPPED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: ['REFUNDED'],
  CANCELLED: [],
  REFUNDED: [],
}

export function AdminOrdersPage() {
  const queryClient = useQueryClient()
  const [filter, setFilter] = useState<Filter>('ALL')
  const [page, setPage] = useState(0)
  const pageSize = 20

  const ordersQuery = useQuery({
    queryKey: ['admin', 'orders', filter, page],
    queryFn: () =>
      filter === 'ALL'
        ? fetchAdminOrders(page, pageSize)
        : fetchAdminOrdersByStatus(filter, page, pageSize),
  })

  const statusMutation = useMutation({
    mutationFn: ({ orderId, status }: { orderId: number; status: string }) =>
      updateOrderStatus(orderId, status),
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ['admin', 'orders'],
      })
      toast.success('Order status updated')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-3xl font-bold tracking-tight">Orders</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Manage order statuses across your store.
        </p>
      </div>

      <Tabs
        value={filter}
        onValueChange={(value) => {
          setFilter(value as Filter)
          setPage(0)
        }}
      >
        <TabsList className="flex-wrap justify-start">
          <TabsTrigger value="ALL">All</TabsTrigger>
          {ORDER_STATUSES.map((status) => (
            <TabsTrigger key={status} value={status}>
              {status[0] + status.slice(1).toLowerCase()}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      <div className="mt-6">
        {ordersQuery.isLoading ? (
          <div className="space-y-4">
            <Skeleton className="h-12" />
            <Skeleton className="h-96" />
          </div>
        ) : (ordersQuery.data?.content ?? []).length === 0 ? (
          <Card>
            <CardContent className="py-16 text-center text-sm text-muted-foreground">
              No orders{filter !== 'ALL' ? ` with status ${filter}` : ''}.
            </CardContent>
          </Card>
        ) : (
          <Card>
            <CardContent className="p-0">
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Order</TableHead>
                    <TableHead>Date</TableHead>
                    <TableHead>Customer</TableHead>
                    <TableHead>Items</TableHead>
                    <TableHead>Total</TableHead>
                    <TableHead>Payment</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead className="text-right">Update</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(ordersQuery.data?.content ?? []).map((order) => (
                    <TableRow key={order.id}>
                      <TableCell className="font-mono text-xs font-medium">
                        #{order.id}
                        <div className="text-muted-foreground">
                          {order.paymentRefNo}
                        </div>
                      </TableCell>
                      <TableCell>{formatDate(order.orderDate)}</TableCell>
                      <TableCell>
                        <div>
                          <p className="font-medium">
                            {order.customerName ?? 'Customer'}
                          </p>
                          <p className="text-xs text-muted-foreground">
                            {order.customerEmail ?? order.shippingAddress?.city}
                          </p>
                        </div>
                      </TableCell>
                      <TableCell>
                        {(order.items ?? []).reduce(
                          (sum, i) => sum + i.quantity,
                          0,
                        )}
                      </TableCell>
                      <TableCell className="font-semibold">
                        {formatPrice(order.totalPrice)}
                      </TableCell>
                      <TableCell>
                        <Badge variant="secondary">{order.paymentStatus}</Badge>
                      </TableCell>
                      <TableCell>
                        <Badge>{order.orderStatus}</Badge>
                      </TableCell>
                      <TableCell>
                        <div className="flex justify-end">
                          <Select
                            value={order.orderStatus}
                            onValueChange={(value) =>
                              statusMutation.mutate({
                                orderId: order.id,
                                status: value,
                              })
                            }
                          >
                            <SelectTrigger className="h-8 w-36">
                              <SelectValue />
                            </SelectTrigger>
                            <SelectContent>
                              {[order.orderStatus, ...(NEXT_STATUSES[order.orderStatus] ?? [])].map(
                                (status) => (
                                  <SelectItem key={status} value={status}>
                                    {status[0] + status.slice(1).toLowerCase()}
                                  </SelectItem>
                                ),
                              )}
                            </SelectContent>
                          </Select>
                        </div>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
        )}
        {(ordersQuery.data?.totalPages ?? 0) > 1 && (
          <div className="mt-6 flex items-center justify-center gap-2">
            <Button
              variant="outline"
              size="sm"
              disabled={ordersQuery.data?.first}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
            >
              Previous
            </Button>
            <span className="text-sm text-muted-foreground">
              Page {page + 1} of {ordersQuery.data?.totalPages}
            </span>
            <Button
              variant="outline"
              size="sm"
              disabled={ordersQuery.data?.last}
              onClick={() => setPage((p) => p + 1)}
            >
              Next
            </Button>
          </div>
        )}
      </div>
    </div>
  )
}
