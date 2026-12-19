export type ReportTargetType = 'LISTING' | 'ACCOUNT' | 'COMMENT'

export type ReportReasonCategory =
  | 'SCAM_SUSPECTED'
  | 'SPAM'
  | 'HARASSMENT'
  | 'MISLEADING_CONTENT'
  | 'OTHER'

export interface CreateReportRequest {
  targetType: ReportTargetType
  targetId: number
  reasonCategory: ReportReasonCategory
  details?: string
}

export interface ReportSubmissionResponse {
  reportId: number
  createdAt: string
}

export type ReportFeedbackKind = 'success' | 'duplicate' | 'rate-limit' | 'error'
