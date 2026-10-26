import { useEffect, useRef } from 'react'
import { Outlet, useLocation } from 'react-router'
import { Header } from './Header.jsx'

export function Layout() {
  const { pathname } = useLocation()
  const main = useRef(null)
  const firstRender = useRef(true)

  // On page change: back to the top, and move focus so screen readers start at the new content
  useEffect(() => {
    if (firstRender.current) {
      firstRender.current = false
      return
    }
    window.scrollTo(0, 0)
    main.current?.focus({ preventScroll: true })
  }, [pathname])

  return (
    <>
      <a href="#main" className="skip-link">
        Skip to content
      </a>
      <Header />
      <main id="main" ref={main} tabIndex={-1} className="outline-none">
        <Outlet />
      </main>
      <footer className="wrap mt-16 pb-10">
        <div className="rule-dashed flex flex-col gap-1 pt-6 text-[14px] text-muted sm:flex-row sm:justify-between">
          <p>CampusTrackr by git inet · CS Bootcamp 2026</p>
          <p>Pilot: BatStateU Alangilan · Building data © OpenStreetMap contributors (ODbL)</p>
        </div>
      </footer>
    </>
  )
}
