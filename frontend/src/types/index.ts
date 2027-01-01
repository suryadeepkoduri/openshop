export interface User {
  userId: number
  username: string
  email: string
  roles: string[]
}

export interface LoginResponse {
  tokenType: string
  accessToken: string
  refreshToken: string
}

export interface Category {
  id: number
  name: string
  description: string
}

export interface Variant {
  id: number
  name: string
  price: number
  stockQuantity: number
}

export interface Product {
  id: number
  name: string
  description: string
  imageUrls: string[] | null
  enabled: boolean
  categoryId: number | null
  categoryName: string
  variants: Variant[]
}

export interface CartItem {
  id: number
  variantId: number
  quantity: number
  productId: number | null
  productName: string | null
  variantName: string | null
  imageUrl?: string | null
  unitPrice: number | null
  lineTotal: number | null
}

export interface Cart {
  cartItems: CartItem[]
  price: number
}

export interface Address {
  id: number
  addressLine: string
  city: string
  state: string
  country: string
  pincode: string
}

export interface OrderItem {
  id: number
  variant: Variant
  quantity: number
  price: number
}

export interface Order {
  id: number
  paymentRefNo: string
  orderDate: string
  orderStatus: string
  paymentStatus: string
  totalItemPrice: number
  totalShippingPrice: number
  taxAmount: number
  totalPrice: number
  items: OrderItem[]
  shippingAddress: Address
  trackingId: string | null
  courierName: string | null
  orderNotes: string | null
  customerName?: string | null
  customerEmail?: string | null
}

export interface Page<T> {
  content: T[]
  pageable: unknown
  totalElements: number
  totalPages: number
  last: boolean
  first: boolean
  number: number
  size: number
  numberOfElements: number
  empty: boolean
}

export interface UserRegisterRequest {
  username: string
  email: string
  password: string
}

export interface UpdateProfileRequest {
  username: string
}

export interface CartItemRequest {
  variantId: number
  quantity: number
}

export interface AddressRequest {
  addressLine: string
  city: string
  state: string
  country: string
  pincode: string
}

export interface OrderRequest {
  shippingAddressId: number
  paymentMethod: string
  orderNotes?: string
}

export interface VariantRequest {
  id?: number
  name: string
  price: number
  stockQuantity: number
}

export interface ProductRequest {
  name: string
  description?: string
  categoryId?: number
  enabled?: boolean
  imageUrls?: string[]
  variants: VariantRequest[]
}

export interface CategoryRequest {
  name: string
  description?: string
}

export const ORDER_STATUSES = [
  'PENDING',
  'CONFIRMED',
  'PROCESSING',
  'SHIPPED',
  'DELIVERED',
  'CANCELLED',
  'REFUNDED',
] as const

export const PAYMENT_METHODS = ['CASH_ON_DELIVERY', 'CARD', 'UPI'] as const
