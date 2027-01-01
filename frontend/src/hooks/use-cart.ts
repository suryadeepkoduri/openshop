import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { useAuth } from '@/lib/auth'
import { getErrorMessage } from '@/lib/api'
import {
  addCartItem,
  fetchCart,
  removeCartItem,
  updateCartItem,
} from '@/services/api'
import type { Cart } from '@/types'

export interface EnrichedCartItem {
  id: number
  variantId: number
  quantity: number
  productId: number | null
  productName: string | null
  variantName: string | null
  imageUrl: string | null
  unitPrice: number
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

  const cart = token ? cartQuery.data : undefined

  const items: EnrichedCartItem[] = (cart?.cartItems ?? []).map((item) => ({
    id: item.id,
    variantId: item.variantId,
    quantity: item.quantity,
    productId: item.productId,
    productName: item.productName,
    variantName: item.variantName,
    imageUrl: item.imageUrl ?? null,
    unitPrice: Number(item.unitPrice ?? 0),
    lineTotal: Number(item.lineTotal ?? 0),
  }))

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
    onError: (error) => toast.error(getErrorMessage(error)),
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
    cart,
    items,
    total,
    isLoading: cartQuery.isLoading,
    addToCart: addMutation.mutate,
    updateItem: updateMutation.mutate,
    removeItem: removeMutation.mutate,
    isUpdating: updateMutation.isPending || removeMutation.isPending,
  }
}
