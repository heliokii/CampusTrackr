import { Route, Routes } from 'react-router'
import { Toaster } from 'react-hot-toast'
import { AuthProvider } from '@components/common/AuthProvider.jsx'
import { Layout } from '@components/common/Layout.jsx'
import { Browse } from '@pages/Browse.jsx'
import { ItemDetails } from '@pages/ItemDetails.jsx'
import { Auth } from '@pages/Auth.jsx'
import { ForgotPage } from '@pages/ForgotPage.jsx'
import { ResetPassword } from '@pages/ResetPassword.jsx'
import { NotFound } from '@pages/NotFound.jsx'

export function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Browse />} />
          <Route path="browse" element={<Browse />} />
          <Route path="item/:id" element={<ItemDetails />} />
          <Route path="auth" element={<Auth />} />
          <Route path="forgot-password" element={<ForgotPage />} />
          <Route path="reset-password" element={<ResetPassword />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
      <Toaster
        position="bottom-center"
        toastOptions={{
          style: {
            background: 'var(--color-inverse)',
            color: 'var(--color-inverse-text)',
            borderRadius: '14px',
            padding: '12px 16px',
            fontFamily: 'var(--font-sans)',
          },
        }}
      />
    </AuthProvider>
  )
}
