import { apiRequest } from './client'
import type { CreateReportRequest, ReportSubmissionResponse } from '../types/report'

/** POST /api/reports */
export function submitReport(request: CreateReportRequest): Promise<ReportSubmissionResponse> {
  return apiRequest<ReportSubmissionResponse>('/api/reports', {
    method: 'POST',
    body: request,
  })
}
