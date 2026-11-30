interface HabitIconProps {
  name: string
  category?: string
  size?: number
}

export default function HabitIcon({ name, category, size = 20 }: HabitIconProps) {
  const key = name.toLowerCase()
  const cat = (category || '').toLowerCase()

  const common = {
    width: size,
    height: size,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.5,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
    'aria-hidden': true,
  }

  if (key.includes('early') || key.includes('morning')) {
    return (
      <svg {...common}>
        <path d="M12 3v3" />
        <path d="M5.6 6.6l2.1 2.1" />
        <path d="M18.4 6.6l-2.1 2.1" />
        <path d="M3 16h18" />
        <path d="M7 16a5 5 0 0 1 10 0" />
        <path d="M6 20h12" />
      </svg>
    )
  }

  if (key.includes('night') || key.includes('owl')) {
    return (
      <svg {...common}>
        <path d="M20.5 14.5A8.5 8.5 0 0 1 9.5 3.5a7 7 0 1 0 11 11z" />
        <path d="M17 4v3" />
        <path d="M15.5 5.5h3" />
      </svg>
    )
  }

  if (key.includes('smok')) {
    return (
      <svg {...common}>
        <path d="M4 13c3-6 10-8 16-8-1 7-4 12-11 13" />
        <path d="M4 19c2-3 5-5 9-6" />
        <path d="M3 3l18 18" />
      </svg>
    )
  }

  if (key.includes('study') || key.includes('quiet') && key.includes('study')) {
    return (
      <svg {...common}>
        <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
        <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
        <path d="M8 7h8" />
        <path d="M8 11h5" />
      </svg>
    )
  }

  if (key.includes('clean') || key.includes('organiz')) {
    return (
      <svg {...common}>
        <rect x="3" y="3" width="7" height="7" rx="1" />
        <rect x="14" y="3" width="7" height="7" rx="1" />
        <rect x="3" y="14" width="7" height="7" rx="1" />
        <path d="M14 17.5h7" />
        <path d="M17.5 14v7" />
      </svg>
    )
  }

  if (key.includes('pet') || key.includes('animal')) {
    return (
      <svg {...common}>
        <circle cx="7" cy="8" r="1.6" />
        <circle cx="12" cy="6" r="1.6" />
        <circle cx="17" cy="8" r="1.6" />
        <path d="M7.5 16.5c0-2.5 2-4.5 4.5-4.5s4.5 2 4.5 4.5c0 1.7-1.3 2.5-2.8 2.5-.9 0-1.3-.3-1.7-.3s-.8.3-1.7.3c-1.5 0-2.8-.8-2.8-2.5z" />
      </svg>
    )
  }

  if (key.includes('prayer')) {
    return (
      <svg {...common}>
        <path d="M5 20V11a7 7 0 0 1 14 0v9" />
        <path d="M3 20h18" />
        <path d="M12 7v4" />
        <path d="M9 13h6" />
      </svg>
    )
  }

  if (key.includes('halal') || key.includes('kosher') || key.includes('food')) {
    return (
      <svg {...common}>
        <path d="M4 12h16" />
        <path d="M5 12a7 7 0 0 0 14 0" />
        <path d="M9 19h6" />
        <path d="M9 7c0-1.5 1-2.5 1-3.5" />
        <path d="M14 7c0-1.5 1-2.5 1-3.5" />
      </svg>
    )
  }

  if (key.includes('worship') || key.includes('quiet hours')) {
    return (
      <svg {...common}>
        <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" />
        <path d="M10.3 20a2 2 0 0 0 3.4 0" />
      </svg>
    )
  }

  if (key.includes('fast')) {
    return (
      <svg {...common}>
        <circle cx="12" cy="12" r="8" />
        <path d="M12 8v4l2.5 2.5" />
        <path d="M7 3.5L5 2" />
        <path d="M17 3.5L19 2" />
      </svg>
    )
  }

  if (cat.includes('relig')) {
    return (
      <svg {...common}>
        <path d="M6 20V10a6 6 0 0 1 12 0v10" />
        <path d="M4 20h16" />
      </svg>
    )
  }

  return (
    <svg {...common}>
      <circle cx="12" cy="12" r="8" />
      <polygon points="10 14 11.5 9.5 16 8 14.5 12.5 10 14" />
    </svg>
  )
}
