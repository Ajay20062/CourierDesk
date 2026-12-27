import { useQuery } from '@tanstack/react-query'
import { api } from '../api'
import { rupees, when } from '../util'
import { Loaded, Header } from '../ui'

type Data = { balancePaise: number; ledger: { type: string; amountPaise: number; note: string; createdAt: string }[] }

export default function Wallet() {
  const q = useQuery({ queryKey: ['wallet'], queryFn: () => api<Data>('/wallet') })
  return (
    <>
      <Header title="Wallet" />
      <Loaded q={q}>{w => (
        <>
          <p className="big">{rupees(w.balancePaise)}</p>
          {w.ledger.length === 0 ? <p className="empty">No transactions. Ask an Admin to top up your wallet.</p> : (
            <div className="scroll"><table>
              <thead><tr><th>When</th><th>Type</th><th>Amount</th><th>Note</th></tr></thead>
              <tbody>{w.ledger.map((l, i) => (
                <tr key={i}><td>{when(l.createdAt)}</td><td>{l.type}</td><td>{rupees(l.amountPaise)}</td><td>{l.note}</td></tr>
              ))}</tbody>
            </table></div>
          )}
        </>
      )}</Loaded>
    </>
  )
}
