export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string,
              public fields: Record<string, string> = {}) { super(message) }
}

export const token = {
  get: () => sessionStorage.getItem('token'),
  set: (t: string) => sessionStorage.setItem('token', t),
  clear: () => sessionStorage.removeItem('token'),
}

export function claims(): { sub: string; role: 'SELLER' | 'ADMIN'; name: string; exp: number } | null {
  const t = token.get()
  if (!t) return null
  try {
    const c = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    return c.exp * 1000 > Date.now() ? c : null
  } catch {
    return null
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  const publicPath = path.startsWith('/auth/') || path.startsWith('/tracking/')
  if (token.get() && !publicPath) headers.set('Authorization', `Bearer ${token.get()}`)
  if (typeof init.body === 'string') headers.set('Content-Type', 'application/json')
  let res: Response
  try {
    res = await fetch(`/api/v1${path}`, { ...init, headers })
  } catch {
    throw new ApiError(0, 'NETWORK', 'Cannot reach the server.')
  }
  const text = await res.text()
  const isJson = res.headers.get('content-type')?.includes('json')
  const body = isJson && text ? JSON.parse(text) : text
  if (!res.ok) {
    if (res.status === 401 && !publicPath) {
      token.clear()
      location.assign('/login')
    }
    throw new ApiError(res.status, body?.code ?? 'ERROR', body?.message ?? 'Request failed.', body?.fields)
  }
  return body as T
}

export const post = <T,>(path: string, data: unknown, headers: Record<string, string> = {}) =>
  api<T>(path, { method: 'POST', body: JSON.stringify(data), headers })
