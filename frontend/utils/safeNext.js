// Where to go after sign-in. Only same-site paths are allowed, so ?next= can't send people to another website.
export function safeNext(next, fallback = '/browse') {
  if (typeof next !== 'string' || !next.startsWith('/') || next.startsWith('//') || next.startsWith('/\\')) return fallback
  return next
}
