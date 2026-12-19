import { API_BASE, apiRequest, getAuthHeaders } from './client'
import { handleBannedAccountResponse } from '../auth/clientSession'
import type {
  VerificationGestureType,
  VerificationStatusDto,
} from '../types/verification'

export const MAX_VERIFICATION_FILE_BYTES = 5 * 1024 * 1024
export const ALLOWED_VERIFICATION_MIME_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
])

export function validateVerificationImage(file: File): string | null {
  if (!file || file.size === 0) {
    return 'Please select a non-empty image file.'
  }
  if (!ALLOWED_VERIFICATION_MIME_TYPES.has(file.type)) {
    return 'Only JPEG, PNG, and WebP images are allowed.'
  }
  if (file.size > MAX_VERIFICATION_FILE_BYTES) {
    return 'Image exceeds the 5 MB limit.'
  }
  return null
}

/** GET /verification/status */
export function getVerificationStatus(): Promise<VerificationStatusDto> {
  return apiRequest<VerificationStatusDto>('/verification/status')
}

async function uploadVerificationMultipart(
  path: string,
  form: FormData,
  onProgress?: (percent: number) => void
): Promise<VerificationStatusDto> {
  const authHeaders = await getAuthHeaders()

  return new Promise<VerificationStatusDto>((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', `${API_BASE}${path}`)

    // Never set Content-Type manually on FormData so the browser emits the multipart boundary.
    for (const [key, value] of Object.entries(authHeaders)) {
      if (key.toLowerCase() !== 'content-type') {
        xhr.setRequestHeader(key, value)
      }
    }

    xhr.upload.onprogress = event => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100))
      }
    }

    xhr.onload = () => {
      const rawText = xhr.responseText ?? ''
      let parsed: unknown
      try {
        parsed = rawText ? JSON.parse(rawText) : undefined
      } catch {
        parsed = undefined
      }

      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(parsed as VerificationStatusDto)
        return
      }

      const errorCode =
        typeof parsed === 'object' &&
        parsed !== null &&
        'code' in parsed &&
        typeof parsed.code === 'string'
          ? parsed.code
          : undefined

      const errorMessage =
        typeof parsed === 'object' &&
        parsed !== null &&
        'message' in parsed &&
        typeof parsed.message === 'string' &&
        parsed.message.trim().length > 0
          ? parsed.message
          : rawText || `Upload failed (${xhr.status})`

      const err = new Error(errorMessage) as Error & {
        status: number
        code?: string
      }
      err.status = xhr.status
      err.code = errorCode

      if ((xhr.status === 401 || xhr.status === 403) && errorCode === 'ACCOUNT_BANNED') {
        void handleBannedAccountResponse().finally(() => reject(err))
        return
      }

      reject(err)
    }

    xhr.onerror = () => {
      reject(new Error('Network error while uploading verification document.'))
    }

    xhr.send(form)
  })
}

/** POST /verification/gov-id */
export function uploadGovId(
  file: File,
  onProgress?: (percent: number) => void
): Promise<VerificationStatusDto> {
  const validationError = validateVerificationImage(file)
  if (validationError) {
    return Promise.reject(new Error(validationError))
  }
  const form = new FormData()
  form.append('file', file)
  return uploadVerificationMultipart('/verification/gov-id', form, onProgress)
}

/** POST /verification/gestures */
export function uploadGestureImage(
  gestureType: VerificationGestureType,
  file: File,
  onProgress?: (percent: number) => void
): Promise<VerificationStatusDto> {
  const validationError = validateVerificationImage(file)
  if (validationError) {
    return Promise.reject(new Error(validationError))
  }
  const form = new FormData()
  form.append('gestureType', gestureType)
  form.append('file', file)
  return uploadVerificationMultipart('/verification/gestures', form, onProgress)
}
