import { useEffect, useState } from 'react'
import { getAdminDashboard } from '../../api/client'
import type { AdminDashboard } from '../../api/client'
import type { Session } from '../../auth/session'
import { MunicipalityMark } from '../../components/MunicipalityMark'

export function StaffDashboard({ session, onLogout }: { session: Session; onLogout: () => void }) {
  const roleLabel = { ADMIN: 'Yönetici', OFFICER: 'Zabıta Personeli', CITIZEN: 'Vatandaş' }[session.user.role]
  const isAdmin = session.user.role === 'ADMIN'
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null)
  const [metricsError, setMetricsError] = useState('')

  useEffect(() => {
    if (!isAdmin) return

    let active = true
    getAdminDashboard(session.accessToken)
      .then((data) => {
        if (active) setDashboard(data)
      })
      .catch(() => {
        if (active) setMetricsError('Dashboard sayıları yüklenemedi. Yönetim panelinden tekrar deneyin.')
      })

    return () => {
      active = false
    }
  }, [isAdmin, session.accessToken])

  const loadingValue = isAdmin ? (metricsError ? '!' : '…') : '—'
  const activeBusinesses = dashboard?.businesses.activeBusinesses ?? loadingValue
  const awaitingCompletion = dashboard?.inspections.awaitingCompletion ?? loadingValue
  const completed = dashboard?.inspections.completed ?? loadingValue
  const averageScore = dashboard
    ? dashboard.inspections.averageCompletedScore?.toFixed(1) ?? '—'
    : loadingValue

  return (
    <main className="dashboard">
      <aside className="sidebar">
        <div className="sidebar-brand"><MunicipalityMark /><div><strong>Gaziantep Büyükşehir Belediyesi</strong><span>Denetim Sistemi</span></div></div>
        <nav aria-label="Ana menü">
          <a className="active" href="#overview">⌂ <span>Genel Bakış</span></a>
          <a href="#businesses">▦ <span>İşletmeler</span></a>
          <a href={session.user.role === 'OFFICER' ? '/officer/inspections/new' : '#inspections'}>✓ <span>Denetimler</span></a>
          {session.user.role === 'ADMIN' && <a href="/admin/users">♙ <span>Kullanıcılar</span></a>}
        </nav>
        <button className="logout-button" onClick={onLogout}>← Çıkış yap</button>
      </aside>
      <section className="dashboard-content" id="overview">
        <header className="dashboard-header">
          <div><span className="eyebrow dark">Kontrol merkezi</span><h1>Günaydın</h1><p>Denetim sisteminin bugünkü genel görünümü.</p></div>
          <div className="profile-chip"><span>{session.user.email.charAt(0).toUpperCase()}</span><p><strong>{session.user.email}</strong><small>{roleLabel}</small></p></div>
        </header>
        <div className="status-banner"><span>✓</span><p><strong>Giriş başarılı</strong>JWT access token güvenli oturum belleğine kaydedildi.</p></div>
        {metricsError && <p className="dashboard-metrics-error" role="alert">{metricsError}</p>}
        <div className="metric-grid">
          <article><span className="metric-icon blue">▦</span><p>Aktif işletme<strong>{activeBusinesses}</strong><small>{dashboard ? `${dashboard.businesses.activeCategories} aktif kategori` : isAdmin ? 'Canlı veri yükleniyor' : 'Yönetici görünümünde canlı veri'}</small></p></article>
          <article><span className="metric-icon amber">◷</span><p>Bekleyen denetim<strong>{awaitingCompletion}</strong><small>Puanlama bekleyen kayıtlar</small></p></article>
          <article><span className="metric-icon green">✓</span><p>Tamamlanan<strong>{completed}</strong><small>{dashboard ? `Son 30 gün: ${dashboard.inspections.last30Days}` : isAdmin ? 'Canlı veri yükleniyor' : 'Yönetici görünümünde canlı veri'}</small></p></article>
          <article><span className="metric-icon purple">◎</span><p>Ortalama puan<strong>{averageScore}</strong><small>10 üzerinden</small></p></article>
        </div>
        <section className="coming-card">
          <div><span className="eyebrow dark">Hızlı işlem</span><h2>{session.user.role === 'OFFICER' ? 'Yeni denetim oluştur' : 'Yönetim paneli'}</h2><p>{session.user.role === 'OFFICER' ? 'Aktif işletmeyi seçerek kriter değerlendirmesine başlayın.' : 'Kullanıcı, kategori, kriter ve işletme kayıtlarını yönetin.'}</p><a className="dashboard-action" href={session.user.role === 'OFFICER' ? '/officer/inspections/new' : '/admin'}>{session.user.role === 'OFFICER' ? 'Denetim formunu aç →' : 'Yönetim panelini aç →'}</a></div>
          <div className="progress-list">
            <p><span>✓</span><strong>Personel girişi</strong><em>Hazır</em></p>
            <p><span>✓</span><strong>Vatandaş portalı</strong><em>Hazır</em></p>
            <p><span>✓</span><strong>Zabıta denetim formu</strong><em>Hazır</em></p>
          </div>
        </section>
      </section>
    </main>
  )
}
