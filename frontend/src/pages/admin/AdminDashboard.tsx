import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { ArrowRight, Package, ShoppingBag, Tags } from 'lucide-react'
import { fetchAdminOrders, fetchAdminStats } from '@/services/api'
import { formatPrice } from '@/lib/format'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'

function StatCard({
  title,
  value,
  icon: Icon,
  to,
}: {
  title: string
  value: string | number
  icon: typeof Package
  to: string
}) {
  return (
    <Link to={to}>
      <Card className="h-full transition-all hover:border-primary/50 hover:shadow-md">
        <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
          <CardTitle className="text-sm font-medium text-muted-foreground">
            {title}
          </CardTitle>
          <Icon className="size-5 text-primary" />
        </CardHeader>
        <CardContent>
          <p className="text-3xl font-bold">{value}</p>
        </CardContent>
      </Card>
    </Link>
  )
}

export function AdminDashboard() {
  const statsQuery = useQuery({
    queryKey: ['admin', 'stats'],
    queryFn: fetchAdminStats,
  })
  const recentOrdersQuery = useQuery({
    queryKey: ['admin', 'orders', 'recent'],
    queryFn: () => fetchAdminOrders(0, 5),
  })
  const stats = statsQuery.data

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Dashboard</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          Overview of your store activity.
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Products"
          value={stats?.totalProducts ?? '—'}
          icon={Package}
          to="/admin/products"
        />
        <StatCard
          title="Categories"
          value={stats?.totalCategories ?? '—'}
          icon={Tags}
          to="/admin/categories"
        />
        <StatCard
          title="Total revenue"
          value={stats ? formatPrice(Number(stats.totalRevenue)) : '—'}
          icon={ShoppingBag}
          to="/admin/orders"
        />
        <StatCard
          title="Total orders"
          value={stats?.totalOrders ?? '—'}
          icon={ShoppingBag}
          to="/admin/orders"
        />
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle>Recent orders</CardTitle>
          <Link
            to="/admin/orders"
            className="flex items-center gap-1 text-sm font-medium text-primary hover:underline"
          >
            View all <ArrowRight className="size-4" />
          </Link>
        </CardHeader>
        <CardContent>
          {recentOrdersQuery.isLoading ? (
            <div className="space-y-2">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10" />
              ))}
            </div>
          ) : (recentOrdersQuery.data?.content ?? []).length === 0 ? (
            <p className="py-8 text-center text-sm text-muted-foreground">
              No orders yet.
            </p>
          ) : (
            <div className="space-y-2">
              {(recentOrdersQuery.data?.content ?? []).map((order) => (
                <Link
                  key={order.id}
                  to={`/admin/orders?highlight=${order.id}`}
                  className="flex items-center justify-between rounded-lg border p-3 transition-colors hover:bg-muted/50"
                >
                  <div>
                    <p className="font-medium">Order #{order.id}</p>
                    <p className="text-xs text-muted-foreground">
                      {(order.items ?? []).length} items · Ref {order.paymentRefNo}
                    </p>
                  </div>
                  <div className="flex items-center gap-3">
                    <span className="font-semibold">
                      {formatPrice(order.totalPrice)}
                    </span>
                    <Badge>{order.orderStatus}</Badge>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}