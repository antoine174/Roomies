import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getAdminAlerts, getAdminAlertSummary } from '../api/scamAlertApi'
import Navbar from '../components/Navbar'
import type {
  AlertSeverity,
  AlertSortBy,
  AlertSortDirection,
  AlertStatus,
  AlertTargetType,
  ScamAlert,
  ScamAlertPage,
  ScamAlertSummary,
} from '../types/scamAlert'
import './AdminAlertsPage.css'

const PAGE_SIZE = 12

const STATUSES: AlertStatus[] = ['OPEN', 'UNDER_REVIEW', 'REJECTED', 'ACTION_TAKEN']
const SEVERITIES: AlertSeverity[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']
const TARGET_TYPES: AlertTargetType[] = ['LISTING', 'ACCOUNT', 'COMMENT']

function formatLabel(value: string): string {
  return value.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, char => char.toUpperCase())
}

function formatDate(value: string): string {
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? value : parsed.toLocaleString()
}

function getStatusLabel(alert: ScamAlert): string {
  if (alert.status === 'ACTION_TAKEN') {
    if (alert.targetOwnerAccountStatus === 'BANNED_SPAM') return 'SPAM BANNED'
    if (alert.targetOwnerAccountStatus === 'BANNED_SCAMMER') return 'SCAMMER BANNED'
  }
  return formatLabel(alert.status)
}

function getErrorMessage(error: unknown): string {
  if (!(error instanceof Error)) return 'Something went wrong. Please try again.'
  const status = 'status' in error && typeof error.status === 'number' ? error.status : undefined
  if (status === 401) return 'Your session has expired. Sign in again.'
  if (status === 403) return 'Your account cannot access admin alerts.'
  try {
    const parsed: unknown = JSON.parse(error.message)
    if (typeof parsed === 'object' && parsed !== null) {
      const body = parsed as { error?: unknown; message?: unknown }
      if (typeof body.message === 'string') return body.message
      if (typeof body.error === 'string') return body.error
    }
  } catch {
    return error.message
  }
  return error.message
}

function AlertBadges({ alert }: { alert: ScamAlert }) {
  return (
    <div className="alerts-badges">
      <span className={`alerts-severity alerts-severity--${alert.severity.toLowerCase()}`}>
        {formatLabel(alert.severity)}
      </span>
      <span className={`alerts-status alerts-status--${alert.status.toLowerCase()}`}>
        {getStatusLabel(alert)}
      </span>
      {alert.status === 'ACTION_TAKEN' && alert.hiddenListingsCount !== null && (
        <span className="alerts-hidden-summary">
          {alert.hiddenListingsCount} active listing{alert.hiddenListingsCount === 1 ? '' : 's'} hidden
        </span>
      )}
    </div>
  )
}

export default function AdminAlertsPage() {
  const [status, setStatus] = useState<AlertStatus | ''>('')
  const [severity, setSeverity] = useState<AlertSeverity | ''>('')
  const [targetType, setTargetType] = useState<AlertTargetType | ''>('')
  const [sortBy, setSortBy] = useState<AlertSortBy>('recency')
  const [sortDirection, setSortDirection] = useState<AlertSortDirection>('DESC')
  const [page, setPage] = useState(0)
  const [pageData, setPageData] = useState<ScamAlertPage | null>(null)
  const [summary, setSummary] = useState<ScamAlertSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [summaryLoading, setSummaryLoading] = useState(true)
  const [error, setError] = useState('')
  const [summaryError, setSummaryError] = useState('')
  const [reloadList, setReloadList] = useState(0)
  const [reloadSummary, setReloadSummary] = useState(0)

  useEffect(() => {
    let active = true
    getAdminAlertSummary()
      .then(data => {
        if (!active) return
        setSummary(data)
        setSummaryError('')
      })
      .catch(cause => {
        if (!active) return
        setSummaryError(getErrorMessage(cause))
      })
      .finally(() => {
        if (active) setSummaryLoading(false)
      })
    return () => {
      active = false
    }
  }, [reloadSummary])

  useEffect(() => {
    let active = true
    let changingPage = false
    getAdminAlerts({
      status: status || undefined,
      severity: severity || undefined,
      targetType: targetType || undefined,
      page,
      size: PAGE_SIZE,
      sortBy,
      sortDirection,
    })
      .then(data => {
        if (!active) return
        if (page > 0 && data.content.length === 0) {
          changingPage = true
          setPage(Math.max(0, data.totalPages - 1))
          return
        }
        setPageData(data)
        setError('')
      })
      .catch(cause => {
        if (!active) return
        setError(getErrorMessage(cause))
      })
      .finally(() => {
        if (active && !changingPage) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [status, severity, targetType, sortBy, sortDirection, page, reloadList])

  function resetPage() {
    setLoading(true)
    setError('')
    setPageData(null)
    setPage(0)
  }

  function retryList() {
    setLoading(true)
    setError('')
    setPageData(null)
    setReloadList(current => current + 1)
  }

  function changePage(nextPage: number) {
    setLoading(true)
    setError('')
    setPageData(null)
    setPage(nextPage)
  }

  function retrySummary() {
    setSummaryLoading(true)
    setSummaryError('')
    setReloadSummary(current => current + 1)
  }

  const alerts = pageData?.content ?? []
  const totalPages = pageData?.totalPages ?? 0
  const openCount = summary?.byStatus.OPEN ?? 0
  const criticalCount = summary?.bySeverity.CRITICAL ?? 0

  return (
    <div className="page-shell">
      <Navbar />
      <main className="page-container admin-alerts-page">
        <section className="page-header-card">
          <div className="page-header-row">
            <div>
              <span className="eyebrow">ADMIN // MODERATION</span>
              <h1 className="page-title">Scam Alerts</h1>
              <p className="page-subtitle">
                Review reports consolidated around potentially unsafe listings, accounts, and comments.
              </p>
            </div>
            <Link to="/admin/listings" className="btn-editorial-ghost btn-sm">
              Review listings
            </Link>
          </div>
          <div className="alerts-metrics" aria-live="polite">
            <article className="alerts-metric">
              <span className="mono-caption">OPEN ALERTS</span>
              {summaryLoading ? (
                <span className="alerts-metric-skeleton" aria-label="Loading open alerts" />
              ) : summaryError ? (
                <strong aria-label="Summary unavailable">—</strong>
              ) : (
                <strong>{openCount}</strong>
              )}
            </article>
            <article className="alerts-metric alerts-metric--critical">
              <span className="mono-caption">CRITICAL</span>
              {summaryLoading ? (
                <span className="alerts-metric-skeleton" aria-label="Loading critical alerts" />
              ) : summaryError ? (
                <strong aria-label="Summary unavailable">—</strong>
              ) : (
                <strong>{criticalCount}</strong>
              )}
            </article>
          </div>
          {summaryError && (
            <div className="editorial-alert is-error alerts-summary-error" role="alert">
              <span>Summary unavailable: {summaryError}</span>
              <button type="button" className="btn-editorial-ghost btn-sm" onClick={retrySummary}>
                Retry
              </button>
            </div>
          )}
        </section>

        <section className="surface-card alerts-filters" aria-label="Alert filters">
          <label className="alerts-filter">
            <span>Status</span>
            <select
              value={status}
              onChange={event => {
                setStatus(event.target.value as AlertStatus | '')
                resetPage()
              }}
            >
              <option value="">All statuses</option>
              {STATUSES.map(value => (
                <option key={value} value={value}>{formatLabel(value)}</option>
              ))}
            </select>
          </label>
          <label className="alerts-filter">
            <span>Severity</span>
            <select
              value={severity}
              onChange={event => {
                setSeverity(event.target.value as AlertSeverity | '')
                resetPage()
              }}
            >
              <option value="">All severities</option>
              {SEVERITIES.map(value => (
                <option key={value} value={value}>{formatLabel(value)}</option>
              ))}
            </select>
          </label>
          <label className="alerts-filter">
            <span>Target type</span>
            <select
              value={targetType}
              onChange={event => {
                setTargetType(event.target.value as AlertTargetType | '')
                resetPage()
              }}
            >
              <option value="">All targets</option>
              {TARGET_TYPES.map(value => (
                <option key={value} value={value}>{formatLabel(value)}</option>
              ))}
            </select>
          </label>
          <label className="alerts-filter">
            <span>Sort by</span>
            <select
              value={sortBy}
              onChange={event => {
                setSortBy(event.target.value as AlertSortBy)
                resetPage()
              }}
            >
              <option value="recency">Most recent</option>
              <option value="severity">Severity</option>
            </select>
          </label>
          <label className="alerts-filter">
            <span>Order</span>
            <select
              value={sortDirection}
              onChange={event => {
                setSortDirection(event.target.value as AlertSortDirection)
                resetPage()
              }}
            >
              <option value="DESC">Descending</option>
              <option value="ASC">Ascending</option>
            </select>
          </label>
        </section>

        {error && (
          <div className="editorial-alert is-error alerts-error" role="alert">
            <span>Could not load alerts: {error}</span>
            <button type="button" className="btn-editorial-ghost btn-sm" onClick={retryList}>
              Retry
            </button>
          </div>
        )}

        {loading ? (
          <div className="surface-card alerts-skeletons" role="status" aria-label="Loading alerts">
            {Array.from({ length: 5 }, (_, index) => (
              <div className="alerts-skeleton-row" key={index}>
                <span />
                <span />
                <span />
                <span />
              </div>
            ))}
          </div>
        ) : error && !pageData ? null : alerts.length === 0 ? (
          <div className="empty-box">
            <span className="eyebrow">NOTHING TO REVIEW</span>
            <h2>No alerts found</h2>
            <p>Try changing or clearing the filters to see more alerts.</p>
            {(status || severity || targetType) && (
              <button
                type="button"
                className="btn-editorial-ghost btn-sm"
                onClick={() => {
                  setStatus('')
                  setSeverity('')
                  setTargetType('')
                  setPage(0)
                }}
              >
                Clear filters
              </button>
            )}
          </div>
        ) : (
          <>
            <div className="alerts-results-meta">
              <span className="mono-caption">
                {pageData?.totalElements ?? alerts.length} ALERT
                {(pageData?.totalElements ?? alerts.length) === 1 ? '' : 'S'} · PAGE {page + 1} OF{' '}
                {Math.max(totalPages, 1)}
              </span>
            </div>

            <div className="alerts-table-scroll">
              <table className="alerts-table">
                <thead>
                  <tr>
                    <th scope="col">Alert</th>
                    <th scope="col">Target</th>
                    <th scope="col">Severity / status</th>
                    <th scope="col">Reports</th>
                    <th scope="col">Submitted</th>
                    <th scope="col"><span className="sr-only">Review</span></th>
                  </tr>
                </thead>
                <tbody>
                  {alerts.map(alert => (
                    <tr key={alert.id}>
                      <td><span className="alerts-id">#{alert.id}</span></td>
                      <td>
                        <strong>{formatLabel(alert.targetType)}</strong>
                        <span className="alerts-target-id">ID {alert.targetId}</span>
                      </td>
                      <td><AlertBadges alert={alert} /></td>
                      <td>{alert.reportCount}</td>
                      <td>{formatDate(alert.createdAt)}</td>
                      <td>
                        <Link className="alerts-review-link" to={`/admin/alerts/${alert.id}`}>
                          Review <span aria-hidden="true">→</span>
                        </Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="alerts-cards">
              {alerts.map(alert => (
                <article className="alerts-card" key={alert.id}>
                  <div className="alerts-card-head">
                    <span className="alerts-id">ALERT #{alert.id}</span>
                    <AlertBadges alert={alert} />
                  </div>
                  <div className="alerts-card-target">
                    <strong>{formatLabel(alert.targetType)} #{alert.targetId}</strong>
                    <span>{alert.reportCount} report{alert.reportCount === 1 ? '' : 's'}</span>
                  </div>
                  <div className="alerts-card-foot">
                    <span className="mono-caption">{formatDate(alert.createdAt)}</span>
                    <Link className="alerts-review-link" to={`/admin/alerts/${alert.id}`}>
                      Review alert <span aria-hidden="true">→</span>
                    </Link>
                  </div>
                </article>
              ))}
            </div>

            {totalPages > 1 && (
              <nav className="pagination-bar" aria-label="Alert pages">
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={page === 0}
                  onClick={() => changePage(Math.max(0, page - 1))}
                >
                  ← Previous
                </button>
                <span className="mono-caption">Page {page + 1} of {totalPages}</span>
                <button
                  type="button"
                  className="btn-editorial-ghost btn-sm"
                  disabled={page + 1 >= totalPages}
                  onClick={() => changePage(page + 1)}
                >
                  Next →
                </button>
              </nav>
            )}
          </>
        )}
      </main>
    </div>
  )
}
