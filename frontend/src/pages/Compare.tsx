import { useState, type FormEvent } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { api, ApiError, post } from '../api'
import { rupees, sortQuotes, type Result } from '../util'
import { ErrorText, Field, Header } from '../ui'

type Pin = { pin: string; city?: string; state?: string; warning?: string }
type Reply = { from: Pin; to: Pin; chargeableGrams: number; quotes: Result[] }

const PARCEL = [['fromPin', 'Pickup PIN'], ['toPin', 'Delivery PIN'], ['weightKg', 'Weight (kg)'],
  ['lengthCm', 'Length (cm)'], ['widthCm', 'Width (cm)'], ['heightCm', 'Height (cm)']] as const

function PinLookup({ pin }: { pin: string }) {
  const [found, setFound] = useState<Pin | null>(null)
  const [error, setError] = useState('')
  const [looked, setLooked] = useState('')
  if (pin.length === 6 && pin !== looked) {
    setLooked(pin); setFound(null); setError('')
    api<Pin>(`/pincodes/${pin}`).then(setFound, e => setError(e.message))
  }
  if (pin.length !== 6) return null
  if (error) return <small className="error">{error}</small>
  return <small>{found ? found.warning ?? `${found.city}, ${found.state}` : 'Checking…'}</small>
}

export default function Compare() {
  const [parcel, setParcel] = useState<Record<string, string>>({})
  const [sort, setSort] = useState<'price' | 'days'>('price')
  const [chosen, setChosen] = useState<Result | null>(null)
  const compare = useMutation({
    mutationFn: () => post<Reply>('/quotes', parcel),
    onMutate: () => setChosen(null),
  })
  const onSubmit = (e: FormEvent) => { e.preventDefault(); compare.mutate() }
  const priced = compare.data?.quotes.flatMap(r => r.quote ? [r.quote] : []) ?? []
  const cheapest = Math.min(...priced.map(q => q.pricePaise))
  const fastest = Math.min(...priced.map(q => q.deliveryDays))
  return (
    <>
      <Header title="Compare and book" />
      <form className="card grid" onSubmit={onSubmit}>
        {PARCEL.map(([key, text]) => (
          <div key={key}>
            <Field label={text} required value={parcel[key] ?? ''}
              {...(key.endsWith('Pin') ? { pattern: '[1-9][0-9]{5}', inputMode: 'numeric' as const, maxLength: 6 }
                                       : { type: 'number', min: 0.01, step: 'any' })}
              onChange={e => { setParcel({ ...parcel, [key]: e.target.value }); compare.reset(); setChosen(null) }} />
            {key.endsWith('Pin') && <PinLookup pin={parcel[key] ?? ''} />}
          </div>
        ))}
        <button disabled={compare.isPending}>{compare.isPending ? 'Asking couriers…' : 'Compare prices'}</button>
      </form>
      <ErrorText error={compare.error} />
      {compare.data && (
        <>
          <p>Chargeable weight: {compare.data.chargeableGrams / 1000} kg. Quotes are valid for 15 minutes.</p>
          <label>Sort by <select value={sort} onChange={e => setSort(e.target.value as 'price' | 'days')}>
            <option value="price">Price</option><option value="days">Delivery days</option>
          </select></label>
          {compare.data.quotes.length === 0 && <p className="empty">No courier is switched on.</p>}
          <div className="quotes">
            {sortQuotes(compare.data.quotes, sort).map(r => (
              <div className={`quote${chosen?.courierCode === r.courierCode ? ' chosen' : ''}`} key={r.courierCode}>
                <div>
                  <h3>{r.courierName}</h3>
                  {r.quote && <p>{r.quote.deliveryDays} days
                    {r.quote.pricePaise === cheapest && <span className="badge delivered">Cheapest</span>}
                    {r.quote.deliveryDays === fastest && <span className="badge in_transit">Fastest</span>}</p>}
                </div>
                {r.quote ? <>
                  <strong>{rupees(r.quote.pricePaise)}</strong>
                  <button onClick={() => setChosen(r)}>Choose</button>
                </> : <span className="empty">Not available</span>}
              </div>
            ))}
          </div>
        </>
      )}
      {chosen?.quote && <BookingForm key={chosen.quote.id} result={chosen} />}
    </>
  )
}

function BookingForm({ result }: { result: Result }) {
  const [receiver, setReceiver] = useState({ name: '', phone: '', email: '', address: '' })
  // one key per chosen quote, so a double click or retry books once
  const [key] = useState(() => crypto.randomUUID())
  const go = useNavigate()
  const cache = useQueryClient()
  const book = useMutation({
    mutationFn: () => post<{ id: string }>('/shipments', { quoteId: result.quote!.id, receiver },
      { 'Idempotency-Key': key }),
    onSuccess: s => { cache.invalidateQueries(); go(`/shipments/${s.id}`) },
  })
  const fields = book.error instanceof ApiError ? book.error.fields : {}
  return (
    <form className="card" onSubmit={e => { e.preventDefault(); book.mutate() }}>
      <h2>Book with {result.courierName} for {rupees(result.quote!.pricePaise)}</h2>
      {(['name', 'phone', 'email', 'address'] as const).map(k => (
        <Field key={k} label={`Receiver ${k}`} required value={receiver[k]} error={fields[`receiver.${k}`]}
          type={k === 'email' ? 'email' : 'text'} pattern={k === 'phone' ? '[0-9]{10}' : undefined}
          onChange={e => setReceiver({ ...receiver, [k]: e.target.value })} />
      ))}
      <ErrorText error={book.error} />
      <button disabled={book.isPending}>{book.isPending ? 'Booking…' : 'Confirm booking'}</button>
    </form>
  )
}
