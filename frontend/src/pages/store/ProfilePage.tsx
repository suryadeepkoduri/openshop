import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { MapPin, Pencil, Plus, Trash2 } from 'lucide-react'
import {
  addAddress,
  deleteAddress,
  fetchAddresses,
  updateAddress,
  updateProfile,
} from '@/services/api'
import { useAuth } from '@/lib/auth'
import { getErrorMessage } from '@/lib/api'
import type { Address } from '@/types'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Skeleton } from '@/components/ui/skeleton'

interface AddressForm {
  addressLine: string
  city: string
  state: string
  country: string
  pincode: string
}

const emptyForm: AddressForm = {
  addressLine: '',
  city: '',
  state: '',
  country: '',
  pincode: '',
}

export function ProfilePage() {
  const { user, refreshProfile } = useAuth()
  const queryClient = useQueryClient()

  const [profileForm, setProfileForm] = useState({
    username: user?.username ?? '',
    email: user?.email ?? '',
  })

  useEffect(() => {
    if (user) {
      setProfileForm({
        username: user.username ?? '',
        email: user.email ?? '',
      })
    }
  }, [user])

  const [addressDialogOpen, setAddressDialogOpen] = useState(false)
  const [editingAddress, setEditingAddress] = useState<Address | null>(null)
  const [addressForm, setAddressForm] = useState<AddressForm>(emptyForm)

  const addressesQuery = useQuery({
    queryKey: ['addresses'],
    queryFn: fetchAddresses,
  })

  const profileMutation = useMutation({
    mutationFn: () =>
      updateProfile({
        username: profileForm.username,
      }),
    onSuccess: async () => {
      await refreshProfile()
      toast.success('Profile updated')
    },
    onError: (error: Error) => toast.error(getErrorMessage(error)),
  })

  const saveAddressMutation = useMutation({
    mutationFn: (form: AddressForm) =>
      editingAddress
        ? updateAddress(editingAddress.id, form)
        : addAddress(form),
    onSuccess: () => {
      setAddressDialogOpen(false)
      setEditingAddress(null)
      setAddressForm(emptyForm)
      queryClient.invalidateQueries({ queryKey: ['addresses'] })
      toast.success(editingAddress ? 'Address updated' : 'Address added')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const deleteAddressMutation = useMutation({
    mutationFn: (addressId: number) => deleteAddress(addressId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['addresses'] })
      toast.success('Address deleted')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const openAddAddress = () => {
    setEditingAddress(null)
    setAddressForm(emptyForm)
    setAddressDialogOpen(true)
  }

  const openEditAddress = (address: Address) => {
    setEditingAddress(address)
    setAddressForm({
      addressLine: address.addressLine,
      city: address.city,
      state: address.state,
      country: address.country,
      pincode: address.pincode,
    })
    setAddressDialogOpen(true)
  }

  if (addressesQuery.isLoading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
        <Skeleton className="h-96 rounded-xl" />
      </div>
    )
  }

  const addresses = addressesQuery.data ?? []

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
      <h1 className="mb-6 text-3xl font-bold tracking-tight">My profile</h1>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Account details</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="username">Username</Label>
              <Input
                id="username"
                value={profileForm.username}
                onChange={(e) =>
                  setProfileForm({ ...profileForm, username: e.target.value })
                }
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="email">Email</Label>
              <Input
                id="email"
                type="email"
                value={profileForm.email}
                disabled
              />
              <p className="text-xs text-muted-foreground">
                Email is used for sign-in and cannot be changed.
              </p>
            </div>
            <Button
              onClick={() => profileMutation.mutate()}
              disabled={profileMutation.isPending}
            >
              Save changes
            </Button>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle className="flex items-center gap-2">
              <MapPin className="size-5 text-primary" /> Addresses
            </CardTitle>
            <Button variant="outline" size="sm" onClick={openAddAddress}>
              <Plus className="size-4" /> Add
            </Button>
          </CardHeader>
          <CardContent className="space-y-3">
            {addresses.length === 0 ? (
              <p className="py-8 text-center text-sm text-muted-foreground">
                No saved addresses. Add one for faster checkout.
              </p>
            ) : (
              addresses.map((address) => (
                <div
                  key={address.id}
                  className="flex items-start justify-between gap-4 rounded-lg border p-4"
                >
                  <div>
                    <p className="font-medium">{address.addressLine}</p>
                    <p className="text-sm text-muted-foreground">
                      {address.city}, {address.state} {address.pincode} ·{' '}
                      {address.country}
                    </p>
                  </div>
                  <div className="flex gap-1">
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label="Edit address"
                      onClick={() => openEditAddress(address)}
                    >
                      <Pencil className="size-4" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label="Delete address"
                      className="text-destructive hover:text-destructive"
                      disabled={deleteAddressMutation.isPending}
                      onClick={() => deleteAddressMutation.mutate(address.id)}
                    >
                      <Trash2 className="size-4" />
                    </Button>
                  </div>
                </div>
              ))
            )}
            <div className="pt-2">
              <Button asChild variant="link" className="px-0">
                <Link to="/orders">View my orders →</Link>
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>

      <Dialog open={addressDialogOpen} onOpenChange={setAddressDialogOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editingAddress ? 'Edit address' : 'Add new address'}
            </DialogTitle>
            <DialogDescription>
              This address will be used for shipping your orders.
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <Label htmlFor="d-addressLine">Address line</Label>
              <Input
                id="d-addressLine"
                value={addressForm.addressLine}
                onChange={(e) =>
                  setAddressForm({ ...addressForm, addressLine: e.target.value })
                }
              />
            </div>
            <div>
              <Label htmlFor="d-city">City</Label>
              <Input
                id="d-city"
                value={addressForm.city}
                onChange={(e) =>
                  setAddressForm({ ...addressForm, city: e.target.value })
                }
              />
            </div>
            <div>
              <Label htmlFor="d-state">State</Label>
              <Input
                id="d-state"
                value={addressForm.state}
                onChange={(e) =>
                  setAddressForm({ ...addressForm, state: e.target.value })
                }
              />
            </div>
            <div>
              <Label htmlFor="d-country">Country</Label>
              <Input
                id="d-country"
                value={addressForm.country}
                onChange={(e) =>
                  setAddressForm({ ...addressForm, country: e.target.value })
                }
              />
            </div>
            <div>
              <Label htmlFor="d-pincode">Pincode / ZIP</Label>
              <Input
                id="d-pincode"
                value={addressForm.pincode}
                onChange={(e) =>
                  setAddressForm({ ...addressForm, pincode: e.target.value })
                }
              />
            </div>
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setAddressDialogOpen(false)}
            >
              Cancel
            </Button>
            <Button
              onClick={() => saveAddressMutation.mutate(addressForm)}
              disabled={saveAddressMutation.isPending}
            >
              Save
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}