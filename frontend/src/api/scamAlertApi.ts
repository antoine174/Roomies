import { apiRequest } from './client'
import type {
  AdminAlertsQuery,
  AccountBanResponse,
  AlertRejectionResponse,
  BanAccountRequest,
  RejectScamAlertRequest,
  ScamAlertDetail,
  ScamAlertPage,
  ScamAlertSummary,
} from '../types/scamAlert'

/** GET /api/admin/alerts */
export function getAdminAlerts(query: AdminAlertsQuery = {}): Promise<ScamAlertPage> {
  const params = new URLSearchParams()
  if (query.status) params.set('status', query.status)
  if (query.severity) params.set('severity', query.severity)
  if (query.targetType) params.set('targetType', query.targetType)
  if (query.page !== undefined) params.set('page', String(query.page))
  if (query.size !== undefined) params.set('size', String(query.size))
  if (query.sortBy) params.set('sortBy', query.sortBy)
  if (query.sortDirection) params.set('sortDirection', query.sortDirection)
  const search = params.size > 0 ? `?${params.toString()}` : ''
  return apiRequest<ScamAlertPage>(`/api/admin/alerts${search}`)
}

/** GET /api/admin/alerts/summary */
export function getAdminAlertSummary(): Promise<ScamAlertSummary> {
  return apiRequest<ScamAlertSummary>('/api/admin/alerts/summary')
}

/** GET /api/admin/alerts/{id} */
export function getAdminAlert(id: number): Promise<ScamAlertDetail> {
  return apiRequest<ScamAlertDetail>(`/api/admin/alerts/${id}`)
}

/** POST /api/admin/alerts/{id}/reject */
export function rejectAdminAlert(
  id: number,
  request: RejectScamAlertRequest
): Promise<AlertRejectionResponse> {
  return apiRequest<AlertRejectionResponse>(`/api/admin/alerts/${id}/reject`, {
    method: 'POST',
    body: request,
  })
}

/** POST /api/admin/users/{userId}/ban */
export function banAdminUser(
  userId: number,
  request: BanAccountRequest
): Promise<AccountBanResponse> {
  return apiRequest<AccountBanResponse>(`/api/admin/users/${userId}/ban`, {
    method: 'POST',
    body: request,
  })
}
