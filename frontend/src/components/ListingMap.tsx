import { useEffect } from 'react'
import { MapContainer, Marker, TileLayer, useMapEvents } from 'react-leaflet'
import MarkerClusterGroup from 'react-leaflet-cluster'
import 'leaflet/dist/leaflet.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.Default.css'
import type { MapListingDto } from '../types/listing'
import {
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

interface ListingMapProps {
  listings: MapListingDto[]
  center: [number, number]
  zoom?: number
  hoveredListingId: number | null
  selectedListingId: number | null
  loading?: boolean
  onHoverListing: (id: number | null) => void
  onSelectListing: (listing: MapListingDto) => void
  onBoundsChange: (bounds: MapBounds, center: [number, number]) => void
}

function ViewportListener({
  onBoundsChange,
}: {
  onBoundsChange: (bounds: MapBounds, center: [number, number]) => void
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
  })
  return null
}

export default function ListingMap({
  listings,
  center,
  zoom = 13,
  hoveredListingId,
  selectedListingId,
  loading = false,
  onHoverListing,
  onSelectListing,
  onBoundsChange,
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

        <ViewportListener onBoundsChange={onBoundsChange} />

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
