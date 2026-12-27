import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router'
import { api } from '../api'
import { label, when } from '../util'
import { Loaded } from '../ui'

type History = { status: string; events: { status: string; time: string; city: string }[] }

export function Timeline({ trackingNo }: { trackingNo: string }) {
  const q = useQuery({ queryKey: ['tracking', trackingNo],
    queryFn: () => api<History>(`/tracking/${encodeURIComponent(trackingNo)}`), refetchInterval: 10000 })
  return (
    <Loaded q={q} empty={h => h.events.length === 0} emptyText="No updates yet.">
      {h => <ol className="timeline">{h.events.map(e =>
        <li key={e.status + e.time}><b>{label(e.status)}</b><br />{e.city} · {when(e.time)}</li>)}</ol>}
    </Loaded>
  )
}

export default function Track() {
  const { trackingNo } = useParams()
  const [input, setInput] = useState(trackingNo ?? '')
  const go = useNavigate()
  return (
    <div className="narrow">
      <h1>Track a parcel</h1>
      <form onSubmit={e => { e.preventDefault(); go(`/track/${input.trim()}`) }}>
        <label className="field">Tracking number
          <input required value={input} onChange={e => setInput(e.target.value)} /></label>
        <button>Track</button>
      </form>
      {trackingNo && <Timeline trackingNo={trackingNo} />}
    </div>
  )
}
