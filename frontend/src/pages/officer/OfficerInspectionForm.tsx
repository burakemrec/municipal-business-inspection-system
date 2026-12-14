import { useEffect, useMemo, useState } from 'react'
import {
  ApiError,
  createInspectionDraft,
  getAvailableCriteria,
  getManagedBusinesses,
  submitInspectionDraft,
  updateInspectionDraft,
} from '../../api/client'
import type {
  AvailableCriterion,
  InspectionDraft,
  InspectionResultInput,
  ManagedBusiness,
} from '../../api/client'
import type { Session } from '../../auth/session'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { Alert } from '../../components/ui/Alert'
import { EmptyState } from '../../components/ui/EmptyState'
import { Loading } from '../../components/ui/Loading'
import { Input } from '../../components/ui/Input'
import { Select } from '../../components/ui/Select'
import { Textarea } from '../../components/ui/Textarea'
import './officer.css'

type ResultStatus = InspectionResultInput['resultStatus']
type CriterionForm = {
  resultStatus: ResultStatus | ''
  officerNote: string
  publicNote: string
  publicVisible: boolean
}

function localDateTimeValue() {
  const date = new Date()
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset())
  return date.toISOString().slice(0, 16)
}

export function OfficerInspectionForm({
  session,
  onLogout,
}: {
  session: Session
  onLogout: () => void
}) {
  const [businesses, setBusinesses] = useState<ManagedBusiness[]>([])
  const [businessId, setBusinessId] = useState('')
  const [inspectionDate, setInspectionDate] = useState(localDateTimeValue)
  const [criteria, setCriteria] = useState<AvailableCriterion[]>([])
  const [forms, setForms] = useState<Record<number, CriterionForm>>({})
  const [draft, setDraft] = useState<InspectionDraft | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [isSubmitted, setIsSubmitted] = useState(false)
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null)

  useEffect(() => {
    getManagedBusinesses(session.accessToken)
      .then((page) => setBusinesses(page.content))
      .catch(() => setMessage({ type: 'error', text: 'Aktif işletmeler yüklenemedi.' }))
      .finally(() => setIsLoading(false))
  }, [session.accessToken])

  const completedCount = useMemo(
    () => criteria.filter((criterion) => forms[criterion.id]?.resultStatus).length,
    [criteria, forms],
  )

  async function handleBusinessChange(value: string) {
    setBusinessId(value)
    setCriteria([])
    setForms({})
    setDraft(null)
    setMessage(null)
    if (!value) return

    setIsLoading(true)
    try {
      const available = await getAvailableCriteria(Number(value), session.accessToken)
      setCriteria(available)
      setForms(Object.fromEntries(available.map((criterion) => [
        criterion.id,
        { resultStatus: '', officerNote: '', publicNote: '', publicVisible: true },
      ])))
    } catch (error) {
      setMessage({
        type: 'error',
        text: error instanceof ApiError ? error.message : 'Kriterler yüklenemedi.',
      })
    } finally {
      setIsLoading(false)
    }
  }

  function updateCriterion(id: number, patch: Partial<CriterionForm>) {
    setForms((current) => ({
      ...current,
      [id]: { ...current[id], ...patch },
    }))
  }

  function validatedResults(): InspectionResultInput[] | null {
    if (!businessId) {
      setMessage({ type: 'error', text: 'Önce denetlenecek işletmeyi seçin.' })
      return null
    }
    if (criteria.length === 0) {
      setMessage({ type: 'error', text: 'Bu işletme için aktif denetim kriteri bulunamadı.' })
      return null
    }
    const incomplete = criteria.find((criterion) => !forms[criterion.id]?.resultStatus)
    if (incomplete) {
      setMessage({ type: 'error', text: `“${incomplete.name}” kriterini değerlendirin.` })
      return null
    }
    const missingPublicNote = criteria.find((criterion) => {
      const form = forms[criterion.id]
      return form.publicVisible && !form.publicNote.trim()
    })
    if (missingPublicNote) {
      setMessage({ type: 'error', text: `“${missingPublicNote.name}” için vatandaş açıklaması yazın.` })
      return null
    }
    return criteria.map((criterion) => {
      const form = forms[criterion.id]
      return {
        criterionId: criterion.id,
        resultStatus: form.resultStatus as ResultStatus,
        officerNote: form.officerNote.trim() || null,
        publicNote: form.publicNote.trim() || null,
        publicVisible: form.publicVisible,
      }
    })
  }

  async function saveDraft(): Promise<InspectionDraft | null> {
    const results = validatedResults()
    if (!results) return null

    setIsSaving(true)
    setMessage(null)
    try {
      const saved = draft
        ? await updateInspectionDraft(draft.id, {
            inspectionDate: new Date(inspectionDate).toISOString(),
            version: draft.version,
            results,
          }, session.accessToken)
        : await createInspectionDraft({
            businessId: Number(businessId),
            inspectionDate: new Date(inspectionDate).toISOString(),
            results,
          }, session.accessToken)
      setDraft(saved)
      setMessage({ type: 'success', text: `Taslak #${saved.id} güvenle kaydedildi.` })
      return saved
    } catch (error) {
      setMessage({
        type: 'error',
        text: error instanceof ApiError ? error.message : 'Taslak kaydedilemedi.',
      })
      return null
    } finally {
      setIsSaving(false)
    }
  }

  async function handleSubmit() {
    const saved = await saveDraft()
    if (!saved) return
    setIsSaving(true)
    try {
      await submitInspectionDraft(saved.id, saved.version, session.accessToken)
      setIsSubmitted(true)
      setMessage({ type: 'success', text: `Denetim #${saved.id} tamamlandı, puanlandı ve vatandaş portalında yayınlandı.` })
    } catch (error) {
      setMessage({
        type: 'error',
        text: error instanceof ApiError ? error.message : 'Denetim gönderilemedi.',
      })
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <main className="officer-page">
      <header className="officer-header">
        <a href="/login" className="officer-brand"><span>GBB</span><div><strong>Gaziantep Büyükşehir Belediyesi</strong><small>Zabıta Denetim Sistemi</small></div></a>
        <div className="officer-user"><span>{session.user.email}</span><Button variant="ghost" onClick={onLogout}>Çıkış</Button></div>
      </header>

      <div className="officer-container">
        <div className="officer-breadcrumb"><a href="/login">Kontrol merkezi</a><span>/</span><strong>Yeni denetim</strong></div>
        <div className="officer-page-title">
          <div><span className="page-kicker">ZABITA İŞLEMLERİ</span><h1>Yeni işletme denetimi</h1><p>İşletmeyi seçin, tüm kriterleri değerlendirin ve denetimi gönderin.</p></div>
          {criteria.length > 0 && <div className="form-progress"><strong>{completedCount}/{criteria.length}</strong><span>Kriter tamamlandı</span></div>}
        </div>

        {message && <Alert tone={message.type === 'success' ? 'success' : 'danger'}>{message.text}</Alert>}

        <Card className="inspection-info-card">
          <div className="card-heading"><span>1</span><div><h2>Denetim bilgileri</h2><p>Aktif işletme ve denetimin gerçekleştirildiği zamanı seçin.</p></div></div>
          <div className="inspection-info-grid">
            <Select label="İşletme" value={businessId} onChange={(event) => handleBusinessChange(event.target.value)} required disabled={Boolean(draft)}>
              <option value="">İşletme seçin</option>
              {businesses.map((business) => <option key={business.id} value={business.id}>{business.name} — {business.district}</option>)}
            </Select>
            <Input label="Denetim tarihi" type="datetime-local" value={inspectionDate}
              onChange={(event) => setInspectionDate(event.target.value)} required disabled={isSubmitted} />
          </div>
        </Card>

        <section className="criteria-form-section">
          <div className="card-heading"><span>2</span><div><h2>Denetim kriterleri</h2><p>Her kriter için bir sonuç seçin. Durum yalnız renkle değil, metin ve ikonla da belirtilir.</p></div></div>

          {isLoading ? <Loading label="Kriterler yükleniyor…" />
            : !businessId ? <EmptyState icon="▤" title="İşletme seçimi bekleniyor" description="Uygulanabilir kriterleri görmek için yukarıdan bir işletme seçin." />
            : criteria.length === 0 ? <EmptyState title="Aktif kriter bulunamadı" description="Bu işletmenin kategorisine atanmış aktif kriter yok." />
            : <div className="officer-criteria-list">{criteria.map((criterion, index) => {
                const form = forms[criterion.id]
                return (
                  <Card className="officer-criterion-card" key={criterion.id}>
                    <div className="criterion-card-head">
                      <span className="criterion-number">{String(index + 1).padStart(2, '0')}</span>
                      <div><div className="criterion-tags"><span>{criterion.global ? 'Genel kriter' : 'Kategori kriteri'}</span><em>Ağırlık: {criterion.weight}</em></div><h3>{criterion.name}</h3>{criterion.description && <p>{criterion.description}</p>}</div>
                    </div>
                    <fieldset className="result-options"><legend>Değerlendirme sonucu *</legend>
                      {([
                        ['COMPLIANT', '✓', 'Uygun'],
                        ['NON_COMPLIANT', '!', 'Uygun değil'],
                      ] as const).map(([value, icon, label]) => (
                        <label className={`result-option option-${value.toLowerCase()}`} key={value}>
                          <input type="radio" name={`status-${criterion.id}`} value={value}
                            checked={form?.resultStatus === value}
                            disabled={isSubmitted}
                            onChange={() => updateCriterion(criterion.id, {
                              resultStatus: value,
                              publicNote: form?.publicNote.trim()
                                ? form.publicNote
                                : value === 'COMPLIANT'
                                  ? 'Kriter uygun bulundu.'
                                  : 'Kriter uygun bulunmadı.',
                            })} />
                          <span>{icon}</span><strong>{label}</strong>
                        </label>
                      ))}
                    </fieldset>
                    <div className="criterion-notes">
                      <Textarea label="Zabıta iç notu" value={form?.officerNote ?? ''}
                        onChange={(event) => updateCriterion(criterion.id, { officerNote: event.target.value })}
                        maxLength={2000} disabled={isSubmitted} hint="Yalnız yetkili personel görür." placeholder="Denetim gözleminizi yazın..." />
                      <div>
                        <label className="public-toggle"><input type="checkbox"
                          checked={form?.publicVisible ?? false}
                          disabled={isSubmitted}
                          onChange={(event) => updateCriterion(criterion.id, { publicVisible: event.target.checked })} />
                          <span>Vatandaşa açık sonuç</span></label>
                        {form?.publicVisible && <Textarea label="Vatandaş açıklaması" value={form.publicNote}
                          onChange={(event) => updateCriterion(criterion.id, { publicNote: event.target.value })}
                          maxLength={1000} required disabled={isSubmitted} hint="Public portalda görüntülenir." placeholder="Anlaşılır ve kişisel veri içermeyen açıklama..." />}
                      </div>
                    </div>
                  </Card>
                )
              })}</div>}
        </section>

        <div className="form-actions">
          <p>{draft ? `Taslak #${draft.id} · Sürüm ${draft.version}` : 'Henüz kaydedilmedi'}</p>
          <div><Button variant="secondary" onClick={saveDraft} isLoading={isSaving} disabled={criteria.length === 0 || isSubmitted}>Taslağı kaydet</Button>
            <Button variant="success" onClick={handleSubmit} isLoading={isSaving} disabled={criteria.length === 0 || isSubmitted}>{isSubmitted ? 'Denetim gönderildi ✓' : 'Denetimi gönder →'}</Button></div>
        </div>
      </div>
    </main>
  )
}
