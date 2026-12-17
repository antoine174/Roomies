import type { PageResponse } from './listing'

export type AlertSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export type AlertStatus = 'OPEN' | 'UNDER_REVIEW' | 'REJECTED' | 'ACTION_TAKEN'
export type AlertTargetType = 'LISTING' | 'ACCOUNT' | 'COMMENT'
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
}

export interface AlertTargetSnapshot {
  targetType: AlertTargetType
  targetId: number
  displayName: string | null
  description: string | null
  ownerId: number | null
  ownerDisplayName: string | null
}

/** Mirrors backend com.rommies.dto.ScamAlertDetailDto */
export interface ScamAlertDetail extends ScamAlert {
  reviewedBy: number | null
  reviewNote: string | null
  resolvedAt: string | null
  targetSnapshot: AlertTargetSnapshot
  reporterCount: number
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
