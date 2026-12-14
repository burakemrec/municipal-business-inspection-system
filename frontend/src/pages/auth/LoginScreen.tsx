import { useState } from 'react'
import type { FormEvent } from 'react'
import { ApiError, login } from '../../api/client'
import { writeSession } from '../../auth/session'
import type { Session } from '../../auth/session'
import { MunicipalityMark } from '../../components/MunicipalityMark'
import { Alert } from '../../components/ui/Alert'

type LoginForm = { email: string; password: string }
const initialForm: LoginForm = { email: '', password: '' }

export function LoginScreen({ onLogin }: { onLogin: (session: Session) => void }) {
  const [form, setForm] = useState<LoginForm>(initialForm)
  const [showPassword, setShowPassword] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setFieldErrors({})
    setIsSubmitting(true)
    try {
      const session = await login(form)
      if (session.user.role === 'CITIZEN') {
        throw new ApiError('Bu ekran yalnızca belediye personeli içindir.', 403)
      }
      writeSession(session)
      onLogin(session)
    } catch (requestError) {
      if (requestError instanceof ApiError) setFieldErrors(requestError.fieldErrors)
      setError(requestError instanceof ApiError
        ? requestError.message
        : 'Sunucuya ulaşılamadı. Backend uygulamasının çalıştığını kontrol edin.')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <main className="login-layout">
      <section className="brand-panel">
        <div className="brand-glow brand-glow-one" />
        <div className="brand-glow brand-glow-two" />
        <div className="city-silhouette" aria-hidden="true" />
        <div className="brand-header">
          <MunicipalityMark />
          <div><span>T.C.</span><strong>Gaziantep Büyükşehir Belediyesi</strong></div>
        </div>
        <div className="brand-content">
          <span className="eyebrow">Dijital belediyecilik hizmeti</span>
          <h1>Şehrimizin düzeni, hepimizin güvencesi.</h1>
          <p>İşletme denetim süreçlerini güvenli, şeffaf ve hızlı biçimde yönetin.</p>
          <div className="trust-row">
            <div><span className="trust-icon">✓</span><p><strong>Güvenli</strong><small>Yetkiye dayalı erişim</small></p></div>
            <div><span className="trust-icon">◎</span><p><strong>Şeffaf</strong><small>İzlenebilir denetimler</small></p></div>
            <div><span className="trust-icon">↗</span><p><strong>Hızlı</strong><small>Dijital iş akışları</small></p></div>
          </div>
        </div>
        <p className="brand-footer">Zabıta İşletme Denetim Sistemi · 2026</p>
      </section>

      <section className="login-panel">
        <div className="mobile-brand"><MunicipalityMark /><strong>Gaziantep Büyükşehir Belediyesi</strong></div>
        <div className="login-card">
          <div className="login-heading">
            <span className="eyebrow dark">Yetkili kullanıcı girişi</span>
            <h2>Tekrar hoş geldiniz</h2>
            <p>Devam etmek için kurumsal hesabınızla giriş yapın.</p>
          </div>
          <form onSubmit={handleSubmit}>
            <label htmlFor="email">E-posta adresi</label>
            <div className="input-wrap">
              <span aria-hidden="true">✉</span>
              <input id="email" type="email" autoComplete="username"
                placeholder="ad.soyad@belediye.gov.tr" value={form.email}
                aria-invalid={Boolean(fieldErrors.email)}
                aria-describedby={fieldErrors.email ? 'email-error' : undefined}
                onChange={(event) => {
                  setForm((current) => ({ ...current, email: event.target.value }))
                  setFieldErrors((current) => ({ ...current, email: '' }))
                }}
                required maxLength={255} />
            </div>
            {fieldErrors.email && <small id="email-error" className="field-error">{fieldErrors.email}</small>}
            <div className="password-label">
              <label htmlFor="password">Parola</label>
              <button type="button" className="text-button">Parolamı unuttum</button>
            </div>
            <div className="input-wrap">
              <span aria-hidden="true">⌑</span>
              <input id="password" type={showPassword ? 'text' : 'password'}
                autoComplete="current-password" placeholder="Parolanızı girin"
                value={form.password}
                aria-invalid={Boolean(fieldErrors.password)}
                aria-describedby={fieldErrors.password ? 'password-error' : undefined}
                onChange={(event) => {
                  setForm((current) => ({ ...current, password: event.target.value }))
                  setFieldErrors((current) => ({ ...current, password: '' }))
                }}
                required maxLength={72} />
              <button type="button" className="password-toggle"
                onClick={() => setShowPassword((visible) => !visible)}
                aria-label={showPassword ? 'Parolayı gizle' : 'Parolayı göster'}>
                {showPassword ? 'Gizle' : 'Göster'}
              </button>
            </div>
            {fieldErrors.password && <small id="password-error" className="field-error">{fieldErrors.password}</small>}
            {error && <Alert tone="danger">{error}</Alert>}
            <button className="primary-button" type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Giriş yapılıyor…' : 'Giriş yap'}
              {!isSubmitting && <span aria-hidden="true">→</span>}
            </button>
          </form>
          <div className="login-help">
            <span>?</span>
            <p><strong>Giriş yapmakta sorun mu yaşıyorsunuz?</strong><small>Bilgi İşlem birimiyle iletişime geçin.</small></p>
          </div>
        </div>
        <footer><span>Gizlilik</span><span>·</span><span>Kullanım Koşulları</span><span>·</span><span>v1.0.0</span></footer>
      </section>
    </main>
  )
}
