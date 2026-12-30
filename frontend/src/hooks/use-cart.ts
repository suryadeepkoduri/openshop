import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { useAuth } from '@/lib/auth'
import { getErrorMessage } from '@/lib/api'
import {
  addCartItem,
  fetchAllProducts,
  fetchCart,
  removeCartItem,
  updateCartItem,
} from '@/services/api'
import type { Cart, Product, Variant } from '@/types'

export interface EnrichedCartItem {
  id: number
  variantId: number
  quantity: number
  product?: Product
  variant?: Variant
  lineTotal: number
}

export function useCart() {
  const { token } = useAuth()
  const queryClient = useQueryClient()

  const cartQuery = useQuery<Cart>({
    queryKey: ['cart'],
    queryFn: fetchCart,
    enabled: !!token,
  })

  const productsQuery = useQuery({
    queryKey: ['all-products'],
    queryFn: fetchAllProducts,
    staleTime: 5 * 60 * 1000,
    enabled: !!token && (cartQuery.data?.cartItems?.length ?? 0) > 0,
  })

  const variantIndex = new Map<number, { product: Product; variant: Variant }>()
  for (const product of productsQuery.data ?? []) {
    for (const variant of product.variants ?? []) {
      variantIndex.set(variant.id, { product, variant })
    }
  }

  const items: EnrichedCartItem[] = (cartQuery.data?.cartItems ?? []).map((item) => {
    const entry = variantIndex.get(item.variantId)
    const price = Number(entry?.variant.price ?? 0)
    return {
      ...item,
      product: entry?.product,
      variant: entry?.variant,
      lineTotal: price * item.quantity,
    }
  })

  const total = items.reduce((sum, item) => sum + item.lineTotal, 0)

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['cart'] })

  const addMutation = useMutation({
    mutationFn: (body: { variantId: number; quantity: number }) => addCartItem(body),
    onSuccess: () => {
      invalidate()
      toast.success('Added to cart')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const updateMutation = useMutation({
    mutationFn: ({
      cartItemId,
      variantId,
      quantity,
    }: {
      cartItemId: number
      variantId: number
      quantity: number
    }) => updateCartItem(cartItemId, { variantId, quantity }),
    onSuccess: () => invalidate(),
  })

  const removeMutation = useMutation({
    mutationFn: (cartItemId: number) => removeCartItem(cartItemId),
    onSuccess: () => {
      invalidate()
      toast.success('Removed from cart')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  return {
    cart: cartQuery.data,
    items,
    total,
    isLoading: cartQuery.isLoading || productsQuery.isLoading,
    addToCart: addMutation.mutate,
    updateItem: updateMutation.mutate,
    removeItem: removeMutation.mutate,
    isUpdating: updateMutation.isPending || removeMutation.isPending,
  }
}