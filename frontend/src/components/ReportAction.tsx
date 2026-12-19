import { Flag } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import type { ReportFeedbackKind, ReportTargetType } from '../types/report'
import ReportModal from './ReportModal'

interface ReportActionProps {
  targetType: ReportTargetType
  targetId: number
  targetOwnerId: number
  targetLabel?: string
}

const FEEDBACK_MESSAGES: Record<ReportFeedbackKind, string> = {
  success: 'Report submitted. Thank you for helping keep Rommies safe.',
  duplicate: "You've already reported this item.",
  'rate-limit': "You've reached the reporting limit. Please try again later.",
  error: "We couldn't submit your report. Please try again.",
}

export default function ReportAction({
  targetType,
  targetId,
  targetOwnerId,
  targetLabel,
}: ReportActionProps) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [isOpen, setIsOpen] = useState(false)
  const [modalKey, setModalKey] = useState(0)
  const [feedback, setFeedback] = useState<ReportFeedbackKind | null>(null)
  const timeoutRef = useRef<number | null>(null)

  useEffect(() => {
    return () => {
      if (timeoutRef.current !== null) {
        window.clearTimeout(timeoutRef.current)
      }
    }
  }, [])

  function openReport() {
    if (!user) {
      navigate('/login', {
        state: {
          from: `${location.pathname}${location.search}${location.hash}`,
        },
      })
      return
    }
    setIsOpen(true)
  }

  function showFeedback(kind: ReportFeedbackKind) {
    if (timeoutRef.current !== null) {
      window.clearTimeout(timeoutRef.current)
    }
    setFeedback(kind)
    setIsOpen(false)
    if (kind === 'success') {
      setModalKey(key => key + 1)
    }
    timeoutRef.current = window.setTimeout(() => {
      setFeedback(null)
      timeoutRef.current = null
    }, 5000)
  }

  if (user?.id === targetOwnerId) {
    return null
  }

  return (
    <>
      <button
        type="button"
        className="report-action-button"
        aria-label={`Report ${targetLabel || targetType.toLowerCase()}`}
        title="Report"
        onClick={event => {
          event.stopPropagation()
          openReport()
        }}
        onKeyDown={event => event.stopPropagation()}
      >
        <Flag size={14} aria-hidden="true" />
        <span>Report</span>
      </button>
      <ReportModal
        key={modalKey}
        isOpen={isOpen}
        targetType={targetType}
        targetId={targetId}
        targetLabel={targetLabel}
        onClose={() => setIsOpen(false)}
        onFeedback={showFeedback}
      />
      {feedback && (
        <div
          className={`report-toast report-toast-${feedback}`}
          role={feedback === 'success' ? 'status' : 'alert'}
          aria-live={feedback === 'success' ? 'polite' : 'assertive'}
        >
          {FEEDBACK_MESSAGES[feedback]}
        </div>
      )}
    </>
  )
}
