import { createContext, useContext, useEffect, useState } from 'react'
import { supabase, isDemo } from '@utils/supabase.js'

const AuthContext = createContext({ session: null, loading: false })

export function AuthProvider({ children }) {
  const [state, setState] = useState({ session: null, loading: !isDemo })

  useEffect(() => {
    if (isDemo) return
    supabase.auth.getSession().then(({ data }) => setState({ session: data.session, loading: false }))
    const { data } = supabase.auth.onAuthStateChange((_event, session) => setState({ session, loading: false }))
    return () => data.subscription.unsubscribe()
  }, [])

  return <AuthContext value={state}>{children}</AuthContext>
}

export const useAuth = () => useContext(AuthContext)
