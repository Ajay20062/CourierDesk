import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, post } from '../api'
import { rupees } from '../util'
import { ErrorText, Field, Loaded, Header } from '../ui'

type Seller = { id: string; name: string; email: string }
type Courier = { code: string; name: string; enabled: boolean }

export default function Admin() {
  const cache = useQueryClient()
  const sellers = useQuery({ queryKey: ['sellers'], queryFn: () => api<Seller[]>('/admin/sellers') })
  const couriers = useQuery({ queryKey: ['couriers'], queryFn: () => api<Courier[]>('/admin/couriers') })
  const [sellerId, setSellerId] = useState('')
  const [amount, setAmount] = useState('')
  const [note, setNote] = useState('')
  const topup = useMutation({
    mutationFn: () => post<{ balancePaise: number }>(`/admin/wallets/${sellerId}/topup`,
      { amountPaise: Math.round(Number(amount) * 100), note }),
    onSuccess: () => { setAmount(''); setNote('') },
  })
  const toggle = useMutation({
    mutationFn: (c: Courier) => api(`/admin/couriers/${c.code}`,
      { method: 'PATCH', body: JSON.stringify({ enabled: !c.enabled }) }),
    onSettled: () => cache.invalidateQueries({ queryKey: ['couriers'] }),
  })
  return (
    <>
      <Header title="Admin" />
      <h2>Top up a wallet</h2>
      <Loaded q={sellers} empty={s => s.length === 0} emptyText="No sellers have signed up.">
        {list => (
          <form className="card narrow" onSubmit={e => { e.preventDefault(); topup.mutate() }}>
            <label className="field">Seller
              <select required value={sellerId} onChange={e => { setSellerId(e.target.value); topup.reset() }}>
                <option value="">Choose…</option>
                {list.map(s => <option key={s.id} value={s.id}>{s.name} ({s.email})</option>)}
              </select></label>
            <Field label="Amount (₹)" type="number" min={1} step="0.01" required value={amount}
              onChange={e => setAmount(e.target.value)} />
            <Field label="Note" required value={note} onChange={e => setNote(e.target.value)} />
            <button disabled={topup.isPending}>Add money</button>
            <ErrorText error={topup.error} />
            {topup.data && <p role="status">New balance: {rupees(topup.data.balancePaise)}</p>}
          </form>
        )}
      </Loaded>
      <h2>Couriers</h2>
      <Loaded q={couriers} empty={c => c.length === 0}>
        {list => <div className="cards">{list.map(c => (
          <label className="card" key={c.code}>
            <input type="checkbox" checked={c.enabled} disabled={toggle.isPending}
              onChange={() => toggle.mutate(c)} /> {c.name}
          </label>
        ))}</div>}
      </Loaded>
      <ErrorText error={toggle.error} />
    </>
  )
}
