export type UserRole = 'ADMIN' | 'OFFICER' | 'CITIZEN'
type TokenResponse = { accessToken: string; refreshToken: string; tokenType: string; expiresIn: number }
type JwtPayload = { sub?: string; roles?: UserRole[]; exp?: number }
export type Session = TokenResponse & { user: { email: string; role: UserRole } }
const STORAGE_KEY = 'inspection.session'

function decodePayload(token: string): JwtPayload {
  const encodedPayload = token.split('.')[1]
  if (!encodedPayload) throw new Error('Geçersiz access token')
  const normalized = encodedPayload.replace(/-/g, '+').replace(/_/g, '/')
    .padEnd(Math.ceil(encodedPayload.length / 4) * 4, '=')
  return JSON.parse(atob(normalized)) as JwtPayload
}

export function createSession(tokens: TokenResponse): Session {
  const payload = decodePayload(tokens.accessToken)
  const role = payload.roles?.[0]
  if (!payload.sub || !role) throw new Error('Token kullanıcı bilgisi içermiyor')
  return { ...tokens, user: { email: payload.sub, role } }
}

export function writeSession(session: Session): void {
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session))
}

export function readSession(): Session | null {
  const value = sessionStorage.getItem(STORAGE_KEY)
  if (!value) return null
  try {
    const session = JSON.parse(value) as Session
    const payload = decodePayload(session.accessToken)
    if (!payload.exp || payload.exp * 1000 <= Date.now()) {
      clearSession()
      return null
    }
    return session
  } catch {
    clearSession()
    return null
  }
}

export function clearSession(): void {
  sessionStorage.removeItem(STORAGE_KEY)
}
