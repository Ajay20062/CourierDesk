import { useQuery } from '@tanstack/react-query'
import { api } from '../api'
import { label, rupees } from '../util'
import { Header, Loaded } from '../ui'
import { Link } from 'react-router'
import { ShipmentTable, type Page } from './Shipments'

export default function Dashboard() {
  const wallet = useQuery({ queryKey: ['wallet'], queryFn: () => api<{ balancePaise: number }>('/wallet') })
  const summary = useQuery({ queryKey: ['summary'], queryFn: () => api<Record<string, number>>('/shipments/summary') })
  const recent = useQuery({ queryKey: ['shipments', 'recent'], queryFn: () => api<Page>('/shipments?size=10') })
  return (
    <>
      <Header title="Dashboard"><Link className="button" to="/compare">Book a parcel</Link></Header>
      <Loaded q={wallet}>{w => (
        <div className="balance">
          <span>Wallet balance</span>
          <strong>{rupees(w.balancePaise)}</strong>
          <Link to="/wallet">View transactions</Link>
        </div>
      )}</Loaded>
      <h2>Shipments by status</h2>
      <Loaded q={summary} empty={s => Object.keys(s).length === 0} emptyText="No shipments yet.">
        {s => <dl className="counts">{Object.entries(s).map(([k, v]) =>
          <div key={k}><dt>{label(k)}</dt><dd>{v}</dd></div>)}</dl>}
      </Loaded>
      <h2>Last 10 shipments</h2>
      <Loaded q={recent} empty={p => p.items.length === 0} emptyText="Book your first shipment.">
        {p => <ShipmentTable items={p.items} />}
      </Loaded>
    </>
  )
}
