import { createSession } from '../auth/session'
import type { Session } from '../auth/session'

type LoginRequest = { email: string; password: string }
type TokenResponse = { accessToken: string; refreshToken: string; tokenType: string; expiresIn: number }
type ApiErrorResponse = { message?: string; fieldErrors?: Record<string, string> }

export type PageResponse<T> = {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export type PublicBusinessSummary = {
  id: number
  name: string
  categoryName: string
  district: string
  city: string
}

export type PublicBusinessDetail = PublicBusinessSummary & {
  description: string | null
  address: string
  latitude: number | null
  longitude: number | null
  phone: string | null
}

export type PublicInspectionResult = {
  criterionName: string
  resultStatus: 'COMPLIANT' | 'NON_COMPLIANT' | 'NOT_APPLICABLE'
  publicNote: string | null
}

export type PublicInspectionDetail = {
  id: number
  businessId: number
  businessName: string
  inspectionDate: string
  totalScore: number
  aiSummary: string | null
  completedAt: string
  results: PublicInspectionResult[]
}

export type ManagedBusiness = {
  id: number
  name: string
  categoryId: number
  categoryName: string
  address: string
  district: string
  city: string
  active: boolean
}

export type AvailableCriterion = {
  id: number
  name: string
  description: string | null
  weight: number
  global: boolean
  displayOrder: number
}

export type InspectionResultInput = {
  criterionId: number
  resultStatus: 'COMPLIANT' | 'NON_COMPLIANT' | 'NOT_APPLICABLE'
  officerNote: string | null
  publicNote: string | null
  publicVisible: boolean
}

export type InspectionDraft = {
  id: number
  businessId: number
  businessName: string
  status: 'DRAFT'
  inspectionDate: string
  version: number
  results: Array<InspectionResultInput & { id: number; criterionName: string }>
}

export type AdminDashboard = {
  generatedAt: string
  users: { total: number; active: number; citizens: number; officers: number; admins: number }
  businesses: { totalBusinesses: number; activeBusinesses: number; totalCategories: number; activeCategories: number }
  inspections: { total: number; drafts: number; awaitingCompletion: number; completed: number; failed: number; last30Days: number; averageCompletedScore: number | null }
}

export type AdminUser = {
  id: number; firstName: string; lastName: string; email: string
  role: 'CITIZEN' | 'OFFICER' | 'ADMIN'; active: boolean; createdAt: string; updatedAt: string
}

export type AdminCategory = {
  id: number; name: string; description: string | null; active: boolean; createdAt: string; updatedAt: string
}

export type AdminCriterion = {
  id: number; name: string; description: string | null; categoryId: number | null
  categoryName: string | null; global: boolean; weight: number; active: boolean; displayOrder: number
}

export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: Record<string, string>

  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

async function readError(response: Response): Promise<Required<ApiErrorResponse>> {
  try {
    const body = (await response.json()) as ApiErrorResponse
    return {
      message: body.message ?? 'İşlem tamamlanamadı.',
      fieldErrors: body.fieldErrors ?? {},
    }
  } catch {
    return { message: 'Sunucu isteği tamamlayamadı.', fieldErrors: {} }
  }
}

export async function request<T>(path: string, options: RequestInit = {}, accessToken?: string): Promise<T> {
  const headers = new Headers(options.headers)
  headers.set('Accept', 'application/json')
  if (options.body) headers.set('Content-Type', 'application/json')
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)

  const response = await fetch(path, { ...options, headers })
  if (!response.ok) {
    const error = await readError(response)
    throw new ApiError(error.message, response.status, error.fieldErrors)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export async function login(credentials: LoginRequest): Promise<Session> {
  const tokens = await request<TokenResponse>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify(credentials),
  })
  return createSession(tokens)
}

export function getPublicBusinesses(query = ''): Promise<PageResponse<PublicBusinessSummary>> {
  const params = new URLSearchParams({ page: '0', size: '50', sortBy: 'name', direction: 'ASC' })
  if (query.trim()) params.set('query', query.trim())
  return request(`/api/public/businesses?${params}`)
}

export function getPublicBusiness(id: number): Promise<PublicBusinessDetail> {
  return request(`/api/public/businesses/${id}`)
}

export async function getLatestPublicInspection(id: number): Promise<PublicInspectionDetail | null> {
  try {
    return await request(`/api/public/businesses/${id}/inspections/latest`)
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) return null
    throw error
  }
}

export function getManagedBusinesses(accessToken: string): Promise<PageResponse<ManagedBusiness>> {
  return request('/api/businesses?active=true&page=0&size=100&sortBy=name&direction=ASC', {}, accessToken)
}

export function getAvailableCriteria(businessId: number, accessToken: string): Promise<AvailableCriterion[]> {
  return request(`/api/officer/inspections/criteria?businessId=${businessId}`, {}, accessToken)
}

export function createInspectionDraft(
  body: { businessId: number; inspectionDate: string; results: InspectionResultInput[] },
  accessToken: string,
): Promise<InspectionDraft> {
  return request('/api/officer/inspections', {
    method: 'POST',
    body: JSON.stringify(body),
  }, accessToken)
}

export function updateInspectionDraft(
  id: number,
  body: { inspectionDate: string; version: number; results: InspectionResultInput[] },
  accessToken: string,
): Promise<InspectionDraft> {
  return request(`/api/officer/inspections/${id}`, {
    method: 'PUT',
    body: JSON.stringify(body),
  }, accessToken)
}

export function submitInspectionDraft(
  id: number,
  version: number,
  accessToken: string,
): Promise<void> {
  return request(`/api/officer/inspections/${id}/submit`, {
    method: 'POST',
    body: JSON.stringify({ version }),
  }, accessToken)
}

export function getAdminDashboard(token: string): Promise<AdminDashboard> {
  return request('/api/admin/dashboard', {}, token)
}

export function getAdminUsers(token: string, query: string, role: string, active: string, page: number): Promise<PageResponse<AdminUser>> {
  const params = new URLSearchParams({ page: String(page), size: '10', sortBy: 'createdAt', direction: 'DESC' })
  if (query) params.set('query', query)
  if (role) params.set('role', role)
  if (active) params.set('active', active)
  return request(`/api/admin/users?${params}`, {}, token)
}

export function createAdminUser(token: string, body: {
  firstName: string; lastName: string; email: string; password: string; role: string
}): Promise<AdminUser> {
  return request('/api/admin/users', { method: 'POST', body: JSON.stringify(body) }, token)
}

export function toggleAdminUser(token: string, user: AdminUser): Promise<AdminUser> {
  return request(`/api/admin/users/${user.id}`, {
    method: 'PUT',
    body: JSON.stringify({
      firstName: user.firstName, lastName: user.lastName, email: user.email,
      role: user.role, active: !user.active,
    }),
  }, token)
}

export function getAdminCategories(token: string, query = '', active = '', page = 0, size = 10): Promise<PageResponse<AdminCategory>> {
  const params = new URLSearchParams({ page: String(page), size: String(size), sortBy: 'name', direction: 'ASC' })
  if (query) params.set('name', query)
  if (active) params.set('active', active)
  return request(`/api/admin/categories?${params}`, {}, token)
}

export function createAdminCategory(token: string, body: { name: string; description: string }): Promise<AdminCategory> {
  return request('/api/admin/categories', { method: 'POST', body: JSON.stringify(body) }, token)
}

export function deactivateAdminCategory(token: string, id: number): Promise<void> {
  return request(`/api/admin/categories/${id}`, { method: 'DELETE' }, token)
}

export function getAdminCriteria(token: string, query = '', active = '', page = 0): Promise<PageResponse<AdminCriterion>> {
  const params = new URLSearchParams({ page: String(page), size: '10', sortBy: 'displayOrder', direction: 'ASC', scope: 'ALL' })
  if (query) params.set('name', query)
  if (active) params.set('active', active)
  return request(`/api/admin/criteria?${params}`, {}, token)
}

export function createAdminCriterion(token: string, body: {
  name: string; description: string; categoryId: number | null; weight: number; displayOrder: number
}): Promise<AdminCriterion> {
  return request('/api/admin/criteria', { method: 'POST', body: JSON.stringify(body) }, token)
}

export function deactivateAdminCriterion(token: string, id: number): Promise<void> {
  return request(`/api/admin/criteria/${id}`, { method: 'DELETE' }, token)
}

export function getAdminBusinesses(token: string, query = '', active = '', page = 0): Promise<PageResponse<ManagedBusiness>> {
  const params = new URLSearchParams({ page: String(page), size: '10', sortBy: 'name', direction: 'ASC' })
  if (query) params.set('query', query)
  if (active) params.set('active', active)
  return request(`/api/businesses?${params}`, {}, token)
}

export function createAdminBusiness(token: string, body: {
  name: string; description: string; categoryId: number; address: string
  district: string; city: string; phone: string | null; latitude: null; longitude: null
}): Promise<ManagedBusiness> {
  return request('/api/businesses', { method: 'POST', body: JSON.stringify(body) }, token)
}

export function deactivateAdminBusiness(token: string, id: number): Promise<void> {
  return request(`/api/businesses/${id}`, { method: 'DELETE' }, token)
}
