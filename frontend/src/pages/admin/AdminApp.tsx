import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  ApiError,
  createAdminBusiness,
  createAdminCategory,
  createAdminCriterion,
  createAdminUser,
  deactivateAdminBusiness,
  deactivateAdminCategory,
  deactivateAdminCriterion,
  getAdminBusinesses,
  getAdminCategories,
  getAdminCriteria,
  getAdminDashboard,
  getAdminUsers,
  toggleAdminUser,
} from '../../api/client'
import type {
  AdminCategory,
  AdminCriterion,
  AdminDashboard,
  AdminUser,
  ManagedBusiness,
  PageResponse,
} from '../../api/client'
import type { Session } from '../../auth/session'
import { Badge } from '../../components/ui/Badge'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { EmptyState } from '../../components/ui/EmptyState'
import { Input } from '../../components/ui/Input'
import { Loading } from '../../components/ui/Loading'
import { Modal } from '../../components/ui/Modal'
import { PageHeader } from '../../components/ui/PageHeader'
import { Select } from '../../components/ui/Select'
import { Textarea } from '../../components/ui/Textarea'
import './admin.css'

type Section = 'dashboard' | 'users' | 'categories' | 'criteria' | 'businesses'
type Resource = AdminUser | AdminCategory | AdminCriterion | ManagedBusiness

const sectionInfo: Record<Exclude<Section, 'dashboard'>, { title: string; description: string; button: string }> = {
  users: { title: 'Kullanıcı yönetimi', description: 'Personel ve vatandaş hesaplarını yönetin.', button: 'Yeni kullanıcı' },
  categories: { title: 'İşletme kategorileri', description: 'İşletmeleri sınıflandıran kategorileri yönetin.', button: 'Yeni kategori' },
  criteria: { title: 'Denetim kriterleri', description: 'Global ve kategoriye özel kontrol maddelerini yönetin.', button: 'Yeni kriter' },
  businesses: { title: 'İşletme yönetimi', description: 'Denetim kapsamındaki işletmeleri yönetin.', button: 'Yeni işletme' },
}

function roleLabel(role: AdminUser['role']) {
  return { ADMIN: 'Yönetici', OFFICER: 'Zabıta', CITIZEN: 'Vatandaş' }[role]
}

function Pagination({ page, totalPages, onChange }: { page: number; totalPages: number; onChange: (page: number) => void }) {
  if (totalPages <= 1) return null
  return (
    <div className="admin-pagination">
      <Button variant="secondary" disabled={page === 0} onClick={() => onChange(page - 1)}>← Önceki</Button>
      <span>Sayfa {page + 1} / {totalPages}</span>
      <Button variant="secondary" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Sonraki →</Button>
    </div>
  )
}

function DashboardPage({ token }: { token: string }) {
  const [data, setData] = useState<AdminDashboard | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    getAdminDashboard(token).then(setData).catch(() => setError('Dashboard metrikleri yüklenemedi.'))
  }, [token])

  return (
    <>
      <PageHeader eyebrow="YÖNETİM MERKEZİ" title="Genel bakış" description="Sistemin güncel kullanım ve denetim özeti." />
      {error && <Alert tone="danger">{error}</Alert>}
      {!data && !error ? <Loading label="Dashboard metrikleri yükleniyor…" /> : data && (
        <>
          <div className="admin-metrics">
            <Card><span className="metric-symbol">♙</span><p>Aktif kullanıcı<strong>{data.users.active}</strong><small>Toplam {data.users.total} hesap</small></p></Card>
            <Card><span className="metric-symbol">▦</span><p>Aktif işletme<strong>{data.businesses.activeBusinesses}</strong><small>{data.businesses.activeCategories} aktif kategori</small></p></Card>
            <Card><span className="metric-symbol">✓</span><p>Tamamlanan<strong>{data.inspections.completed}</strong><small>Son 30 gün: {data.inspections.last30Days}</small></p></Card>
            <Card><span className="metric-symbol">◎</span><p>Ortalama puan<strong>{data.inspections.averageCompletedScore?.toFixed(1) ?? '—'}</strong><small>10 üzerinden</small></p></Card>
          </div>
          <div className="admin-overview-grid">
            <Card className="overview-card"><h2>Kullanıcı dağılımı</h2>
              <div className="overview-rows"><p><span>Vatandaş</span><strong>{data.users.citizens}</strong></p><p><span>Zabıta</span><strong>{data.users.officers}</strong></p><p><span>Yönetici</span><strong>{data.users.admins}</strong></p></div>
            </Card>
            <Card className="overview-card"><h2>Denetim durumları</h2>
              <div className="overview-rows"><p><span>Taslak</span><Badge tone="neutral">{data.inspections.drafts}</Badge></p><p><span>Puanlama bekleyen</span><Badge tone="warning">{data.inspections.awaitingCompletion}</Badge></p><p><span>Başarısız</span><Badge tone="danger">{data.inspections.failed}</Badge></p></div>
            </Card>
          </div>
        </>
      )}
    </>
  )
}

const initialForm = {
  firstName: '', lastName: '', email: '', password: '', role: 'OFFICER',
  name: '', description: '', categoryId: '', weight: '1', displayOrder: '0',
  address: '', district: '', city: 'Gaziantep', phone: '',
}

function ResourcePage({ section, token }: { section: Exclude<Section, 'dashboard'>; token: string }) {
  const [pageData, setPageData] = useState<PageResponse<Resource> | null>(null)
  const [categories, setCategories] = useState<AdminCategory[]>([])
  const [query, setQuery] = useState('')
  const [role, setRole] = useState('')
  const [active, setActive] = useState('')
  const [page, setPage] = useState(0)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState(initialForm)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [isSaving, setIsSaving] = useState(false)
  const [pendingStatus, setPendingStatus] = useState<Resource | null>(null)
  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null)
  const closeStatusModal = useCallback(() => setPendingStatus(null), [])

  const load = useCallback(async () => {
    setIsLoading(true)
    setLoadError('')
    try {
      const response = section === 'users'
        ? await getAdminUsers(token, query, role, active, page)
        : section === 'categories'
          ? await getAdminCategories(token, query, active, page)
          : section === 'criteria'
            ? await getAdminCriteria(token, query, active, page)
            : await getAdminBusinesses(token, query, active, page)
      setPageData(response as PageResponse<Resource>)
    } catch {
      setPageData(null)
      setLoadError('Kayıtlar yüklenemedi. Lütfen tekrar deneyin.')
    } finally {
      setIsLoading(false)
    }
  }, [active, page, query, role, section, token])

  useEffect(() => {
    const timer = window.setTimeout(load, 250)
    return () => window.clearTimeout(timer)
  }, [load])

  useEffect(() => {
    if (section === 'criteria' || section === 'businesses') {
      getAdminCategories(token, '', 'true', 0, 100).then((result) => setCategories(result.content))
    }
  }, [section, token])

  function field(name: keyof typeof form, value: string) {
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => {
      if (!current[name]) return current
      const next = { ...current }
      delete next[name]
      return next
    })
  }

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    setIsSaving(true)
    setMessage(null)
    setFieldErrors({})
    try {
      if (section === 'users') {
        await createAdminUser(token, {
          firstName: form.firstName, lastName: form.lastName, email: form.email,
          password: form.password, role: form.role,
        })
      } else if (section === 'categories') {
        await createAdminCategory(token, { name: form.name, description: form.description })
      } else if (section === 'criteria') {
        await createAdminCriterion(token, {
          name: form.name, description: form.description,
          categoryId: form.categoryId ? Number(form.categoryId) : null,
          weight: Number(form.weight), displayOrder: Number(form.displayOrder),
        })
      } else {
        await createAdminBusiness(token, {
          name: form.name, description: form.description, categoryId: Number(form.categoryId),
          address: form.address, district: form.district, city: form.city,
          phone: form.phone || null, latitude: null, longitude: null,
        })
      }
      setForm(initialForm)
      setFieldErrors({})
      setShowForm(false)
      setMessage({ type: 'success', text: 'Kayıt başarıyla oluşturuldu.' })
      await load()
    } catch (error) {
      if (error instanceof ApiError) setFieldErrors(error.fieldErrors)
      setMessage({ type: 'error', text: error instanceof ApiError ? error.message : 'Kayıt oluşturulamadı.' })
    } finally {
      setIsSaving(false)
    }
  }

  async function handleStatus(resource: Resource) {
    setMessage(null)
    setIsUpdatingStatus(true)
    try {
      if (section === 'users') await toggleAdminUser(token, resource as AdminUser)
      else if (section === 'categories') await deactivateAdminCategory(token, resource.id)
      else if (section === 'criteria') await deactivateAdminCriterion(token, resource.id)
      else await deactivateAdminBusiness(token, resource.id)
      setMessage({ type: 'success', text: section === 'users' ? 'Kullanıcı durumu güncellendi.' : 'Kayıt pasif yapıldı.' })
      setPendingStatus(null)
      await load()
    } catch (error) {
      setMessage({ type: 'error', text: error instanceof ApiError ? error.message : 'İşlem tamamlanamadı.' })
    } finally {
      setIsUpdatingStatus(false)
    }
  }

  function resourceName(resource: Resource) {
    if ('firstName' in resource) return `${resource.firstName} ${resource.lastName}`
    return resource.name
  }

  function renderCells(resource: Resource) {
    if (section === 'users') {
      const user = resource as AdminUser
      return <><td data-label="Kullanıcı"><strong>{user.firstName} {user.lastName}</strong><small>{user.email}</small></td><td data-label="Rol"><Badge tone="info">{roleLabel(user.role)}</Badge></td><td data-label="Durum"><Badge tone={user.active ? 'success' : 'neutral'}>{user.active ? 'Aktif' : 'Pasif'}</Badge></td></>
    }
    if (section === 'categories') {
      const category = resource as AdminCategory
      return <><td data-label="Kategori"><strong>{category.name}</strong><small>{category.description || 'Açıklama yok'}</small></td><td data-label="Kapsam">İşletme kategorisi</td><td data-label="Durum"><Badge tone={category.active ? 'success' : 'neutral'}>{category.active ? 'Aktif' : 'Pasif'}</Badge></td></>
    }
    if (section === 'criteria') {
      const criterion = resource as AdminCriterion
      return <><td data-label="Kriter"><strong>{criterion.name}</strong><small>{criterion.description || 'Açıklama yok'}</small></td><td data-label="Kapsam"><Badge tone={criterion.global ? 'info' : 'neutral'}>{criterion.global ? 'Global' : criterion.categoryName}</Badge></td><td data-label="Ağırlık">{criterion.weight}</td><td data-label="Durum"><Badge tone={criterion.active ? 'success' : 'neutral'}>{criterion.active ? 'Aktif' : 'Pasif'}</Badge></td></>
    }
    const business = resource as ManagedBusiness
    return <><td data-label="İşletme"><strong>{business.name}</strong><small>{business.address}</small></td><td data-label="Kategori">{business.categoryName}</td><td data-label="Konum">{business.district}, {business.city}</td><td data-label="Durum"><Badge tone={business.active ? 'success' : 'neutral'}>{business.active ? 'Aktif' : 'Pasif'}</Badge></td></>
  }

  const columns = section === 'criteria' || section === 'businesses' ? 5 : 4
  return (
    <>
      <PageHeader eyebrow="YÖNETİM" title={sectionInfo[section].title} description={sectionInfo[section].description}
        action={<Button onClick={() => setShowForm((visible) => !visible)}>{showForm ? 'Formu kapat' : `+ ${sectionInfo[section].button}`}</Button>} />
      {loadError && <Alert tone="danger">{loadError}</Alert>}
      {message && <Alert tone={message.type === 'error' ? 'danger' : 'success'}>{message.text}</Alert>}
      {showForm && <Card className="admin-create-card"><h2>{sectionInfo[section].button}</h2>
        <form className="admin-create-form" onSubmit={handleCreate}>
          {section === 'users' && <><Input name="firstName" label="Ad" error={fieldErrors.firstName} value={form.firstName} onChange={(event) => field('firstName', event.target.value)} required /><Input name="lastName" label="Soyad" error={fieldErrors.lastName} value={form.lastName} onChange={(event) => field('lastName', event.target.value)} required /><Input name="email" label="E-posta" type="email" error={fieldErrors.email} value={form.email} onChange={(event) => field('email', event.target.value)} required /><Input name="password" label="Geçici parola" type="password" minLength={8} error={fieldErrors.password} value={form.password} onChange={(event) => field('password', event.target.value)} required /><Select name="role" label="Rol" error={fieldErrors.role} value={form.role} onChange={(event) => field('role', event.target.value)}><option value="OFFICER">Zabıta</option><option value="ADMIN">Yönetici</option><option value="CITIZEN">Vatandaş</option></Select></>}
          {section !== 'users' && <><Input name="name" label={section === 'businesses' ? 'İşletme adı' : section === 'criteria' ? 'Kriter adı' : 'Kategori adı'} error={fieldErrors.name} value={form.name} onChange={(event) => field('name', event.target.value)} required /><Textarea name="description" label="Açıklama" error={fieldErrors.description} value={form.description} onChange={(event) => field('description', event.target.value)} /></>}
          {(section === 'criteria' || section === 'businesses') && <Select name="categoryId" label="Kategori" error={fieldErrors.categoryId} value={form.categoryId} onChange={(event) => field('categoryId', event.target.value)} required={section === 'businesses'}><option value="">{section === 'criteria' ? 'Global kriter' : 'Kategori seçin'}</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}</Select>}
          {section === 'criteria' && <><Input name="weight" label="Ağırlık" type="number" min=".01" step=".01" error={fieldErrors.weight} value={form.weight} onChange={(event) => field('weight', event.target.value)} required /><Input name="displayOrder" label="Görüntüleme sırası" type="number" min="0" error={fieldErrors.displayOrder} value={form.displayOrder} onChange={(event) => field('displayOrder', event.target.value)} required /></>}
          {section === 'businesses' && <><Input name="address" label="Adres" error={fieldErrors.address} value={form.address} onChange={(event) => field('address', event.target.value)} required /><Input name="district" label="İlçe" error={fieldErrors.district} value={form.district} onChange={(event) => field('district', event.target.value)} required /><Input name="city" label="Şehir" error={fieldErrors.city} value={form.city} onChange={(event) => field('city', event.target.value)} required /><Input name="phone" label="Telefon" error={fieldErrors.phone} value={form.phone} onChange={(event) => field('phone', event.target.value)} /></>}
          <div className="admin-form-action"><Button type="submit" isLoading={isSaving}>Kaydet</Button></div>
        </form>
      </Card>}
      <Card className="admin-table-card">
        <div className="admin-filters"><Input label="Arama" placeholder="Kayıtlarda ara..." value={query} onChange={(event) => { setQuery(event.target.value); setPage(0) }} />
          {section === 'users' && <Select label="Rol" value={role} onChange={(event) => { setRole(event.target.value); setPage(0) }}><option value="">Tüm roller</option><option value="ADMIN">Yönetici</option><option value="OFFICER">Zabıta</option><option value="CITIZEN">Vatandaş</option></Select>}
          <Select label="Durum" value={active} onChange={(event) => { setActive(event.target.value); setPage(0) }}><option value="">Tümü</option><option value="true">Aktif</option><option value="false">Pasif</option></Select>
        </div>
        <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>{section === 'users' ? 'Kullanıcı' : section === 'categories' ? 'Kategori' : section === 'criteria' ? 'Kriter' : 'İşletme'}</th><th>{section === 'users' ? 'Rol' : section === 'criteria' ? 'Kapsam' : section === 'businesses' ? 'Kategori' : 'Tür'}</th>{columns === 5 && <th>{section === 'criteria' ? 'Ağırlık' : 'Konum'}</th>}<th>Durum</th><th>İşlem</th></tr></thead>
          <tbody>{isLoading ? <tr><td colSpan={columns}><Loading label="Kayıtlar yükleniyor…" /></td></tr> : loadError || !pageData ? <tr><td colSpan={columns}><EmptyState icon="!" title="Kayıtlar gösterilemiyor" description="Bağlantıyı kontrol edip filtreyi yeniden seçerek tekrar deneyin." /></td></tr> : pageData.content.length === 0 ? <tr><td colSpan={columns}><EmptyState icon="⌕" title="Kayıt bulunamadı" description="Arama veya filtre seçimini değiştirerek tekrar deneyin." /></td></tr> : pageData.content.map((resource) => {
            const isActive = 'active' in resource && resource.active
            return <tr key={resource.id}>{renderCells(resource)}<td data-label="İşlem"><Button variant={isActive ? 'danger' : 'secondary'} disabled={section !== 'users' && !isActive} onClick={() => setPendingStatus(resource)}>{section === 'users' ? (isActive ? 'Pasif yap' : 'Aktif yap') : 'Pasif yap'}</Button></td></tr>
          })}</tbody></table></div>
        {pageData && <Pagination page={page} totalPages={pageData.totalPages} onChange={setPage} />}
      </Card>
      <Modal open={Boolean(pendingStatus)}
        title={pendingStatus && 'active' in pendingStatus && pendingStatus.active ? 'Kaydı pasif yap' : 'Kullanıcıyı aktif yap'}
        confirmLabel={pendingStatus && 'active' in pendingStatus && pendingStatus.active ? 'Pasif yap' : 'Aktif yap'}
        confirmVariant={pendingStatus && 'active' in pendingStatus && pendingStatus.active ? 'danger' : 'primary'}
        isConfirming={isUpdatingStatus}
        onClose={closeStatusModal}
        onConfirm={() => pendingStatus && handleStatus(pendingStatus)}>
        <p><strong>{pendingStatus ? resourceName(pendingStatus) : ''}</strong> için bu durum değişikliğini onaylıyor musunuz? Kayıt fiziksel olarak silinmez.</p>
      </Modal>
    </>
  )
}

export function AdminApp({ session, onLogout }: { session: Session; onLogout: () => void }) {
  const [drawerOpen, setDrawerOpen] = useState(false)
  const pathSection = window.location.pathname.split('/')[2] as Section | undefined
  const section: Section = pathSection && ['users','categories','criteria','businesses'].includes(pathSection) ? pathSection : 'dashboard'
  const nav = [
    ['dashboard', '⌂', 'Genel Bakış'], ['users', '♙', 'Kullanıcılar'],
    ['categories', '▦', 'Kategoriler'], ['criteria', '✓', 'Kriterler'], ['businesses', '⌖', 'İşletmeler'],
  ] as const

  return (
    <main className="admin-shell">
      <header className="admin-mobile-header"><button onClick={() => setDrawerOpen(true)} aria-label="Menüyü aç">☰</button><strong>GBB Yönetim</strong><button onClick={onLogout}>Çıkış</button></header>
      {drawerOpen && <button className="admin-overlay" aria-label="Menüyü kapat" onClick={() => setDrawerOpen(false)} />}
      <aside className={`admin-sidebar ${drawerOpen ? 'drawer-open' : ''}`}>
        <div className="admin-brand"><span>GBB</span><div><strong>Gaziantep Büyükşehir</strong><small>Denetim Yönetimi</small></div></div>
        <nav>{nav.map(([key, icon, label]) => <a key={key} className={section === key ? 'active' : ''} href={key === 'dashboard' ? '/admin' : `/admin/${key}`}><span>{icon}</span>{label}</a>)}</nav>
        <div className="admin-profile"><span>{session.user.email.charAt(0).toUpperCase()}</span><div><strong>{session.user.email}</strong><small>Yönetici</small></div></div>
        <Button variant="ghost" onClick={onLogout}>← Güvenli çıkış</Button>
      </aside>
      <section className="admin-content">
        {section === 'dashboard' ? <DashboardPage token={session.accessToken} /> : <ResourcePage section={section} token={session.accessToken} />}
      </section>
    </main>
  )
}
