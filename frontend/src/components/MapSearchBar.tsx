import { useEffect, useRef, useState } from 'react'
import { LocateFixed, MapPin, Search, X } from 'lucide-react'
import { searchPlaces, type PlaceSuggestion } from '../api/geoApi'
import type { GenderRestriction, ListingMapFilters } from '../types/listing'

interface MapSearchBarProps {
  filters: ListingMapFilters
  locating: boolean
  activeAnchorLabel: string | null
  onFiltersChange: (next: ListingMapFilters) => void
  onSelectPlace: (place: PlaceSuggestion) => void
  onClearAnchor: () => void
  onLocateMe: () => void
}

export default function MapSearchBar({
  filters,
  locating,
  activeAnchorLabel,
  onFiltersChange,
  onSelectPlace,
  onClearAnchor,
  onLocateMe,
}: MapSearchBarProps) {
  const [query, setQuery] = useState('')
  const [suggestions, setSuggestions] = useState<PlaceSuggestion[]>([])
  const [searching, setSearching] = useState(false)
  const [geoError, setGeoError] = useState('')
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const trimmed = query.trim()
    if (trimmed.length < 2) {
      setSuggestions([])
      setGeoError('')
      setSearching(false)
      return
    }

    const controller = new AbortController()
    const timer = window.setTimeout(() => {
      setSearching(true)
      searchPlaces(trimmed, controller.signal)
        .then(results => {
          setSuggestions(results)
          setGeoError('')
          setOpen(true)
        })
        .catch(err => {
          if ((err as Error).name === 'AbortError') return
          setSuggestions([])
          setGeoError('Place search timed out')
        })
        .finally(() => {
          if (!controller.signal.aborted) setSearching(false)
        })
    }, 450)

    return () => {
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [query])

  useEffect(() => {
    function handleOutsideClick(e: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handleOutsideClick)
    return () => document.removeEventListener('mousedown', handleOutsideClick)
  }, [])

  function handlePick(place: PlaceSuggestion) {
    setQuery(place.label)
    setOpen(false)
    onSelectPlace(place)
  }

  return (
    <div className="map-toolbar-overlay" ref={containerRef}>
      <div className="map-search-row">
        <div className="map-search-input-wrap">
          <Search size={15} className="map-search-icon" aria-hidden="true" />
          <input
            type="text"
            value={query}
            onChange={e => setQuery(e.target.value)}
            onFocus={() => suggestions.length > 0 && setOpen(true)}
            placeholder="Search area or university…"
            aria-label="Search area or university"
            className="map-search-input"
          />
          {(query || activeAnchorLabel) && (
            <button
              type="button"
              className="map-clear-btn"
              aria-label="Clear search"
              onClick={() => {
                setQuery('')
                setSuggestions([])
                setOpen(false)
                onClearAnchor()
              }}
            >
              <X size={14} />
            </button>
          )}
        </div>

        <button
          type="button"
          className="btn-editorial-ghost btn-sm map-locate-btn"
          onClick={onLocateMe}
          disabled={locating}
          title="Center map on my location"
        >
          <LocateFixed size={14} />
          <span>{locating ? 'Locating…' : 'Near Me'}</span>
        </button>

        <div className="map-filter-pills">
          <select
            aria-label="Max monthly price"
            className="map-filter-select"
            value={filters.maxPrice ?? ''}
            onChange={e =>
              onFiltersChange({
                ...filters,
                maxPrice: e.target.value ? Number(e.target.value) : undefined,
              })
            }
          >
            <option value="">Any price</option>
            <option value="2500">≤ 2,500 EGP</option>
            <option value="4000">≤ 4,000 EGP</option>
            <option value="6000">≤ 6,000 EGP</option>
          </select>

          <select
            aria-label="Gender restriction"
            className="map-filter-select"
            value={filters.genderRestriction ?? ''}
            onChange={e =>
              onFiltersChange({
                ...filters,
                genderRestriction: (e.target.value || undefined) as GenderRestriction | undefined,
              })
            }
          >
            <option value="">Any gender</option>
            <option value="FEMALE">Female</option>
            <option value="MALE">Male</option>
            <option value="ANY">Mixed</option>
          </select>

          <select
            aria-label="Minimum beds"
            className="map-filter-select"
            value={filters.minBeds ?? ''}
            onChange={e =>
              onFiltersChange({
                ...filters,
                minBeds: e.target.value ? Number(e.target.value) : undefined,
              })
            }
          >
            <option value="">Any beds</option>
            <option value="1">1+ bed</option>
            <option value="2">2+ beds</option>
            <option value="3">3+ beds</option>
          </select>
        </div>
      </div>

      {open && (searching || geoError || suggestions.length > 0) && (
        <div className="map-suggestions-menu" role="listbox">
          {searching && <div className="map-suggestion-state mono-caption">Searching…</div>}
          {!searching && geoError && <div className="map-suggestion-state">{geoError}</div>}
          {!searching &&
            !geoError &&
            suggestions.map(place => (
              <button
                key={place.id}
                type="button"
                role="option"
                className="map-suggestion-item"
                onClick={() => handlePick(place)}
              >
                <MapPin size={14} className="map-suggestion-pin" />
                <span className="map-suggestion-text">
                  <strong>{place.label}</strong>
                  {place.sublabel && <small>{place.sublabel}</small>}
                </span>
              </button>
            ))}
        </div>
      )}
    </div>
  )
}
