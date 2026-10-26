import { Link, useLocation } from 'react-router'
import toast from 'react-hot-toast'
import { supabase } from '@utils/supabase.js'
import { useAuth } from './AuthProvider.jsx'

export function Header() {
  const { session } = useAuth()
  const { pathname } = useLocation()
  const onBrowse = pathname === '/' || pathname.startsWith('/browse') || pathname.startsWith('/item')

  async function signOut() {
    const { error } = await supabase.auth.signOut()
    if (error) toast.error("Couldn't sign out. Try again.")
  }

  return (
    <header className="border-b border-line">
      <div className="wrap flex h-16 items-center gap-2 sm:gap-8">
        <Link to="/" className="wordmark" aria-label="CampusTrackr home">
          Campus<span className="text-accent">Trackr</span>
        </Link>
        <nav aria-label="Main" className="flex-1">
          <ul className="flex gap-1">
            <li>
              <Link
                to="/browse"
                aria-current={onBrowse ? 'page' : undefined}
                className="inline-flex min-h-11 items-center rounded-md px-3 font-semibold text-muted no-underline transition-colors duration-150 hover:text-ink aria-[current=page]:text-ink aria-[current=page]:underline aria-[current=page]:decoration-2 aria-[current=page]:underline-offset-8"
              >
                Browse
              </Link>
            </li>
          </ul>
        </nav>
        {session ? (
          <button type="button" className="btn btn-secondary px-3 sm:px-[18px]" onClick={signOut}>
            Sign out
          </button>
        ) : (
          <Link to="/auth" className="btn btn-secondary px-3 sm:px-[18px]">
            Sign in
          </Link>
        )}
      </div>
    </header>
  )
}
