import { useEffect, useRef, useState } from 'react'
import { Calendar, ChevronLeft, ChevronRight, X } from 'lucide-react'
import './MoveInDatePicker.css'

interface MoveInDatePickerProps {
  id?: string
  value: string
  onChange: (nextValue: string) => void
  placeholder?: string
  helperText?: string
}

const WEEKDAYS = ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'] as const
const MONTHS = [
  'January',
  'February',
  'March',
  'April',
  'May',
  'June',
  'July',
  'August',
  'September',
  'October',
  'November',
  'December',
] as const

const SHORT_MONTHS = [
  'Jan',
  'Feb',
  'Mar',
  'Apr',
  'May',
  'Jun',
  'Jul',
  'Aug',
  'Sep',
  'Oct',
  'Nov',
  'Dec',
] as const

interface CalendarCell {
  iso: string
  day: number
  isCurrentMonth: boolean
}

function toIsoDate(year: number, monthIndex: number, day: number): string {
  const m = String(monthIndex + 1).padStart(2, '0')
  const d = String(day).padStart(2, '0')
  return `${year}-${m}-${d}`
}

function parseIsoDate(iso: string): { year: number; monthIndex: number; day: number } | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso)
  if (!match) return null
  return {
    year: Number(match[1]),
    monthIndex: Number(match[2]) - 1,
    day: Number(match[3]),
  }
}

function formatDisplayDate(iso: string): string {
  const parsed = parseIsoDate(iso)
  if (!parsed) return iso
  return `${SHORT_MONTHS[parsed.monthIndex]} ${parsed.day}, ${parsed.year}`
}

function getTodayIso(): string {
  const now = new Date()
  return toIsoDate(now.getFullYear(), now.getMonth(), now.getDate())
}

function buildMonthGrid(year: number, monthIndex: number): CalendarCell[] {
  const firstDayOfWeek = new Date(year, monthIndex, 1).getDay()
  const daysInMonth = new Date(year, monthIndex + 1, 0).getDate()
  const daysInPrevMonth = new Date(year, monthIndex, 0).getDate()

  const cells: CalendarCell[] = []

  const prevMonthDate = new Date(year, monthIndex - 1, 1)
  const prevYear = prevMonthDate.getFullYear()
  const prevMonth = prevMonthDate.getMonth()
  for (let i = firstDayOfWeek - 1; i >= 0; i--) {
    const day = daysInPrevMonth - i
    cells.push({
      iso: toIsoDate(prevYear, prevMonth, day),
      day,
      isCurrentMonth: false,
    })
  }

  for (let day = 1; day <= daysInMonth; day++) {
    cells.push({
      iso: toIsoDate(year, monthIndex, day),
      day,
      isCurrentMonth: true,
    })
  }

  const nextMonthDate = new Date(year, monthIndex + 1, 1)
  const nextYear = nextMonthDate.getFullYear()
  const nextMonth = nextMonthDate.getMonth()
  let nextDay = 1
  while (cells.length < 42) {
    cells.push({
      iso: toIsoDate(nextYear, nextMonth, nextDay),
      day: nextDay,
      isCurrentMonth: false,
    })
    nextDay++
  }

  return cells
}

export default function MoveInDatePicker({
  id,
  value,
  onChange,
  placeholder = 'Any move-in date',
  helperText,
}: MoveInDatePickerProps) {
  const todayIso = getTodayIso()
  const todayParsed = parseIsoDate(todayIso)!
  const initialParsed = parseIsoDate(value) ?? todayParsed

  const [open, setOpen] = useState(false)
  const [viewYear, setViewYear] = useState(initialParsed.year)
  const [viewMonth, setViewMonth] = useState(initialParsed.monthIndex)
  const containerRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    if (!open) return

    function handleMouseDown(e: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false)
      }
    }

    function handleKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape') {
        setOpen(false)
      }
    }

    document.addEventListener('mousedown', handleMouseDown)
    window.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('mousedown', handleMouseDown)
      window.removeEventListener('keydown', handleKeyDown)
    }
  }, [open])

  function handleToggle() {
    if (!open) {
      const target = parseIsoDate(value) ?? todayParsed
      setViewYear(target.year)
      setViewMonth(target.monthIndex)
    }
    setOpen(prev => !prev)
  }

  function handlePrevMonth() {
    if (viewMonth === 0) {
      setViewYear(prev => prev - 1)
      setViewMonth(11)
    } else {
      setViewMonth(prev => prev - 1)
    }
  }

  function handleNextMonth() {
    if (viewMonth === 11) {
      setViewYear(prev => prev + 1)
      setViewMonth(0)
    } else {
      setViewMonth(prev => prev + 1)
    }
  }

  function handleSelectDay(iso: string) {
    onChange(iso)
    setOpen(false)
  }

  function handleSelectToday() {
    onChange(todayIso)
    setViewYear(todayParsed.year)
    setViewMonth(todayParsed.monthIndex)
    setOpen(false)
  }

  function handleClear() {
    onChange('')
    setOpen(false)
  }

  const cells = buildMonthGrid(viewYear, viewMonth)
  const yearOptions = Array.from({ length: 6 }, (_, idx) => todayParsed.year - 1 + idx)
  if (!yearOptions.includes(viewYear)) {
    yearOptions.push(viewYear)
    yearOptions.sort((a, b) => a - b)
  }

  return (
    <div className="move-in-picker" ref={containerRef}>
      <div className={`move-in-picker-control${open ? ' is-open' : ''}`}>
        <button
          id={id}
          type="button"
          className="move-in-picker-trigger"
          aria-haspopup="dialog"
          aria-expanded={open}
          onClick={handleToggle}
        >
          <Calendar size={15} className="move-in-picker-icon" aria-hidden="true" />
          <span className={`move-in-picker-value${value ? '' : ' is-placeholder'}`}>
            {value ? formatDisplayDate(value) : placeholder}
          </span>
        </button>

        {value && (
          <button
            type="button"
            className="move-in-picker-clear-inline"
            aria-label="Clear move-in date"
            onClick={handleClear}
          >
            <X size={14} />
          </button>
        )}
      </div>

      {helperText && <span className="move-in-picker-hint">{helperText}</span>}

      {open && (
        <div className="move-in-picker-popover" role="dialog" aria-label="Choose move-in date">
          <div className="move-in-picker-head">
            <div className="move-in-picker-month-year">
              <select
                aria-label="Select month"
                className="move-in-picker-select move-in-picker-month-select"
                value={viewMonth}
                onChange={e => setViewMonth(Number(e.target.value))}
              >
                {MONTHS.map((month, idx) => (
                  <option key={month} value={idx}>
                    {month}
                  </option>
                ))}
              </select>

              <select
                aria-label="Select year"
                className="move-in-picker-select move-in-picker-year-select"
                value={viewYear}
                onChange={e => setViewYear(Number(e.target.value))}
              >
                {yearOptions.map(year => (
                  <option key={year} value={year}>
                    {year}
                  </option>
                ))}
              </select>
            </div>

            <div className="move-in-picker-nav">
              <button
                type="button"
                className="move-in-picker-nav-btn"
                aria-label="Previous month"
                onClick={handlePrevMonth}
              >
                <ChevronLeft size={15} />
              </button>
              <button
                type="button"
                className="move-in-picker-nav-btn"
                aria-label="Next month"
                onClick={handleNextMonth}
              >
                <ChevronRight size={15} />
              </button>
            </div>
          </div>

          <div className="move-in-picker-weekdays">
            {WEEKDAYS.map(day => (
              <span key={day} className="move-in-picker-weekday">
                {day}
              </span>
            ))}
          </div>

          <div className="move-in-picker-days">
            {cells.map(cell => {
              const isSelected = value === cell.iso
              const isToday = todayIso === cell.iso
              const classes = [
                'move-in-picker-day',
                !cell.isCurrentMonth ? 'is-outside' : '',
                isToday ? 'is-today' : '',
                isSelected ? 'is-selected' : '',
              ]
                .filter(Boolean)
                .join(' ')

              return (
                <button
                  key={cell.iso}
                  type="button"
                  className={classes}
                  aria-pressed={isSelected}
                  onClick={() => handleSelectDay(cell.iso)}
                >
                  {cell.day}
                </button>
              )
            })}
          </div>

          <div className="move-in-picker-footer">
            <span className="move-in-picker-footer-note">Ready on or before date</span>
            <div className="move-in-picker-footer-actions">
              <button
                type="button"
                className="move-in-picker-foot-btn"
                onClick={handleClear}
              >
                Clear
              </button>
              <button
                type="button"
                className="move-in-picker-foot-btn is-accent"
                onClick={handleSelectToday}
              >
                Today
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}