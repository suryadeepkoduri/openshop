import { api } from '@/lib/api'
import type {
  Address,
  AddressRequest,
  Cart,
  CartItemRequest,
  Category,
  Page,
  Product,
  ProductRequest,
  Order,
  OrderRequest,
  User,
  UpdateProfileRequest,
} from '@/types'

const PRODUCT_LIST_SIZE = 60

export async function fetchProducts(
  page = 0,
  size = PRODUCT_LIST_SIZE,
  categoryId?: number,
): Promise<Page<Product>> {
  const res = await api.get<Page<Product>>('/api/products', {
    params: { page, size, ...(categoryId != null ? { categoryId } : {}) },
  })
  return res.data
}

export async function fetchProduct(productId: number): Promise<Product> {
  const res = await api.get<Product>(`/api/products/${productId}`)
  return res.data
}

export async function fetchAllProducts(): Promise<Product[]> {
  const products: Product[] = []
  let page = 0
  while (page < 20) {
    const result = await fetchProducts(page, 100)
    products.push(...result.content)
    if (result.last || result.content.length === 0) break
    page += 1
  }
  return products
}

export async function fetchCategories(page = 0, size = 100): Promise<Page<Category>> {
  const res = await api.get<Page<Category>>('/api/categories', { params: { page, size } })
  return res.data
}

export async function fetchCart(): Promise<Cart> {
  const res = await api.get<Cart>('/api/cart')
  return res.data
}

export async function addCartItem(body: CartItemRequest): Promise<void> {
  await api.post('/api/cart/items', body)
}

export async function updateCartItem(cartItemId: number, body: CartItemRequest): Promise<void> {
  await api.put(`/api/cart/items/${cartItemId}`, body)
}

export async function removeCartItem(cartItemId: number): Promise<void> {
  await api.delete(`/api/cart/items/${cartItemId}`)
}

export async function fetchOrders(): Promise<Order[]> {
  const res = await api.get<Order[]>('/api/orders')
  return res.data
}

export async function fetchOrder(orderId: number): Promise<Order> {
  const res = await api.get<Order>(`/api/orders/${orderId}`)
  return res.data
}

export async function createOrder(body: OrderRequest): Promise<Order> {
  const res = await api.post<Order>('/api/orders', body)
  return res.data
}

export async function cancelOrder(orderId: number): Promise<void> {
  await api.delete(`/api/orders/${orderId}`)
}

export async function fetchProfile(): Promise<User> {
  const res = await api.get<User>('/api/users/me')
  return res.data
}

export async function updateProfile(body: UpdateProfileRequest): Promise<User> {
  const res = await api.put<User>('/api/users/me', body)
  return res.data
}

export async function fetchAddresses(): Promise<Address[]> {
  const res = await api.get<Address[]>('/api/users/me/addresses')
  return res.data
}

export async function addAddress(body: AddressRequest): Promise<Address> {
  const res = await api.post<Address>('/api/users/me/addresses', body)
  return res.data
}

export async function updateAddress(
  addressId: number,
  body: AddressRequest,
): Promise<Address> {
  const res = await api.put<Address>(`/api/users/me/addresses/${addressId}`, body)
  return res.data
}

export async function deleteAddress(addressId: number): Promise<void> {
  await api.delete(`/api/users/me/addresses/${addressId}`)
}

// ---- Admin ----

export interface AdminStats {
  totalProducts: number
  totalCategories: number
  totalOrders: number
  totalRevenue: number
}

export async function fetchAdminStats(): Promise<AdminStats> {
  const res = await api.get<AdminStats>('/api/admin/stats')
  return res.data
}

export async function fetchAdminProducts(page = 0, size = 20) {
  const res = await api.get<Page<Product>>('/api/admin/products', {
    params: { page, size },
  })
  return res.data
}

export async function fetchAllAdminProducts(): Promise<Product[]> {
  const products: Product[] = []
  let page = 0
  while (page < 20) {
    const result = await fetchAdminProducts(page, 100)
    products.push(...result.content)
    if (result.last || result.content.length === 0) break
    page += 1
  }
  return products
}

export async function createProduct(body: ProductRequest): Promise<Product> {
  const res = await api.post<Product>('/api/admin/products', body)
  return res.data
}

export async function updateProduct(
  productId: number,
  body: ProductRequest,
): Promise<Product> {
  const res = await api.put<Product>(`/api/admin/products/${productId}`, body)
  return res.data
}

export async function deleteProduct(productId: number): Promise<void> {
  await api.delete(`/api/admin/products/${productId}`)
}

export async function createCategory(body: { name: string; description?: string }) {
  const res = await api.post<Category>('/api/admin/categories', body)
  return res.data
}

export async function updateCategory(
  categoryId: number,
  body: { name: string; description?: string },
) {
  const res = await api.put<Category>(`/api/admin/categories/${categoryId}`, body)
  return res.data
}

export async function deleteCategory(categoryId: number): Promise<void> {
  await api.delete(`/api/admin/categories/${categoryId}`)
}

export async function fetchAdminOrders(page = 0, size = 20) {
  const res = await api.get<Page<Order>>('/api/admin/orders', {
    params: { page, size },
  })
  return res.data
}

export async function fetchAdminOrdersByStatus(
  status: string,
  page = 0,
  size = 20,
) {
  const res = await api.get<Page<Order>>('/api/admin/orders/status', {
    params: { orderStatus: status, page, size },
  })
  return res.data
}

export async function fetchAllAdminOrders(): Promise<Order[]> {
  const orders: Order[] = []
  let page = 0
  while (page < 20) {
    const result = await fetchAdminOrders(page, 100)
    orders.push(...result.content)
    if (result.last || result.content.length === 0) break
    page += 1
  }
  return orders
}

export async function updateOrderStatus(orderId: number, status: string): Promise<Order> {
  const res = await api.put<Order>(`/api/admin/orders/${orderId}/status`, status, {
    headers: { 'Content-Type': 'application/json' },
  })
  return res.data
}