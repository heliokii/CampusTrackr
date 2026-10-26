import { Backpack, BookOpen, Calculator, CircleHelp, CupSoda, Glasses, IdCard, KeyRound, Laptop, Package, Shirt, Wallet } from 'lucide-react'

const ICONS = {
  'ids-cards': IdCard,
  electronics: Laptop,
  keys: KeyRound,
  bags: Backpack,
  wallets: Wallet,
  bottles: CupSoda,
  'school-supplies': Calculator,
  'books-notes': BookOpen,
  clothing: Shirt,
  accessories: Glasses,
  personal: Package,
  other: CircleHelp,
}

// First photo of the item, or a quiet placeholder with the category icon.
export function ItemPhoto({ item, large = false, className = '' }) {
  const src = item.photos[0]
  if (src) {
    return (
      <img
        src={src}
        alt={item.name}
        width={800}
        height={600}
        loading={large ? 'eager' : 'lazy'}
        className={`photo-outline aspect-[4/3] w-full bg-tint-2 object-cover ${className}`}
      />
    )
  }
  const Icon = ICONS[item.categoryId] ?? CircleHelp
  return (
    <div className={`grid aspect-[2/1] w-full place-items-center bg-tint-2 text-muted ${className}`} aria-hidden="true">
      <div className="flex flex-col items-center gap-2">
        <Icon size={large ? 56 : 36} strokeWidth={1.5} />
        <span className="stamp">No photo yet</span>
      </div>
    </div>
  )
}
