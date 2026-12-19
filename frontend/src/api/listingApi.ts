import { API_BASE, apiRequest, getAuthHeaders } from './client'
import type {
  CloudinaryUploadResult,
  CreateListingRequest,
  ListingCardDto,
  ListingDetailsDto,
  ListingMapFilters,
  ListingResponse,
  ListingSearchFilters,
  MapListingDto,
  PageResponse,
  SaveMediaRequest,
  UploadSignature,
  ListingStatus,
  MyListing
} from '../types/listing'

const MAX_IMAGE_BYTES = 10 * 1024 * 1024
const MAX_VIDEO_BYTES = 100 * 1024 * 1024

/**
 * Talks to backend ListingController (/listings) & ListingMediaController (/listings/{id}/...)
 */

/** GET /listings?page={page}&size={size}&... */
export function getListings(
  page = 0,
  size = 12,
  filters?: ListingSearchFilters
): Promise<PageResponse<ListingCardDto>> {
  const params = new URLSearchParams()
  params.set('page', String(page))
  params.set('size', String(size))

  if (filters) {
    if (filters.minPrice !== undefined) {
      params.set('minPrice', String(filters.minPrice))
    }
    if (filters.maxPrice !== undefined) {
      params.set('maxPrice', String(filters.maxPrice))
    }
    if (filters.areaId !== undefined) {
      params.set('areaId', String(filters.areaId))
    }
    if (filters.type) {
      params.set('type', filters.type)
    }
    if (filters.minBeds !== undefined) {
      params.set('minBeds', String(filters.minBeds))
    }
    if (filters.moveInDate) {
      params.set('moveInDate', filters.moveInDate)
    }
    if (filters.genderRestriction) {
      params.set('genderRestriction', filters.genderRestriction)
    }
  }

  return apiRequest<PageResponse<ListingCardDto>>(`/listings?${params.toString()}`)
}

/** GET /listings/{id} */
export function getListingDetails(id: number): Promise<ListingDetailsDto> {
  return apiRequest<ListingDetailsDto>(`/listings/${id}`)
}

/** GET /listings/mine/{id} */
export function getMyListingDetails(id: number): Promise<ListingDetailsDto> {
  return apiRequest<ListingDetailsDto>(`/listings/mine/${id}`)
}

/** POST /listings */
export function createListing(request: CreateListingRequest): Promise<ListingResponse> {
  return apiRequest<ListingResponse>('/listings', {
    method: 'POST',
    body: request,
  })
}

/** POST /listings/{listingId}/upload-signature */
export function getMediaUploadSignature(listingId: number): Promise<UploadSignature> {
  return apiRequest<UploadSignature>(`/listings/${listingId}/upload-signature`, {
    method: 'POST',
  })
}

/** POST /listings/{listingId}/media */
export function saveListingMedia(listingId: number, media: SaveMediaRequest): Promise<void> {
  return apiRequest<void>(`/listings/${listingId}/media`, {
    method: 'POST',
    body: media,
  })
}

/** Full 3-step media upload: sign -> Cloudinary -> save metadata */
export async function uploadListingMedia(
  listingId: number,
  file: File,
  onProgress?: (percent: number) => void
): Promise<CloudinaryUploadResult> {
  const isImage = file.type.startsWith('image/')
  const isVideo = file.type.startsWith('video/')
  if (!isImage && !isVideo) {
    throw new Error(`${file.name}: only images and videos are allowed`)
  }
  if (isImage && file.size > MAX_IMAGE_BYTES) {
    throw new Error(`${file.name}: image exceeds 10MB limit`)
  }
  if (isVideo && file.size > MAX_VIDEO_BYTES) {
    throw new Error(`${file.name}: video exceeds 100MB limit`)
  }

  const sig = await getMediaUploadSignature(listingId)

  const uploaded = await new Promise<CloudinaryUploadResult>((resolve, reject) => {
    const form = new FormData()
    form.append('file', file)
    form.append('api_key', sig.apiKey ?? sig.apikey ?? '')
    form.append('timestamp', String(sig.timestamp))
    form.append('signature', sig.signature)
    form.append('upload_preset', sig.uploadPreset)
    form.append('folder', sig.folder)

    const xhr = new XMLHttpRequest()
    xhr.open('POST', `https://api.cloudinary.com/v1_1/${sig.cloudName}/auto/upload`)
    xhr.upload.onprogress = event => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    }
    xhr.onload = () => {
      let data: Record<string, unknown> = {}
      try {
        data = JSON.parse(xhr.responseText) as Record<string, unknown>
      } catch {
        // ignore parse errors
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(data as unknown as CloudinaryUploadResult)
      } else {
        const message = (data.error as { message?: string } | undefined)?.message
        reject(new Error(message || `Cloudinary upload failed (${xhr.status})`))
      }
    }
    xhr.onerror = () => reject(new Error('Network error while uploading to Cloudinary'))
    xhr.send(form)
  })

  await saveListingMedia(listingId, {
    publicId: uploaded.public_id,
    resourceType: uploaded.resource_type,
    format: uploaded.format,
    bytes: uploaded.bytes,
  })

  return uploaded
}

function buildFilterParams(filters?: ListingMapFilters): URLSearchParams {
  const params = new URLSearchParams()
  if (!filters) return params
  if (filters.maxPrice !== undefined && filters.maxPrice > 0) {
    params.set('maxPrice', String(filters.maxPrice))
  }
  if (filters.minBeds !== undefined && filters.minBeds > 0) {
    params.set('minBeds', String(filters.minBeds))
  }
  if (filters.genderRestriction) {
    params.set('genderRestriction', filters.genderRestriction)
  }
  if (filters.areaId !== undefined) {
    params.set('areaId', String(filters.areaId))
  }
  return params
}

async function fetchMapJson<T>(path: string, externalSignal?: AbortSignal): Promise<T> {
  const controller = new AbortController()
  const timer = window.setTimeout(() => controller.abort(), 8000)

  const onExternalAbort = () => controller.abort()
  externalSignal?.addEventListener('abort', onExternalAbort)

  try {
    const headers = await getAuthHeaders()
    const res = await fetch(`${API_BASE}${path}`, {
      headers,
      signal: controller.signal,
    })
    if (!res.ok) {
      const msg = await res.text().catch(() => '')
      throw new Error(msg || `Map request failed (${res.status})`)
    }
    return (await res.json()) as T
  } finally {
    window.clearTimeout(timer)
    externalSignal?.removeEventListener('abort', onExternalAbort)
  }
}

/** GET /api/listings/nearby */
export function getNearbyListings(
  lat: number,
  lng: number,
  radiusKm = 5,
  filters?: ListingMapFilters,
  signal?: AbortSignal
): Promise<MapListingDto[]> {
  const params = buildFilterParams(filters)
  params.set('lat', lat.toFixed(6))
  params.set('lng', lng.toFixed(6))
  params.set('radiusKm', String(radiusKm))
  return fetchMapJson<MapListingDto[]>(`/api/listings/nearby?${params.toString()}`, signal)
}

/** GET /api/listings/bounds */
export function getListingsInBounds(
  bounds: { minLat: number; maxLat: number; minLng: number; maxLng: number },
  filters?: ListingMapFilters,
  signal?: AbortSignal
): Promise<MapListingDto[]> {
  const params = buildFilterParams(filters)
  params.set('minLat', bounds.minLat.toFixed(6))
  params.set('maxLat', bounds.maxLat.toFixed(6))
  params.set('minLng', bounds.minLng.toFixed(6))
  params.set('maxLng', bounds.maxLng.toFixed(6))
  return fetchMapJson<MapListingDto[]>(`/api/listings/bounds?${params.toString()}`, signal)
}

export function getMyListings(
  page = 0,
  size = 12,
  status?: ListingStatus
): Promise<PageResponse<MyListing>> {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  })
  if (status) params.set('status', status)

  return apiRequest<PageResponse<MyListing>>(`/listings/mine?${params.toString()}`)
}

export function isListerNotVerifiedError(err: unknown): boolean {
  return (
    typeof err === 'object' &&
    err !== null &&
    'status' in err &&
    'code' in err &&
    Number((err as { status: unknown }).status) === 403 &&
    (err as { code: unknown }).code === 'LISTER_NOT_VERIFIED'
  )
}