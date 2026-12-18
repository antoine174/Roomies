import type { PageResponse } from './listing'

export type AlertSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type AlertStatus = 'OPEN' | 'UNDER_REVIEW' | 'REJECTED' | 'ACTION_TAKEN'
export type AlertTargetType = 'LISTING' | 'ACCOUNT' | 'COMMENT'
export type ReportReasonCategory =
  | 'SCAM_SUSPECTED'
  | 'SPAM'
  | 'HARASSMENT'
  | 'MISLEADING_CONTENT'
  | 'OTHER'
export type ReportStatus = 'PENDING' | 'LINKED_TO_ALERT' | 'RESOLVED' | 'DISMISSED'
export type AlertRejectionReason = 'FALSE_POSITIVE' | 'INSUFFICIENT_EVIDENCE' | 'NO_VIOLATION'
export type AccountRole = 'SEEKER' | 'LISTER' | 'ADMIN'
export type AccountStatus = 'ACTIVE' | 'BANNED_SPAM' | 'BANNED_SCAMMER'
export type BanDesignation = 'SPAM' | 'SCAMMER'
export type AlertSortBy = 'severity' | 'recency'
export type AlertSortDirection = 'ASC' | 'DESC'

/** Mirrors backend com.rommies.dto.ScamAlertListItemDto */
export interface ScamAlert {
  id: number
  targetType: AlertTargetType
  targetId: number
  targetOwnerId: number
  severity: AlertSeverity
  triggerReason: string
  reportCount: number
  status: AlertStatus
  createdAt: string
  updatedAt: string
  targetOwnerAccountStatus?: AccountStatus | null
  resolutionAction: string | null
  hiddenListingsCount: number | null
}

export interface AlertTargetSnapshot {
  targetType: AlertTargetType
  targetId: number
  displayName: string | null
  description: string | null
  ownerId: number | null
  ownerDisplayName: string | null
  ownerRole: AccountRole | null
  price: number | null
  listingType: string | null
  listingStatus: string | null
  addressDetails: string | null
  listingId: number | null
  targetCreatedAt: string | null
}

export interface LinkedAlertReport {
  reportId: number
  reporterId: number
  reporterUsername: string
  reasonCategory: ReportReasonCategory
  details: string | null
  status: ReportStatus
  createdAt: string
}

/** Mirrors backend com.rommies.dto.ScamAlertDetailDto */
export interface ScamAlertDetail extends ScamAlert {
  reviewedBy: number | null
  reviewNote: string | null
  resolvedAt: string | null
  targetSnapshot: AlertTargetSnapshot
  targetOwnerRole: AccountRole | null
  priorAlertCount: number
  reporterCount: number
  linkedReports: LinkedAlertReport[]
}

export interface RejectScamAlertRequest {
  reason: AlertRejectionReason
  comment?: string
}

export interface AlertRejectionResponse {
  alertId: number
  status: AlertStatus
  resolvedAt: string
}

export interface BanAccountRequest {
  designation: BanDesignation
  reason: string
  alertId?: number
}

export interface AccountBanResponse {
  userId: number
  accountStatus: 'BANNED_SPAM' | 'BANNED_SCAMMER'
  bannedAt: string
  hiddenListingsCount: number
  alertId: number | null
}

/** Mirrors backend com.rommies.dto.ScamAlertSummaryDto */
export interface ScamAlertSummary {
  byStatus: Record<AlertStatus, number>
  bySeverity: Record<AlertSeverity, number>
}

export interface AdminAlertsQuery {
  status?: AlertStatus
  severity?: AlertSeverity
  targetType?: AlertTargetType
  page?: number
  size?: number
  sortBy?: AlertSortBy
  sortDirection?: AlertSortDirection
}

export type ScamAlertPage = PageResponse<ScamAlert>
