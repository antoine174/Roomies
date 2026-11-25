import { apiFetch } from "./client";
import type {
  CloudinaryUploadResult,
  CreateListingPayload,
  CreatedListing,
  ListingQuery,
  ListingsResult,
  UploadOptions,
  UploadSignature,
} from "../types/listings";

const MAX_IMAGE_BYTES = 10 * 1024 * 1024; // Cloudinary free plan limits
const MAX_VIDEO_BYTES = 100 * 1024 * 1024;

// ---------- browse ----------
export function listingsQueryString(filters: ListingQuery = {}): string {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== "" && value !== null && value !== undefined && value !== false) {
      params.append(key, String(value));
    }
  });
  const qs = params.toString();
  return qs ? `?${qs}` : "";
}

export function getListings(filters: ListingQuery = {}, token?: string): Promise<ListingsResult> {
  return apiFetch<ListingsResult>(`/listings${listingsQueryString(filters)}`, { token });
}

// ---------- create ----------
export function createListing(payload: CreateListingPayload, token?: string): Promise<CreatedListing> {
  return apiFetch<CreatedListing>("/listings", { method: "POST", body: payload, token });
}

// ---------- media upload ----------
function assertFileAllowed(file: File): void {
  const isImage = file.type.startsWith("image/");
  const isVideo = file.type.startsWith("video/");
  if (!isImage && !isVideo) {
    throw new Error(`${file.name}: only images and videos are allowed`);
  }
  if (isImage && file.size > MAX_IMAGE_BYTES) {
    throw new Error(`${file.name}: image is over 10MB`);
  }
  if (isVideo && file.size > MAX_VIDEO_BYTES) {
    throw new Error(`${file.name}: video is over 100MB`);
  }
}

// XMLHttpRequest instead of fetch, because fetch cannot report upload progress
function uploadToCloudinary(
  sig: UploadSignature,
  file: File,
  onProgress?: (percent: number) => void
): Promise<CloudinaryUploadResult> {
  return new Promise((resolve, reject) => {
    const form = new FormData();
    form.append("file", file);
    form.append("api_key", sig.apiKey);
    form.append("timestamp", String(sig.timestamp)); // FormData only accepts strings and Blobs
    form.append("signature", sig.signature);
    form.append("upload_preset", sig.uploadPreset);
    form.append("folder", sig.folder);

    const xhr = new XMLHttpRequest();
    xhr.open("POST", `https://api.cloudinary.com/v1_1/${sig.cloudName}/auto/upload`);

    xhr.upload.onprogress = (event: ProgressEvent) => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    };
    xhr.onload = () => {
      let data: Record<string, unknown> = {};
      try {
        data = JSON.parse(xhr.responseText) as Record<string, unknown>;
      } catch {
        /* keep empty */
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve(data as unknown as CloudinaryUploadResult);
      } else {
        const message = (data.error as { message?: string } | undefined)?.message;
        reject(new Error(message ?? `Cloudinary upload failed (${xhr.status})`));
      }
    };
    xhr.onerror = () => reject(new Error("Network error while uploading to Cloudinary"));
    xhr.send(form);
  });
}

export async function uploadListingMedia(
  listingId: string | number,
  file: File,
  { token, onProgress, onSaving }: UploadOptions = {}
): Promise<CloudinaryUploadResult> {
  assertFileAllowed(file);

  // 1. signature from our backend
  const sig = await apiFetch<UploadSignature>(`/listings/${listingId}/upload-signature`, {
    method: "POST",
    token,
  });

  // 2. file goes straight to Cloudinary
  const uploaded = await uploadToCloudinary(sig, file, onProgress);

  // 3. tell our backend what was uploaded
  onSaving?.();
  await apiFetch<null>(`/listings/${listingId}/media`, {
    method: "POST",
    token,
    body: {
      publicId: uploaded.public_id,
      resourceType: uploaded.resource_type,
      format: uploaded.format,
      bytes: uploaded.bytes,
    },
  });
  return uploaded;
}