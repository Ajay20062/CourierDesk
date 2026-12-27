import { useState, type FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router'
import { ApiError, claims, post, token } from '../api'
import { ErrorText, Field } from '../ui'

export default function Auth() {
  const [signup, setSignup] = useState(false)
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const go = useNavigate()
  const submit = useMutation({
    mutationFn: async () => {
      if (signup) await post('/auth/signup', form)
      const { token: t } = await post<{ token: string }>('/auth/login', form)
      token.set(t)
    },
    onSuccess: () => go(claims()?.role === 'ADMIN' ? '/admin' : '/'),
  })
  const fields = submit.error instanceof ApiError ? submit.error.fields : {}
  const bind = (key: keyof typeof form) => ({
    value: form[key], required: true, error: fields[key],
    onChange: (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [key]: e.target.value }),
  })
  const onSubmit = (e: FormEvent) => { e.preventDefault(); submit.mutate() }
  return (
    <div className="auth">
    <section className="pitch">
      <div className="brand">CourierDesk</div>
      <p className="headline">Three couriers.<br />One price check.</p>
      <p>Compare rates, book a parcel and follow it to the door from one place.</p>
      <div className="route"><span>600001<small>Chennai</small></span><i /><span>500001<small>Hyderabad</small></span></div>
    </section>
    <form onSubmit={onSubmit}>
      <h1>{signup ? 'Create a seller account' : 'Log in'}</h1>
      {signup && <Field label="Name" {...bind('name')} />}
      <Field label="Email" type="email" {...bind('email')} />
      <Field label="Password" type="password" minLength={signup ? 8 : undefined} {...bind('password')} />
      <ErrorText error={submit.error} />
      <button disabled={submit.isPending}>{signup ? 'Sign up' : 'Log in'}</button>
      <button type="button" className="link" onClick={() => { setSignup(!signup); submit.reset() }}>
        {signup ? 'I already have an account' : 'Create an account'}
      </button>
      <Link to="/track">Track a parcel</Link>
    </form>
    </div>
  )
}
