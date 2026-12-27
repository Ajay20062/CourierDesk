export const rupees = (paise: number) =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(paise / 100)

export const when = (iso: string) => new Date(iso).toLocaleString('en-IN')

export const label = (status: string) =>
  status.charAt(0) + status.slice(1).toLowerCase().replaceAll('_', ' ')

export type Result = { courierCode: string; courierName: string; available: boolean
  quote: { id: string; pricePaise: number; deliveryDays: number; expiresAt: string } | null }

/** Available couriers first, then by price or days. */
export function sortQuotes(list: Result[], by: 'price' | 'days'): Result[] {
  const value = (r: Result) => !r.quote ? Infinity : by === 'price' ? r.quote.pricePaise : r.quote.deliveryDays
  return [...list].sort((a, b) => (value(a) === value(b) ? 0 : value(a) < value(b) ? -1 : 1))
}
