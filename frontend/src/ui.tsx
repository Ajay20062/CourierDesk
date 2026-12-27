import type { ReactNode } from 'react'
import { label } from './util'
import type { UseQueryResult } from '@tanstack/react-query'

/** Every data screen gets loading, empty and error-with-retry states from here. */
export function Loaded<T>({ q, empty, emptyText, children }: {
  q: UseQueryResult<T>; empty?: (d: T) => boolean; emptyText?: string; children: (d: T) => ReactNode
}) {
  if (q.isPending) return <p role="status">Loading…</p>
  if (q.isError) return (
    <div className="error" role="alert">
      {q.error.message} <button onClick={() => q.refetch()}>Retry</button>
    </div>
  )
  if (empty?.(q.data)) return <p className="empty">{emptyText ?? 'Nothing here yet.'}</p>
  return <>{children(q.data)}</>
}

export function Field({ label, error, ...props }: { label: string; error?: string }
  & React.InputHTMLAttributes<HTMLInputElement>) {
  return (
    <label className="field">
      {label}
      <input {...props} aria-invalid={!!error} />
      {error && <small className="error">{error}</small>}
    </label>
  )
}

export const Status = ({ value }: { value: string }) =>
  <span className={`badge ${value.toLowerCase()}`}>{label(value)}</span>

export function Header({ title, children }: { title: string; children?: ReactNode }) {
  return <header className="page"><h1>{title}</h1>{children}</header>
}

export const ErrorText = ({ error }: { error: Error | null }) =>
  error ? <p className="error" role="alert">{error.message}</p> : null
