import { Navigate, NavLink, Route, Routes, useNavigate } from 'react-router'
import { useQueryClient } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { claims, token } from './api'
import Auth from './pages/Auth'
import Dashboard from './pages/Dashboard'
import Compare from './pages/Compare'
import Shipments from './pages/Shipments'
import ShipmentDetails from './pages/ShipmentDetails'
import Bulk from './pages/Bulk'
import Wallet from './pages/Wallet'
import Admin from './pages/Admin'
import Track from './pages/Track'

function Private({ role, children }: { role: 'SELLER' | 'ADMIN'; children: ReactNode }) {
  const me = claims()
  if (!me) return <Navigate to="/login" replace />
  if (me.role !== role) return <Navigate to={me.role === 'ADMIN' ? '/admin' : '/'} replace />
  return (
    <div className="shell">
      <Nav role={role} name={me.name} />
      <main>{children}</main>
    </div>
  )
}

function Nav({ role, name }: { role: string; name: string }) {
  const go = useNavigate()
  const cache = useQueryClient()
  const logout = () => { token.clear(); cache.clear(); go('/login') }
  const links = role === 'ADMIN' ? [['/admin', 'Admin']]
    : [['/', 'Dashboard'], ['/compare', 'Compare and book'], ['/shipments', 'Shipments'],
       ['/bulk', 'Bulk upload'], ['/wallet', 'Wallet']]
  return (
    <aside>
      <div className="brand">CourierDesk</div>
      <nav>{links.map(([to, text]) => <NavLink key={to} to={to} end={to === '/'}>{text}</NavLink>)}</nav>
      <div className="who">
        <span>{name}</span>
        <button onClick={logout}>Log out</button>
      </div>
    </aside>
  )
}

export default function App() {
  const seller = (page: ReactNode) => <Private role="SELLER">{page}</Private>
  return (
      <Routes>
        <Route path="/login" element={<Auth />} />
        <Route path="/track" element={<main className="public"><Track /></main>} />
        <Route path="/track/:trackingNo" element={<main className="public"><Track /></main>} />
        <Route path="/" element={seller(<Dashboard />)} />
        <Route path="/compare" element={seller(<Compare />)} />
        <Route path="/shipments" element={seller(<Shipments />)} />
        <Route path="/shipments/:id" element={seller(<ShipmentDetails />)} />
        <Route path="/bulk" element={seller(<Bulk />)} />
        <Route path="/wallet" element={seller(<Wallet />)} />
        <Route path="/admin" element={<Private role="ADMIN"><Admin /></Private>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
  )
}
