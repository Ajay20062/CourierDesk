import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, token } from '../api'
import { ErrorText, Loaded, Header } from '../ui'

type Job = { id: string; total: number; booked: number; failed: number; status: string }

const SAMPLE = 'courier,from_pin,to_pin,weight_kg,length_cm,width_cm,height_cm,receiver_name,receiver_phone,receiver_email,receiver_address\n'
  + 'ALPHA,600001,500001,1.2,20,15,10,Asha Kumar,9876543210,asha@example.com,"12 Lake Road, Hyderabad"\n'

function download(name: string, text: string) {
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([text], { type: 'text/csv' }))
  a.download = name
  a.click()
  URL.revokeObjectURL(a.href)
}

export default function Bulk() {
  const [jobId, setJobId] = useState<string | null>(null)
  const upload = useMutation({
    mutationFn: (file: File) => {
      const body = new FormData()
      body.append('file', file)
      return api<{ id: string }>('/bulk-jobs', { method: 'POST', body })
    },
    onSuccess: r => setJobId(r.id),
  })
  const job = useQuery({ queryKey: ['job', jobId], enabled: !!jobId,
    queryFn: () => api<Job>(`/bulk-jobs/${jobId}`),
    refetchInterval: q => q.state.data?.status === 'DONE' ? false : 2000 })
  const failedRows = async () => {
    const res = await fetch(`/api/v1/bulk-jobs/${jobId}/errors`, { headers: { Authorization: `Bearer ${token.get()}` } })
    if (res.ok) download('failed-rows.csv', await res.text())
    else alert('Download failed. Try again.')
  }
  return (
    <>
      <Header title="Bulk upload" />
      <p><button className="quiet" onClick={() => download('sample.csv', SAMPLE)}>Download sample CSV</button></p>
      <label className="field">CSV file (up to 500 rows)
        <input type="file" accept=".csv" disabled={upload.isPending}
          onChange={e => { const f = e.target.files?.[0]; if (f) upload.mutate(f); e.target.value = '' }} /></label>
      <ErrorText error={upload.error} />
      {!jobId ? <p className="empty">No upload yet.</p> : (
        <Loaded q={job}>{j => (
          <div className="card">
            <progress max={j.total} value={j.booked + j.failed} />
            <p>Total {j.total} · Booked {j.booked} · Failed {j.failed} · {j.status}</p>
            {j.failed > 0 && <button onClick={failedRows}>Download failed rows</button>}
          </div>
        )}</Loaded>
      )}
    </>
  )
}
