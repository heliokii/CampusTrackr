import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import toast from 'react-hot-toast'
import { supabase } from '@utils/supabase.js'
import { useAuth } from '@components/common/AuthProvider.jsx'
import { FormField } from '@components/auth/FormField.jsx'
import { FormError } from '@components/auth/FormError.jsx'

const MIN_PASSWORD = 8

// Reached from the email link; Supabase turns the link into a short recovery session.
export function ResetPassword() {
  const { session, loading } = useAuth()
  const navigate = useNavigate()
  const [pending, setPending] = useState(false)
  const [errors, setErrors] = useState({})

  async function onSubmit(e) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const password = form.get('password')
    if (password.length < MIN_PASSWORD) return setErrors({ password: `Use at least ${MIN_PASSWORD} characters.` })
    if (password !== form.get('confirm')) return setErrors({ confirm: 'The two passwords are different.' })
    setErrors({})
    setPending(true)
    const { error } = await supabase.auth.updateUser({ password })
    setPending(false)
    if (error) return setErrors({ form: 'Couldn\'t save the new password. Open the link from your email again.' })
    toast.success('Password updated.')
    navigate('/browse', { replace: true })
  }

  return (
    <div className="wrap max-w-[560px] py-8 sm:py-12">
      <title>New password · CampusTrackr</title>
      <h1 className="page-title">Set a new password</h1>
      {loading ? null : session ? (
        <form onSubmit={onSubmit} className="mt-6">
          <fieldset disabled={pending} className="flex flex-col gap-5">
            <FormField
              id="new-password"
              label="New password"
              type="password"
              name="password"
              autoComplete="new-password"
              required
              help={`At least ${MIN_PASSWORD} characters.`}
              error={errors.password}
            />
            <FormField id="confirm-password" label="Type it again" type="password" name="confirm" autoComplete="new-password" required error={errors.confirm} />
            <FormError>{errors.form}</FormError>
            <button type="submit" className="btn btn-primary">
              {pending ? 'Saving…' : 'Save password'}
            </button>
          </fieldset>
        </form>
      ) : (
        <div className="mt-6 flex flex-col gap-3">
          <p>Open the reset link from your email to set a new password. Links work once.</p>
          <Link to="/forgot-password" className="btn btn-secondary self-start">
            Send a new link
          </Link>
        </div>
      )}
    </div>
  )
}
