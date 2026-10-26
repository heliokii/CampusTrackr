// Item categories. Shared by the app and scripts/gen-seed.mjs (which writes them to the database).
export const CATEGORIES = [
  { id: 'ids-cards', label: 'IDs and cards' },
  { id: 'electronics', label: 'Electronics' },
  { id: 'keys', label: 'Keys' },
  { id: 'bags', label: 'Bags' },
  { id: 'wallets', label: 'Wallets and purses' },
  { id: 'bottles', label: 'Bottles and containers' },
  { id: 'school-supplies', label: 'School supplies' },
  { id: 'books-notes', label: 'Books and notes' },
  { id: 'clothing', label: 'Clothing' },
  { id: 'accessories', label: 'Accessories' },
  { id: 'personal', label: 'Personal items' },
  { id: 'other', label: 'Other' },
]

export const categoryLabel = (id) => CATEGORIES.find((c) => c.id === id)?.label ?? 'Other'
