import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { api } from '../api'
import { rupees, when } from '../util'
import { Header, Loaded, Status } from '../ui'
import { CancelButton, type Shipment } from './Shipments'
import { Timeline } from './Track'

export default function ShipmentDetails() {
  const { id } = useParams()
  const q = useQuery({ queryKey: ['shipment', id], queryFn: () => api<Shipment>(`/shipments/${id}`),
    refetchInterval: 10000 })
  return (
    <Loaded q={q}>{s => (
      <>
        <Header title={s.trackingNo ?? 'Waiting for courier'}><Status value={s.status} /></Header>
        <div className="route"><span>{s.fromPin}<small>Pickup</small></span><i /><span>{s.toPin}<small>Delivery</small></span></div>
        <div className="split">
          <div className="card">
            <h3>Receiver</h3>
            <p>{s.receiverName}<br />{s.receiverPhone}<br />{s.receiverEmail}<br />{s.receiverAddress}</p>
          </div>
          <div className="card">
            <h3>Booking</h3>
            <p>{s.courierCode}<br />{rupees(s.pricePaise)}<br />{s.chargeableGrams / 1000} kg<br />{when(s.createdAt)}</p>
            {s.status === 'BOOKED' && <CancelButton id={s.id} />}
          </div>
        </div>
        {s.trackingNo && <>
          <h2>Status timeline</h2>
          <Timeline trackingNo={s.trackingNo} />
          <p><Link to={`/track/${s.trackingNo}`}>Public tracking page</Link></p>
        </>}
      </>
    )}</Loaded>
  )
}
