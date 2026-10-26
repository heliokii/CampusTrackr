import { useState } from 'react'
import { Link } from 'react-router'
import { supabase, isDemo } from '@utils/supabase.js'
import { DemoNotice } from '@components/common/DemoNotice.jsx'
import { FormField } from '@components/auth/FormField.jsx'
import { FormError } from '@components/auth/FormError.jsx'

export function ForgotPage() {
  const [pending, setPending] = useState(false)
  const [sent, setSent] = useState(false)
  const [error, setError] = useState('')

  async function onSubmit(e) {
    e.preventDefault()
    setPending(true)
    setError('')
    const email = new FormData(e.currentTarget).get('email')
    const { error } = await supabase.auth.resetPasswordForEmail(email, { redirectTo: `${location.origin}/reset-password` })
    setPending(false)
    // same message whether or not the email has an account
    if (error && error.status !== 400) return setError('Couldn\'t send the link. Check your connection and try again.')
    setSent(true)
  }

  return (
    <div className="wrap max-w-[560px] py-8 sm:py-12">
      <title>Reset password · CampusTrackr</title>
      <h1 className="page-title">Reset your password</h1>
      <DemoNotice>Accounts are off in this demo copy because it has no backend.</DemoNotice>
      {sent ? (
        <div role="status" className="mt-6 flex flex-col gap-2">
          <p className="font-semibold text-ink">Check your email.</p>
          <p>If an account uses that address, a reset link is on its way. It works once.</p>
        </div>
      ) : (
        <form onSubmit={onSubmit} className="mt-6">
          <fieldset disabled={isDemo || pending} className="flex flex-col gap-5">
            <FormField id="reset-email" label="School email" type="email" name="email" autoComplete="email" required />
            <FormError>{error}</FormError>
            <button type="submit" className="btn btn-primary">
              {pending ? 'Sending…' : 'Send reset link'}
            </button>
          </fieldset>
        </form>
      )}
      <Link to="/auth" className="mt-6 inline-flex min-h-11 items-center font-semibold text-ink">
        Back to sign in
      </Link>
    </div>
  )
}
