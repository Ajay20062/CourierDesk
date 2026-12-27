import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router'
import App from './App'
import { sortQuotes, type Result } from './util'

const q = (code: string, price: number | null, days = 3): Result => ({
  courierCode: code, courierName: code, available: price !== null,
  quote: price === null ? null : { id: code, pricePaise: price, deliveryDays: days, expiresAt: '' },
})

const show = (path: string) => render(
  <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
    <MemoryRouter initialEntries={[path]}><App /></MemoryRouter>
  </QueryClientProvider>)

const reply = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json' } })

afterEach(() => { cleanup(); vi.unstubAllGlobals(); sessionStorage.clear() })

describe('quote sorting', () => {
  it('sorts by price or days and keeps unavailable couriers last', () => {
    const list = [q('A', null), q('B', 500, 2), q('C', 300, 5)]
    expect(sortQuotes(list, 'price').map(r => r.courierCode)).toEqual(['C', 'B', 'A'])
    expect(sortQuotes(list, 'days').map(r => r.courierCode)).toEqual(['B', 'C', 'A'])
  })
})

describe('screens', () => {
  it('sends a visitor without a token to login', () => {
    show('/wallet')
    expect(screen.getByRole('heading', { name: 'Log in' })).toBeTruthy()
  })

  it('shows a clear message for a wrong password', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => reply(401, { code: 'BAD_CREDENTIALS', message: 'Wrong email or password.' })))
    show('/login')
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'a@b.com' } })
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'nope' } })
    fireEvent.click(screen.getByRole('button', { name: 'Log in' }))
    expect((await screen.findByRole('alert')).textContent).toBe('Wrong email or password.')
  })

  it('shows the public timeline without login, with retry on error', async () => {
    const fetch = vi.fn()
      .mockResolvedValueOnce(reply(503, { message: 'Down' }))
      .mockResolvedValue(reply(200, { status: 'BOOKED', events: [{ status: 'PICKED_UP', city: 'Chennai', time: '2026-12-27T10:00:00Z' }] }))
    vi.stubGlobal('fetch', fetch)
    show('/track/AL123')
    fireEvent.click(await screen.findByRole('button', { name: 'Retry' }))
    expect(await screen.findByText('Picked up')).toBeTruthy()
    expect(new Headers(fetch.mock.calls[0][1].headers).has('Authorization')).toBe(false)
  })
})
