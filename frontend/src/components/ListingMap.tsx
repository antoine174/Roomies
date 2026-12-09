import { useEffect } from 'react'
import { MapContainer, Marker, TileLayer, Tooltip, useMapEvents } from 'react-leaflet'
import MarkerClusterGroup from 'react-leaflet-cluster'
import 'leaflet/dist/leaflet.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.Default.css'
import type { MapListingDto } from '../types/listing'
import {
  createAnchorPinIcon,
  createClusterCustomIcon,
  createPricePillIcon,
  ensureLeafletIcons,
} from '../utils/leafletSetup'

export interface MapBounds {
  minLat: number
  maxLat: number
  minLng: number
  maxLng: number
}

export interface MapAnchor {
  lat: number
  lng: number
  label: string
}

interface ListingMapProps {
  listings: MapListingDto[]
  center: [number, number]
  zoom?: number
  flyTarget: { lat: number; lng: number; zoom?: number; seq: number } | null
  locateSeq: number
  anchor: MapAnchor | null
  hoveredListingId: number | null
  selectedListingId: number | null
  loading?: boolean
  onHoverListing: (id: number | null) => void
  onSelectListing: (listing: MapListingDto) => void
  onBoundsChange: (bounds: MapBounds, center: [number, number]) => void
  onLocationFound: (coords: [number, number]) => void
  onLocationError: (message: string) => void
}

function MapController({
  flyTarget,
  locateSeq,
  onBoundsChange,
  onLocationFound,
  onLocationError,
}: {
  flyTarget: ListingMapProps['flyTarget']
  locateSeq: number
  onBoundsChange: ListingMapProps['onBoundsChange']
  onLocationFound: ListingMapProps['onLocationFound']
  onLocationError: ListingMapProps['onLocationError']
}) {
  const map = useMapEvents({
    moveend() {
      const b = map.getBounds()
      const c = map.getCenter()
      onBoundsChange(
        {
          minLat: b.getSouth(),
          maxLat: b.getNorth(),
          minLng: b.getWest(),
          maxLng: b.getEast(),
        },
        [c.lat, c.lng]
      )
    },
    locationfound(e) {
      map.flyTo([e.latlng.lat, e.latlng.lng], 14, { duration: 0.9 })
      onLocationFound([e.latlng.lat, e.latlng.lng])
    },
    locationerror(e) {
      onLocationError(e.message || 'Location permission denied')
    },
  })

  useEffect(() => {
    if (!flyTarget) return
    map.flyTo([flyTarget.lat, flyTarget.lng], flyTarget.zoom ?? 14, { duration: 0.9 })
  }, [flyTarget, map])

  useEffect(() => {
    if (locateSeq === 0) return
    map.locate({ setView: false, maxZoom: 14, timeout: 8000 })
  }, [locateSeq, map])

  return null
}

export default function ListingMap({
  listings,
  center,
  zoom = 13,
  flyTarget,
  locateSeq,
  anchor,
  hoveredListingId,
  selectedListingId,
  loading = false,
  onHoverListing,
  onSelectListing,
  onBoundsChange,
  onLocationFound,
  onLocationError,
}: ListingMapProps) {
  useEffect(() => {
    ensureLeafletIcons()
  }, [])

  return (
    <div className="map-canvas-shell">
      <MapContainer center={center} zoom={zoom} scrollWheelZoom className="rommies-leaflet-map">
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />

        <MapController
          flyTarget={flyTarget}
          locateSeq={locateSeq}
          onBoundsChange={onBoundsChange}
          onLocationFound={onLocationFound}
          onLocationError={onLocationError}
        />

        {anchor && (
          <Marker position={[anchor.lat, anchor.lng]} icon={createAnchorPinIcon(anchor.label)}>
            <Tooltip direction="top" offset={[0, -8]}>
              {anchor.label}
            </Tooltip>
          </Marker>
        )}

        <MarkerClusterGroup
          chunkedLoading
          showCoverageOnHover={false}
          maxClusterRadius={46}
          iconCreateFunction={createClusterCustomIcon}
        >
          {listings.map(listing => {
            const lat = Number(listing.latitude)
            const lng = Number(listing.longitude)
            if (Number.isNaN(lat) || Number.isNaN(lng)) return null

            const isHovered = hoveredListingId === listing.id
            const isSelected = selectedListingId === listing.id

            return (
              <Marker
                key={listing.id}
                position={[lat, lng]}
                zIndexOffset={isSelected ? 1000 : isHovered ? 500 : 0}
                icon={createPricePillIcon(listing.price, isHovered, isSelected, listing.available)}
                eventHandlers={{
                  mouseover: () => onHoverListing(listing.id),
                  mouseout: () => onHoverListing(null),
                  click: () => onSelectListing(listing),
                }}
              />
            )
          })}
        </MarkerClusterGroup>
      </MapContainer>

      {loading && (
        <div className="map-loading-pill" aria-live="polite">
          <span className="inline-spinner" />
          <span className="mono-caption">Updating map…</span>
        </div>
      )}
    </div>
  )
}
