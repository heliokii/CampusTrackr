import { useState } from 'react'
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router'
import { Tab, TabGroup, TabList, TabPanel, TabPanels } from '@headlessui/react'
import toast from 'react-hot-toast'
import { supabase, isDemo } from '@utils/supabase.js'
import { safeNext } from '@utils/safeNext.js'
import { useAuth } from '@components/common/AuthProvider.jsx'
import { DemoNotice } from '@components/common/DemoNotice.jsx'
import { FormField } from '@components/auth/FormField.jsx'
import { FormError } from '@components/auth/FormError.jsx'

const MIN_PASSWORD = 8

function SignInForm({ next }) {
  const navigate = useNavigate()
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  async function onSubmit(e) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    setPending(true)
    setError('')
    const { error } = await supabase.auth.signInWithPassword({ email: form.get('email'), password: form.get('password') })
    setPending(false)
    if (error) return setError(error.status === 400 ? 'That email and password don\'t match an account.' : 'Couldn\'t sign in. Check your connection and try again.')
    navigate(next, { replace: true })
  }

  return (
    <form onSubmit={onSubmit} className="flex flex-col gap-5" noValidate={false}>
      <fieldset disabled={isDemo || pending} className="flex flex-col gap-5">
        <FormField id="signin-email" label="School email" type="email" name="email" autoComplete="email" required />
        <FormField id="signin-password" label="Password" type="password" name="password" autoComplete="current-password" required />
        <FormError>{error}</FormError>
        <button type="submit" className="btn btn-primary">
          {pending ? 'Signing in…' : 'Sign in'}
        </button>
      </fieldset>
      <Link to="/forgot-password" className="self-start font-semibold text-ink">
        Forgot your password?
      </Link>
    </form>
  )
}

function CreateAccountForm() {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const [passwordError, setPasswordError] = useState('')
  const [sentTo, setSentTo] = useState('')

  async function onSubmit(e) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    const password = form.get('password')
    if (password.length < MIN_PASSWORD) return setPasswordError(`Use at least ${MIN_PASSWORD} characters.`)
    setPasswordError('')
    setPending(true)
    setError('')
    const email = form.get('email')
    const { data, error } = await supabase.auth.signUp({
      email,
      password,
      options: { data: { full_name: form.get('name'), consent: true }, emailRedirectTo: `${location.origin}/browse` },
    })
    setPending(false)
    if (error) return setError(error.message.includes('registered') ? 'That email already has an account. Sign in instead.' : 'Couldn\'t create the account. Try again.')
    if (data.session) toast.success('Account created. Welcome.')
    else setSentTo(email)
  }

  if (sentTo) {
    return (
      <div role="status" className="flex flex-col gap-2">
        <p className="font-semibold text-ink">Check your email.</p>
        <p>We sent a confirmation link to {sentTo}. Open it on this device to finish signing up.</p>
      </div>
    )
  }

  return (
    <form onSubmit={onSubmit}>
      <fieldset disabled={isDemo || pending} className="flex flex-col gap-5">
        <FormField id="signup-name" label="Your name" name="name" autoComplete="name" required help="Only you see it. Other students see “a verified student”." />
        <FormField id="signup-email" label="School email" type="email" name="email" autoComplete="email" required />
        <FormField
          id="signup-password"
          label="Password"
          type="password"
          name="password"
          autoComplete="new-password"
          required
          minLength={MIN_PASSWORD}
          help={`At least ${MIN_PASSWORD} characters.`}
          error={passwordError}
        />
        <label className="flex items-start gap-3">
          <input type="checkbox" name="consent" required className="mt-1 size-5 shrink-0 accent-[var(--color-ink)]" />
          <span className="text-[14px]">
            I agree that CampusTrackr keeps my email private and uses it only for sign-in and updates about my reports and
            claims (Data Privacy Act of 2012).
          </span>
        </label>
        <FormError>{error}</FormError>
        <button type="submit" className="btn btn-primary">
          {pending ? 'Creating account…' : 'Create account'}
        </button>
      </fieldset>
    </form>
  )
}

export function Auth() {
  const [params] = useSearchParams()
  const { session } = useAuth()
  const next = safeNext(params.get('next'))
  if (session) return <Navigate to={next} replace />

  return (
    <div className="wrap max-w-[560px] py-8 sm:py-12">
      <title>Sign in · CampusTrackr</title>
      <h1 className="page-title">Sign in to claim and report</h1>
      <p className="mt-3">Use your school email. It stays private: other students never see your name, email or number.</p>
      <DemoNotice>Accounts are off in this demo copy because it has no backend. Browsing works without an account.</DemoNotice>
      <TabGroup className="mt-6">
        <TabList className="tabs-track">
          <Tab className="tab">Sign in</Tab>
          <Tab className="tab">Create account</Tab>
        </TabList>
        <TabPanels className="mt-6">
          <TabPanel>
            <SignInForm next={next} />
          </TabPanel>
          <TabPanel>
            <CreateAccountForm />
          </TabPanel>
        </TabPanels>
      </TabGroup>
    </div>
  )
}
