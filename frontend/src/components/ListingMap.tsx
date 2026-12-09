import { useEffect, useRef, type RefObject } from 'react'
import { LayerGroup, MapContainer, Marker, Polyline, Popup, TileLayer, Tooltip, useMap, useMapEvents } from 'react-leaflet'
import MarkerClusterGroup from 'react-leaflet-cluster'
import type L from 'leaflet'
import { Heart } from 'lucide-react'
import 'leaflet/dist/leaflet.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.css'
import 'react-leaflet-cluster/dist/assets/MarkerCluster.Default.css'
import type { AmenityPoi, CommuteRoute } from '../api/geoApi'
import type { MapListingDto } from '../types/listing'
import {
  createAnchorPinIcon,
  createClusterCustomIcon,
  createPoiIcon,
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
  amenities: AmenityPoi[]
  commuteRoute: CommuteRoute | null
  hoveredListingId: number | null
  selectedListingId: number | null
  favoriteIds: Set<number>
  loading?: boolean
  onHoverListing: (id: number | null) => void
  onSelectListing: (listing: MapListingDto) => void
  onViewDetails: (id: number) => void
  onToggleFavorite: (id: number) => void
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

function SelectedMarkerFocus({
  selectedListingId,
  listings,
  markerRefs,
}: {
  selectedListingId: number | null
  listings: MapListingDto[]
  markerRefs: RefObject<Record<number, L.Marker | null>>
}) {
  const map = useMap()

  useEffect(() => {
    if (selectedListingId === null) return
    const item = listings.find(l => l.id === selectedListingId)
    if (!item) return
    const lat = Number(item.latitude)
    const lng = Number(item.longitude)
    if (!Number.isNaN(lat) && !Number.isNaN(lng)) {
      map.panTo([lat, lng], { animate: true })
    }
    markerRefs.current[selectedListingId]?.openPopup()
  }, [selectedListingId, listings, map, markerRefs])

  return null
}

export default function ListingMap({
  listings,
  center,
  zoom = 13,
  flyTarget,
  locateSeq,
  anchor,
  amenities,
  commuteRoute,
  hoveredListingId,
  selectedListingId,
  favoriteIds,
  loading = false,
  onHoverListing,
  onSelectListing,
  onViewDetails,
  onToggleFavorite,
  onBoundsChange,
  onLocationFound,
  onLocationError,
}: ListingMapProps) {
  const markerRefs = useRef<Record<number, L.Marker | null>>({})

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

        <SelectedMarkerFocus
          selectedListingId={selectedListingId}
          listings={listings}
          markerRefs={markerRefs}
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
            const isFav = favoriteIds.has(listing.id)

            return (
              <Marker
                key={listing.id}
                ref={m => {
                  markerRefs.current[listing.id] = m
                }}
                position={[lat, lng]}
                zIndexOffset={isSelected ? 1000 : isHovered ? 500 : 0}
                icon={createPricePillIcon(listing.price, isHovered, isSelected, listing.available)}
                eventHandlers={{
                  mouseover: () => onHoverListing(listing.id),
                  mouseout: () => onHoverListing(null),
                  click: () => onSelectListing(listing),
                }}
              >
                <Popup className="rommies-map-popup" maxWidth={250} minWidth={220}>
                  <div className="popup-mini-card">
                    {listing.coverUrl && (
                      <img src={listing.coverUrl} alt={listing.title} className="popup-mini-img" />
                    )}
                    <div className="popup-mini-body">
                      <div className="popup-mini-meta">
                        <span className="eyebrow">
                          {listing.areaName || listing.governateName || 'Listing'}
                        </span>
                        <span className={`cat-pill ${listing.available ? 'cat-sage' : 'cat-terracotta'}`}>
                          {listing.available ? `${listing.availableSpots} spots` : 'Full'}
                        </span>
                      </div>
                      <h4 className="popup-mini-title">{listing.title}</h4>
                      <div className="popup-mini-price">
                        <strong>{Number(listing.price).toLocaleString()} EGP</strong>
                        <span className="mono-caption"> / mo</span>
                      </div>
                      <div className="popup-mini-actions">
                        <button
                          type="button"
                          className="btn-editorial-primary btn-sm"
                          onClick={() => onViewDetails(listing.id)}
                        >
                          View Details
                        </button>
                        <button
                          type="button"
                          className={`btn-editorial-ghost btn-sm popup-fav-btn ${isFav ? 'is-active' : ''}`}
                          aria-label={isFav ? 'Remove favorite' : 'Save favorite'}
                          onClick={() => onToggleFavorite(listing.id)}
                        >
                          <Heart size={14} fill={isFav ? 'currentColor' : 'none'} />
                        </button>
                      </div>
                    </div>
                  </div>
                </Popup>
              </Marker>
            )
          })}
        </MarkerClusterGroup>

        <LayerGroup>
          {amenities.map(poi => (
            <Marker key={poi.id} position={[poi.lat, poi.lng]} icon={createPoiIcon(poi.category)}>
              <Tooltip direction="top" offset={[0, -10]}>
                {poi.name}
              </Tooltip>
            </Marker>
          ))}
        </LayerGroup>

        {commuteRoute && commuteRoute.coordinates.length > 1 && (
          <Polyline
            positions={commuteRoute.coordinates}
            pathOptions={{
              color: commuteRoute.mode === 'walking' ? '#3d6348' : '#c4552d',
              weight: 4,
              opacity: 0.85,
              dashArray: commuteRoute.estimatedFallback ? '6 8' : undefined,
            }}
          />
        )}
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
