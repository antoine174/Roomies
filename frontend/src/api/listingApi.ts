import { apiRequest } from './client'
import type {
  CloudinaryUploadResult,
  CreateListingRequest,
  ListingCardDto,
  ListingDetailsDto,
  ListingResponse,
  PageResponse,
  SaveMediaRequest,
  UploadSignature,
} from '../types/listing'

const MAX_IMAGE_BYTES = 10 * 1024 * 1024
const MAX_VIDEO_BYTES = 100 * 1024 * 1024

/**
 * Talks to backend ListingController (/listings) & ListingMediaController (/listings/{id}/...)
 */

/** GET /listings?page={page}&size={size} */
export function getListings(page = 0, size = 12): Promise<PageResponse<ListingCardDto>> {
  return apiRequest<PageResponse<ListingCardDto>>(`/listings?page=${page}&size=${size}`)
}

/** GET /listings/{id} */
export function getListingDetails(id: number): Promise<ListingDetailsDto> {
  return apiRequest<ListingDetailsDto>(`/listings/${id}`)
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
