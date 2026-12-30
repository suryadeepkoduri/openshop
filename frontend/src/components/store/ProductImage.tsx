const gradients = [
  'from-rose-200 to-orange-200',
  'from-sky-200 to-indigo-200',
  'from-emerald-200 to-teal-200',
  'from-violet-200 to-fuchsia-200',
  'from-amber-200 to-yellow-200',
  'from-cyan-200 to-blue-200',
]

export function ProductImage({
  productId,
  name,
  imageUrl,
  className = '',
}: {
  productId: number
  name: string
  imageUrl?: string | null
  className?: string
}) {
  const gradient = gradients[productId % gradients.length]
  return (
    <div
      className={`flex items-center justify-center bg-gradient-to-br ${gradient} ${className}`}
    >
      {imageUrl ? (
        <img
          src={imageUrl}
          alt={name}
          className="size-full object-cover"
          loading="lazy"
        />
      ) : (
        <span className="text-4xl font-bold tracking-tight text-white/90 drop-shadow-sm">
          {name.charAt(0).toUpperCase()}
        </span>
      )}
    </div>
  )
}
