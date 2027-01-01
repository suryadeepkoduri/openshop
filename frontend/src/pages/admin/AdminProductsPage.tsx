import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import {
  createProduct,
  deleteProduct,
  fetchAllAdminProducts,
  fetchCategories,
  updateProduct,
} from '@/services/api'
import { getErrorMessage } from '@/lib/api'
import { formatPrice } from '@/lib/format'
import type { Product, VariantRequest } from '@/types'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent } from '@/components/ui/card'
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
import { Textarea } from '@/components/ui/textarea'

interface ProductForm {
  name: string
  description: string
  categoryId: string
  enabled: boolean
  imageUrls: string
  variants: VariantRequest[]
}

const emptyVariant: VariantRequest = { name: '', price: 0, stockQuantity: 0 }

const emptyForm: ProductForm = {
  name: '',
  description: '',
  categoryId: '',
  enabled: true,
  imageUrls: '',
  variants: [{ ...emptyVariant }],
}

export function AdminProductsPage() {
  const queryClient = useQueryClient()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editing, setEditing] = useState<Product | null>(null)
  const [form, setForm] = useState<ProductForm>(emptyForm)

  const productsQuery = useQuery({
    queryKey: ['admin', 'all-products'],
    queryFn: fetchAllAdminProducts,
  })
  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => fetchCategories(0, 100),
  })

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ['admin', 'all-products'] })
    queryClient.invalidateQueries({ queryKey: ['all-products'] })
  }

  const imageUrls = () =>
    form.imageUrls
      .split('\n')
      .map((url) => url.trim())
      .filter(Boolean)

  const saveMutation = useMutation({
    mutationFn: () =>
      editing
        ? updateProduct(editing.id, {
            name: form.name,
            description: form.description,
            categoryId: form.categoryId ? Number(form.categoryId) : undefined,
            enabled: form.enabled,
            imageUrls: imageUrls(),
            variants: form.variants,
          })
        : createProduct({
            name: form.name,
            description: form.description,
            categoryId: form.categoryId ? Number(form.categoryId) : undefined,
            enabled: form.enabled,
            imageUrls: imageUrls(),
            variants: form.variants,
          }),
    onSuccess: () => {
      invalidate()
      setDialogOpen(false)
      setEditing(null)
      setForm(emptyForm)
      toast.success(editing ? 'Product updated' : 'Product created')
    },
    onError: (error: Error) => toast.error(getErrorMessage(error)),
  })

  const deleteMutation = useMutation({
    mutationFn: (productId: number) => deleteProduct(productId),
    onSuccess: () => {
      invalidate()
      toast.success('Product deleted')
    },
    onError: (error) => toast.error(getErrorMessage(error)),
  })

  const openCreate = () => {
    setEditing(null)
    setForm(emptyForm)
    setDialogOpen(true)
  }

  const openEdit = (product: Product) => {
    setEditing(product)
    setForm({
      name: product.name,
      description: product.description ?? '',
      categoryId: product.categoryId != null ? String(product.categoryId) : '',
      enabled: product.enabled,
      imageUrls: (product.imageUrls ?? []).join('\n'),
      variants:
        product.variants?.map((v) => ({
          id: v.id,
          name: v.name,
          price: Number(v.price),
          stockQuantity: v.stockQuantity,
        })) ?? [{ ...emptyVariant }],
    })
    setDialogOpen(true)
  }

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.name.trim()) {
      toast.error('Product name is required')
      return
    }
    if (!form.categoryId) {
      toast.error('Please select a category')
      return
    }
    if (
      form.variants.some(
        (v) => !v.name.trim() || v.price < 0 || v.stockQuantity < 0,
      )
    ) {
      toast.error('Each variant needs a name and valid price/stock')
      return
    }
    saveMutation.mutate()
  }

  const setVariant = (index: number, patch: Partial<VariantRequest>) => {
    setForm({
      ...form,
      variants: form.variants.map((v, i) => (i === index ? { ...v, ...patch } : v)),
    })
  }

  if (productsQuery.isLoading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-12 w-64" />
        <Skeleton className="h-96" />
      </div>
    )
  }

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">Products</h1>
          <p className="mt-1 text-sm text-muted-foreground">
            {productsQuery.data?.length ?? 0} products in the catalog.
          </p>
        </div>
        <Button onClick={openCreate}>
          <Plus className="size-4" /> Add product
        </Button>
      </div>

      <Card>
        <CardContent className="p-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>ID</TableHead>
                <TableHead>Name</TableHead>
                <TableHead>Category</TableHead>
                <TableHead>Variants</TableHead>
                <TableHead>From</TableHead>
                <TableHead>Status</TableHead>
                <TableHead className="text-right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {(productsQuery.data ?? []).map((product) => {
                const lowest = product.variants?.length
                  ? Math.min(...product.variants.map((v) => Number(v.price)))
                  : 0
                return (
                  <TableRow
                    key={product.id}
                    className={product.enabled ? '' : 'opacity-60'}
                  >
                    <TableCell className="font-mono text-xs">{product.id}</TableCell>
                    <TableCell className="font-medium">{product.name}</TableCell>
                    <TableCell>{product.categoryName}</TableCell>
                    <TableCell>{product.variants?.length ?? 0}</TableCell>
                    <TableCell>
                      {product.variants?.length ? formatPrice(lowest) : '—'}
                    </TableCell>
                    <TableCell>
                      {product.enabled ? (
                        <Badge variant="secondary">Visible</Badge>
                      ) : (
                        <Badge variant="outline">Hidden</Badge>
                      )}
                    </TableCell>
                    <TableCell>
                      <div className="flex justify-end gap-1">
                        <Button
                          variant="ghost"
                          size="icon"
                          aria-label={`Edit ${product.name}`}
                          onClick={() => openEdit(product)}
                        >
                          <Pencil className="size-4" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="icon"
                          aria-label={`Delete ${product.name}`}
                          className="text-destructive hover:text-destructive"
                          disabled={deleteMutation.isPending}
                          onClick={() => deleteMutation.mutate(product.id)}
                        >
                          <Trash2 className="size-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
          {productsQuery.data?.length === 0 && (
            <p className="py-12 text-center text-sm text-muted-foreground">
              No products yet. Create your first one.
            </p>
          )}
        </CardContent>
      </Card>

      <Dialog open={dialogOpen} onOpenChange={setDialogOpen}>
        <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editing ? 'Edit product' : 'Add product'}</DialogTitle>
            <DialogDescription>
              Products need at least one variant with a price and stock quantity.
            </DialogDescription>
          </DialogHeader>
          <form onSubmit={handleSave} className="space-y-5">
            <div className="grid gap-4">
              <div className="space-y-2">
                <Label htmlFor="p-name">Name</Label>
                <Input
                  id="p-name"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  placeholder="Wireless Headphones"
                />
              </div>
              <div className="space-y-2">
                <Label htmlFor="p-description">Description</Label>
                <Textarea
                  id="p-description"
                  value={form.description}
                  onChange={(e) =>
                    setForm({ ...form, description: e.target.value })
                  }
                  placeholder="Describe the product…"
                  rows={3}
                />
              </div>
              <div className="flex items-center gap-2">
                <input
                  id="p-enabled"
                  type="checkbox"
                  className="size-4 rounded border-input"
                  checked={form.enabled}
                  onChange={(e) =>
                    setForm({ ...form, enabled: e.target.checked })
                  }
                />
                <Label htmlFor="p-enabled">Visible in store</Label>
              </div>
              <div className="space-y-2">
                <Label htmlFor="p-imageUrls">Image URLs</Label>
                <Textarea
                  id="p-imageUrls"
                  value={form.imageUrls}
                  onChange={(e) =>
                    setForm({ ...form, imageUrls: e.target.value })
                  }
                  placeholder="https://example.com/image-1.jpg&#10;https://example.com/image-2.jpg"
                  rows={3}
                />
                <p className="text-xs text-muted-foreground">
                  One image URL per line (up to 10). Leave empty for a
                  placeholder image.
                </p>
              </div>
              <div className="space-y-2">
                <Label>Category</Label>
                <Select
                  value={form.categoryId}
                  onValueChange={(value) =>
                    setForm({ ...form, categoryId: value })
                  }
                >
                  <SelectTrigger>
                    <SelectValue placeholder="Select a category" />
                  </SelectTrigger>
                  <SelectContent>
                    {(categoriesQuery.data?.content ?? []).map((category) => (
                      <SelectItem key={category.id} value={String(category.id)}>
                        {category.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            </div>

            <div className="space-y-3">
              <div className="flex items-center justify-between">
                <Label>Variants</Label>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    setForm({
                      ...form,
                      variants: [
                        ...form.variants,
                        { ...emptyVariant },
                      ],
                    })
                  }
                >
                  <Plus className="size-4" /> Add variant
                </Button>
              </div>
              {form.variants.map((variant, index) => (
                <div
                  key={index}
                  className="grid gap-3 rounded-lg border p-3 sm:grid-cols-[1fr_1fr_1fr_auto]"
                >
                  <Input
                    placeholder="Name (e.g. 32GB)"
                    value={variant.name}
                    onChange={(e) =>
                      setVariant(index, { name: e.target.value })
                    }
                  />
                  <Input
                    type="number"
                    min={0}
                    step="0.01"
                    placeholder="Price"
                    value={variant.price || ''}
                    onChange={(e) =>
                      setVariant(index, { price: Number(e.target.value) })
                    }
                  />
                  <Input
                    type="number"
                    min={0}
                    placeholder="Stock"
                    value={variant.stockQuantity || ''}
                    onChange={(e) =>
                      setVariant(index, { stockQuantity: Number(e.target.value) })
                    }
                  />
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    className="text-destructive hover:text-destructive"
                    disabled={form.variants.length === 1}
                    onClick={() =>
                      setForm({
                        ...form,
                        variants: form.variants.filter(
                          (_, i) => i !== index,
                        ),
                      })
                    }
                  >
                    <Trash2 className="size-4" />
                  </Button>
                </div>
              ))}
            </div>

            <DialogFooter>
              <Button
                type="button"
                variant="outline"
                onClick={() => setDialogOpen(false)}
              >
                Cancel
              </Button>
              <Button type="submit" disabled={saveMutation.isPending}>
                {saveMutation.isPending
                  ? 'Saving…'
                  : editing
                    ? 'Save changes'
                    : 'Create product'}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  )
}