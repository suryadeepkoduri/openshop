import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { MapPin, Plus, ShoppingBag } from 'lucide-react'
import { addAddress, createOrder, fetchAddresses } from '@/services/api'
import { useCart } from '@/hooks/use-cart'
import { useAuth } from '@/lib/auth'
import { formatPrice } from '@/lib/format'
import { PAYMENT_METHODS } from '@/types'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { Separator } from '@/components/ui/separator'
import { Skeleton } from '@/components/ui/skeleton'
import { Textarea } from '@/components/ui/textarea'
import { getErrorMessage } from '@/lib/api'

const emptyAddressForm = {
  addressLine: '',
  city: '',
  state: '',
  country: '',
  pincode: '',
}

export function CheckoutPage() {
  const { token } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { items, total, isLoading: cartLoading } = useCart()
  const tax = total * 0.05
  const shipping = 150
  const grandTotal = total + tax + shipping

  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null)
  const [paymentMethod, setPaymentMethod] = useState<string>(PAYMENT_METHODS[0])
  const [orderNotes, setOrderNotes] = useState('')
  const [showAddressForm, setShowAddressForm] = useState(false)
  const [addressForm, setAddressForm] = useState(emptyAddressForm)

  const addressesQuery = useQuery({
    queryKey: ['addresses'],
    queryFn: fetchAddresses,
    enabled: !!token,
  })

  useEffect(() => {
    if (selectedAddressId === null && addressesQuery.data?.length) {
      setSelectedAddressId(addressesQuery.data[0].id)
    }
  }, [addressesQuery.data, selectedAddressId])

  const addAddressMutation = useMutation({
    mutationFn: addAddress,
    onSuccess: (address) => {
      setSelectedAddressId(address.id)
      setShowAddressForm(false)
      setAddressForm(emptyAddressForm)
      queryClient.invalidateQueries({ queryKey: ['addresses'] })
      toast.success('Address added')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const placeOrderMutation = useMutation({
    mutationFn: createOrder,
    onSuccess: (order) => {
      queryClient.invalidateQueries({ queryKey: ['cart'] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })
      toast.success('Order placed successfully')
      navigate(`/orders/${order.id}`)
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const handleSubmitAddress = (e: React.FormEvent) => {
    e.preventDefault()
    if (Object.values(addressForm).some((v) => !v.trim())) {
      toast.error('Please fill in all address fields')
      return
    }
    addAddressMutation.mutate(addressForm)
  }

  const handlePlaceOrder = () => {
    if (!selectedAddressId) {
      toast.error('Please select a shipping address')
      return
    }
    if (items.length === 0) {
      toast.error('Your cart is empty')
      return
    }
    placeOrderMutation.mutate({
      shippingAddressId: selectedAddressId,
      paymentMethod,
      orderNotes: orderNotes.trim() || undefined,
    })
  }

  if (!token) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-24 text-center sm:px-6">
        <ShoppingBag className="mx-auto size-12 text-muted-foreground" />
        <p className="mt-4 text-lg font-medium">Sign in to check out</p>
        <Button asChild className="mt-4">
          <Link to="/login">Sign in</Link>
        </Button>
      </div>
    )
  }

  if (cartLoading || addressesQuery.isLoading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
        <Skeleton className="h-96 rounded-xl" />
      </div>
    )
  }

  const addresses = addressesQuery.data ?? []

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-3xl font-bold tracking-tight">Checkout</h1>

      {items.length === 0 ? (
        <Card>
          <CardContent className="flex flex-col items-center gap-4 py-16 text-center">
            <p className="text-lg font-medium">Your cart is empty</p>
            <Button asChild>
              <Link to="/products">Start shopping</Link>
            </Button>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-8 lg:grid-cols-[1fr_360px]">
          <div className="space-y-6">
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <MapPin className="size-5 text-primary" /> Shipping address
                </CardTitle>
              </CardHeader>
              <CardContent className="space-y-4">
                {addresses.length > 0 ? (
                  <RadioGroup
                    value={selectedAddressId === null ? undefined : String(selectedAddressId)}
                    onValueChange={(value) => setSelectedAddressId(Number(value))}
                  >
                    {addresses.map((address) => (
                      <div
                        key={address.id}
                        className="flex items-start gap-3 rounded-lg border p-4"
                      >
                        <RadioGroupItem
                          value={String(address.id)}
                          id={`address-${address.id}`}
                          className="mt-0.5"
                        />
                        <label htmlFor={`address-${address.id}`} className="cursor-pointer">
                          <p className="font-medium">{address.addressLine}</p>
                          <p className="text-sm text-muted-foreground">
                            {address.city}, {address.state} {address.pincode}
                          </p>
                          <p className="text-sm text-muted-foreground">{address.country}</p>
                        </label>
                      </div>
                    ))}
                  </RadioGroup>
                ) : (
                  <p className="text-sm text-muted-foreground">
                    No saved addresses yet. Add one below.
                  </p>
                )}

                {showAddressForm ? (
                  <form onSubmit={handleSubmitAddress} className="grid gap-4 rounded-lg border p-4 sm:grid-cols-2">
                    <div className="sm:col-span-2">
                      <Label htmlFor="addressLine">Address line</Label>
                      <Input
                        id="addressLine"
                        value={addressForm.addressLine}
                        onChange={(e) =>
                          setAddressForm({ ...addressForm, addressLine: e.target.value })
                        }
                        placeholder="Street, building, apartment"
                      />
                    </div>
                    <div>
                      <Label htmlFor="city">City</Label>
                      <Input
                        id="city"
                        value={addressForm.city}
                        onChange={(e) =>
                          setAddressForm({ ...addressForm, city: e.target.value })
                        }
                      />
                    </div>
                    <div>
                      <Label htmlFor="state">State</Label>
                      <Input
                        id="state"
                        value={addressForm.state}
                        onChange={(e) =>
                          setAddressForm({ ...addressForm, state: e.target.value })
                        }
                      />
                    </div>
                    <div>
                      <Label htmlFor="country">Country</Label>
                      <Input
                        id="country"
                        value={addressForm.country}
                        onChange={(e) =>
                          setAddressForm({ ...addressForm, country: e.target.value })
                        }
                      />
                    </div>
                    <div>
                      <Label htmlFor="pincode">Pincode / ZIP</Label>
                      <Input
                        id="pincode"
                        value={addressForm.pincode}
                        onChange={(e) =>
                          setAddressForm({ ...addressForm, pincode: e.target.value })
                        }
                      />
                    </div>
                    <div className="flex gap-2 sm:col-span-2">
                      <Button type="submit" disabled={addAddressMutation.isPending}>
                        Save address
                      </Button>
                      <Button
                        type="button"
                        variant="ghost"
                        onClick={() => setShowAddressForm(false)}
                      >
                        Cancel
                      </Button>
                    </div>
                  </form>
                ) : (
                  <Button variant="outline" onClick={() => setShowAddressForm(true)}>
                    <Plus className="size-4" /> Add new address
                  </Button>
                )}
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Payment method</CardTitle>
              </CardHeader>
              <CardContent>
                <RadioGroup
                  value={paymentMethod}
                  onValueChange={setPaymentMethod}
                  className="space-y-2"
                >
                  {PAYMENT_METHODS.map((method) => (
                    <div key={method} className="flex items-center gap-3 rounded-lg border p-4">
                      <RadioGroupItem value={method} id={`payment-${method}`} />
                      <label htmlFor={`payment-${method}`} className="cursor-pointer text-sm font-medium">
                        {method.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase())}
                      </label>
                    </div>
                  ))}
                </RadioGroup>
              </CardContent>
            </Card>

            <Card>
              <CardHeader>
                <CardTitle>Order notes</CardTitle>
              </CardHeader>
              <CardContent>
                <Textarea
                  value={orderNotes}
                  onChange={(e) => setOrderNotes(e.target.value)}
                  placeholder="Optional delivery instructions"
                  rows={3}
                />
              </CardContent>
            </Card>
          </div>

          <div>
            <Card className="sticky top-24">
              <CardContent className="space-y-4 p-6">
                <h2 className="text-lg font-semibold">Order summary</h2>
                <div className="max-h-64 space-y-2 overflow-y-auto">
                  {items.map((item) => (
                    <div key={item.id} className="flex justify-between text-sm">
                      <span className="text-muted-foreground">
                        {item.productName ?? 'Product'} × {item.quantity}
                      </span>
                      <span className="font-medium">{formatPrice(item.lineTotal)}</span>
                    </div>
                  ))}
                </div>
                <Separator />
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Subtotal</span>
                  <span>{formatPrice(total)}</span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Tax (5%)</span>
                  <span>{formatPrice(tax)}</span>
                </div>
                <div className="flex justify-between text-sm">
                  <span className="text-muted-foreground">Shipping</span>
                  <span>{formatPrice(shipping)}</span>
                </div>
                <Separator />
                <div className="flex justify-between text-lg font-bold">
                  <span>Total</span>
                  <span>{formatPrice(grandTotal)}</span>
                </div>
                <Button
                  className="w-full"
                  size="lg"
                  onClick={handlePlaceOrder}
                  disabled={placeOrderMutation.isPending || !selectedAddressId}
                >
                  {placeOrderMutation.isPending ? 'Placing order…' : 'Place order'}
                </Button>
                {!selectedAddressId && (
                  <p className="text-center text-xs text-muted-foreground">
                    Select a shipping address to continue
                  </p>
                )}
              </CardContent>
            </Card>
          </div>
        </div>
      )}
    </div>
  )
}
