import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api, post } from '../api'
import { label, rupees, when } from '../util'
import { ErrorText, Header, Loaded, Status } from '../ui'

export type Shipment = { id: string; courierCode: string; trackingNo: string | null; status: string
  pricePaise: number; createdAt: string; receiverName: string; receiverPhone: string
  receiverEmail: string; receiverAddress: string; fromPin: string; toPin: string; chargeableGrams: number }
export type Page = { items: Shipment[]; page: number; totalPages: number; total: number }

const STATUSES = ['CREATED', 'BOOKED', 'BOOKING_FAILED', 'CANCELLED', 'PICKED_UP', 'IN_TRANSIT',
  'OUT_FOR_DELIVERY', 'DELIVERED', 'DELIVERY_FAILED', 'RETURNED']

export function CancelButton({ id }: { id: string }) {
  const cache = useQueryClient()
  const cancel = useMutation({
    mutationFn: () => post(`/shipments/${id}/cancel`, {}),
    onSettled: () => cache.invalidateQueries(),
  })
  return (
    <>
      <button className="quiet" disabled={cancel.isPending}
        onClick={() => confirm('Cancel this shipment and refund the wallet?') && cancel.mutate()}>Cancel</button>
      <ErrorText error={cancel.error} />
    </>
  )
}

export function ShipmentTable({ items }: { items: Shipment[] }) {
  return (
    <div className="scroll"><table>
      <thead><tr><th>Tracking no.</th><th>Receiver</th><th>Courier</th><th>Status</th><th>Price</th><th>Booked</th><th></th></tr></thead>
      <tbody>{items.map(s => (
        <tr key={s.id}>
          <td><Link to={`/shipments/${s.id}`}>{s.trackingNo ?? 'Pending'}</Link></td>
          <td>{s.receiverName}</td><td>{s.courierCode}</td><td><Status value={s.status} /></td>
          <td>{rupees(s.pricePaise)}</td><td>{when(s.createdAt)}</td>
          <td>{s.status === 'BOOKED' && <CancelButton id={s.id} />}</td>
        </tr>
      ))}</tbody>
    </table></div>
  )
}

export default function Shipments() {
  const [filter, setFilter] = useState({ status: '', courier: '', from: '', to: '' })
  const [page, setPage] = useState(0)
  const params = new URLSearchParams({ page: String(page), size: '20' })
  Object.entries(filter).forEach(([k, v]) => v && params.set(k, v))
  const q = useQuery({ queryKey: ['shipments', params.toString()],
    queryFn: () => api<Page>(`/shipments?${params}`), placeholderData: keepPreviousData })
  const set = (k: string, v: string) => { setFilter({ ...filter, [k]: v }); setPage(0) }
  return (
    <>
      <Header title="Shipments" />
      <div className="filters">
        <label>Status <select value={filter.status} onChange={e => set('status', e.target.value)}>
          <option value="">All</option>{STATUSES.map(s => <option key={s} value={s}>{label(s)}</option>)}
        </select></label>
        <label>Courier <select value={filter.courier} onChange={e => set('courier', e.target.value)}>
          <option value="">All</option><option>ALPHA</option><option>BRAVO</option><option>CHARLIE</option>
        </select></label>
        <label>From <input type="date" value={filter.from} onChange={e => set('from', e.target.value)} /></label>
        <label>To <input type="date" value={filter.to} onChange={e => set('to', e.target.value)} /></label>
      </div>
      <Loaded q={q} empty={p => p.items.length === 0} emptyText="No shipments match these filters.">
        {p => <>
          <ShipmentTable items={p.items} />
          <p className="pager">
            <button className="quiet" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>{' '}
            Page {p.page + 1} of {p.totalPages}{' '}
            <button className="quiet" disabled={page + 1 >= p.totalPages} onClick={() => setPage(page + 1)}>Next</button>
          </p>
        </>}
      </Loaded>
    </>
  )
}
