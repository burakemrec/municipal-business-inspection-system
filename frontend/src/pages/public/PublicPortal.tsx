import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  getLatestPublicInspection,
  getPublicBusiness,
  getPublicBusinesses,
} from '../../api/client'
import type {
  PublicBusinessDetail,
  PublicBusinessSummary,
  PublicInspectionDetail,
} from '../../api/client'
import { MunicipalityMark } from '../../components/MunicipalityMark'
import { Alert } from '../../components/ui/Alert'
import { EmptyState } from '../../components/ui/EmptyState'
import { Loading } from '../../components/ui/Loading'

const resultLabels = {
  COMPLIANT: 'Uygun',
  NON_COMPLIANT: 'Uygun değil',
  NOT_APPLICABLE: 'Uygulanamaz',
}

function PublicHeader({ municipalityName }: { municipalityName: string }) {
  return (
    <header className="public-header">
      <a className="public-brand" href="/">
        <MunicipalityMark />
        <div><strong>{municipalityName}</strong><span>Şeffaf Denetim Portalı</span></div>
      </a>
      <nav>
        <a href="#businesses">İşletmeler</a>
        <a className="staff-login-link" href="/login">Personel girişi <span>→</span></a>
      </nav>
    </header>
  )
}

function BusinessDetail({
  business,
  inspection,
  municipalityName,
  onBack,
}: {
  business: PublicBusinessDetail
  inspection: PublicInspectionDetail | null
  municipalityName: string
  onBack: () => void
}) {
  return (
    <main className="public-page">
      <PublicHeader municipalityName={municipalityName} />
      <section className="detail-shell">
        <button className="back-button" onClick={onBack}>← İşletmelere dön</button>
        <div className="detail-heading">
          <div>
            <span className="category-pill">{business.categoryName}</span>
            <h1>{business.name}</h1>
            <p>⌖ {business.address}, {business.district} / {business.city}</p>
          </div>
          {inspection && (
            <div className={`score-ring score-${Math.floor(inspection.totalScore)}`}>
              <strong>{Number(inspection.totalScore).toFixed(1)}</strong><span>/ 10</span>
            </div>
          )}
        </div>

        {!inspection ? (
          <EmptyState icon="◷" title="Henüz yayımlanmış denetim yok"
            description="Bu işletmenin tamamlanmış ve halka açık bir denetim sonucu bulunmuyor." />
        ) : (
          <>
            <section className="ai-summary-card">
              <div className="ai-badge">AI</div>
              <div>
                <span className="eyebrow dark">Denetim değerlendirmesi</span>
                <h2>Yapay zekâ destekli özet</h2>
                <p>{inspection.aiSummary || 'Bu denetim için açıklayıcı özet bulunmuyor.'}</p>
                <small>Resmî puan kriter sonuçlarından deterministik olarak hesaplanmıştır.</small>
              </div>
            </section>

            <section className="criteria-section">
              <div className="section-title">
                <div><span className="eyebrow dark">Son denetim</span><h2>Kriter sonuçları</h2></div>
                <time>{new Intl.DateTimeFormat('tr-TR', { dateStyle: 'long' }).format(new Date(inspection.inspectionDate))}</time>
              </div>
              <div className="criteria-list">
                {inspection.results.map((result) => (
                  <article className={`criterion criterion-${result.resultStatus.toLowerCase()}`} key={result.criterionName}>
                    <span className="criterion-status">
                      {result.resultStatus === 'COMPLIANT' ? '✓' : result.resultStatus === 'NON_COMPLIANT' ? '!' : '—'}
                    </span>
                    <div><h3>{result.criterionName}</h3>{result.publicNote && <p>{result.publicNote}</p>}</div>
                    <strong>{resultLabels[result.resultStatus]}</strong>
                  </article>
                ))}
              </div>
            </section>
          </>
        )}
      </section>
      <footer className="public-footer">© 2026 Gaziantep Büyükşehir Belediyesi · Bilgilendirme amaçlı şeffaf denetim portalı</footer>
    </main>
  )
}

export function PublicPortal({ municipalityName }: { municipalityName: string }) {
  const [businesses, setBusinesses] = useState<PublicBusinessSummary[]>([])
  const [selected, setSelected] = useState<{ business: PublicBusinessDetail; inspection: PublicInspectionDetail | null } | null>(null)
  const [query, setQuery] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')
  const hasQuery = query.trim().length > 0

  useEffect(() => {
    const timer = window.setTimeout(async () => {
      setIsLoading(true)
      setError('')
      try {
        const page = await getPublicBusinesses(query)
        setBusinesses(page.content)
      } catch {
        setError('İşletmeler şu anda yüklenemedi. Backend uygulamasının çalıştığını kontrol edin.')
      } finally {
        setIsLoading(false)
      }
    }, query ? 300 : 0)
    return () => window.clearTimeout(timer)
  }, [query])

  async function openBusiness(id: number) {
    setIsLoading(true)
    setError('')
    try {
      const [business, inspection] = await Promise.all([
        getPublicBusiness(id),
        getLatestPublicInspection(id),
      ])
      setSelected({ business, inspection })
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch {
      setError('İşletme detayı şu anda yüklenemedi.')
    } finally {
      setIsLoading(false)
    }
  }

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    document.getElementById('businesses')?.scrollIntoView({ behavior: 'smooth' })
  }

  if (selected) {
    return <BusinessDetail {...selected} municipalityName={municipalityName} onBack={() => setSelected(null)} />
  }

  return (
    <main className="public-page">
      <PublicHeader municipalityName={municipalityName} />
      <section className="public-hero">
        <div>
          <span className="eyebrow">Şeffaf · Güvenilir · Erişilebilir</span>
          <h1>Şehrinizdeki işletmelerin denetim sonuçlarını inceleyin.</h1>
          <p>Belediye denetim puanlarına ve halka açık kriter sonuçlarına ücretsiz, üyelik gerektirmeden ulaşın.</p>
          <form className="business-search-wrap" role="search" onSubmit={submitSearch}>
            <div className="business-search">
              <span aria-hidden="true">⌕</span>
              <input value={query} onChange={(event) => setQuery(event.target.value)}
                placeholder="İşletme adı, ilçe veya adres ara..." aria-label="İşletme ara"
                aria-controls="business-search-results" aria-expanded={hasQuery} autoComplete="off" />
              {hasQuery && <button className="search-clear" type="button" aria-label="Aramayı temizle" onClick={() => setQuery('')}>x</button>}
              <button className="search-submit" type="submit">Ara</button>
            </div>
            {hasQuery && (
              <div className="search-suggestions" id="business-search-results" aria-live="polite">
                {isLoading ? (
                  <span className="search-message">Aranıyor…</span>
                ) : error ? (
                  <span className="search-message search-message-error">Arama şu anda yapılamıyor.</span>
                ) : businesses.length === 0 ? (
                  <span className="search-message">Bu ifadeyle eşleşen işletme bulunamadı.</span>
                ) : (
                  <>
                    <span className="search-result-count">{businesses.length} işletme bulundu</span>
                    {businesses.slice(0, 5).map((business) => (
                      <button className="search-suggestion" type="button" key={business.id}
                        onClick={() => openBusiness(business.id)}>
                        <span><strong>{business.name}</strong><small>{business.categoryName}</small></span>
                        <em>{business.district}, {business.city} <b>→</b></em>
                      </button>
                    ))}
                    {businesses.length > 5 && <button className="search-all" type="submit">Tüm sonuçları göster</button>}
                  </>
                )}
              </div>
            )}
          </form>
        </div>
        <div className="public-hero-art" aria-hidden="true">
          <span className="hero-score">9.2<small>Denetim puanı</small></span>
          <span className="hero-check">✓</span>
          <div className="hero-building"><MunicipalityMark /></div>
        </div>
      </section>

      <section className="business-section" id="businesses">
        <div className="section-title">
          <div><span className="eyebrow dark">Kamuya açık kayıtlar</span><h2>Denetlenen işletmeler</h2></div>
          <span>{businesses.length} işletme</span>
        </div>
        {error && <Alert tone="danger">{error}</Alert>}
        {isLoading ? (
          <Loading label="İşletmeler yükleniyor…" />
        ) : businesses.length === 0 && !error ? (
          <EmptyState icon="⌕" title="İşletme bulunamadı" description="Arama ifadenizi değiştirerek tekrar deneyin." />
        ) : (
          <div className="business-grid">
            {businesses.map((business, index) => (
              <button className="business-card" key={business.id} onClick={() => openBusiness(business.id)}>
                <span className={`business-visual visual-${index % 4}`}><MunicipalityMark /><em>{business.categoryName}</em></span>
                <span className="business-card-body">
                  <small>{business.categoryName}</small>
                  <strong>{business.name}</strong>
                  <span>⌖ {business.district}, {business.city}</span>
                  <em>Denetim sonucunu gör <b>→</b></em>
                </span>
              </button>
            ))}
          </div>
        )}
      </section>
      <footer className="public-footer">© 2026 Gaziantep Büyükşehir Belediyesi · Herkes için şeffaf denetim</footer>
    </main>
  )
}
