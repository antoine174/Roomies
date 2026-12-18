import { apiRequest } from './client'
import type {
  AdminVerificationDetailDto,
  AdminVerificationSummaryDto,
} from '../types/adminVerification'

export function getPendingVerifications(): Promise<AdminVerificationSummaryDto[]> {
  return apiRequest<AdminVerificationSummaryDto[]>('/admin/verifications/pending')
}

export function getVerificationDetail(userId: number): Promise<AdminVerificationDetailDto> {
  return apiRequest<AdminVerificationDetailDto>(`/admin/verifications/${userId}`)
}

export function approveListerVerification(userId: number): Promise<AdminVerificationDetailDto> {
  return apiRequest<AdminVerificationDetailDto>(`/admin/verifications/${userId}/approve`, {
    method: 'POST',
  })
}

export function rejectListerVerification(
  userId: number,
  reason?: string
): Promise<AdminVerificationDetailDto> {
  const trimmed = reason?.trim()
  return apiRequest<AdminVerificationDetailDto>(`/admin/verifications/${userId}/reject`, {
    method: 'POST',
    body: trimmed ? { reason: trimmed } : {},
  })
}
