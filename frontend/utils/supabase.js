import { createClient } from '@supabase/supabase-js'

const url = import.meta.env.VITE_SUPABASE_URL
const key = import.meta.env.VITE_SUPABASE_ANON_KEY

// No keys in .env means demo mode: the app runs on made-up sample reports.
export const supabase = url && key ? createClient(url, key) : null
export const isDemo = !supabase
