export type ListingType = "SHARED_ROOM" | "PRIVATE_ROOM" | "APARTMENT";
export type GenderRestriction = "MALE" | "FEMALE" | "ANY";
export type ListingStatus = "PENDING" | "APPROVED" | "DECLINED";

export interface CreateListingPayload {
  title: string;
  longitude: number | null;
  latitude: number | null;
  rentalTerms: string | null;
  addressDetails: string | null;
  areaId: number | null;
  price: number | null;
  capacity: number | null;
  beds: number | null;
  availableSpots: number | null;
  availableFrom: string | null;
  type: ListingType;
  genderRestriction: GenderRestriction;
}

export interface CreatedListing {
  id: number;
  title?: string;
  status: ListingStatus;
}

export type QueryValue = string | number | boolean | null | undefined;
export type ListingQuery = Record<string, QueryValue>;

// Only the fields I'm guessing your ListingCardDto has. Anything else still shows in "Raw JSON".
export interface ListingCardData {
  id?: number;
  title?: string;
  price?: number | string;
  type?: ListingType;
  genderRestriction?: GenderRestriction;
  capacity?: number;
  availableSpots?: number;
  coverUrl?: string | null;
  thumbnailUrl?: string | null;
  coverImageUrl?: string | null;
  imageUrl?: string | null;
  [key: string]: unknown;
}

export interface PageResponse<T> {
  content: T[];
  page?: number;     // our PageResponse
  number?: number;   // Spring's Page
  size?: number;
  totalElements?: number;
  totalPages?: number;
}

export type ListingsResult = PageResponse<ListingCardData> | ListingCardData[];

export interface UploadSignature {
  timestamp: number;
  uploadPreset: string;
  folder: string;
  signature: string;
  apiKey: string;
  cloudName: string;
}

export interface CloudinaryUploadResult {
  public_id: string;
  resource_type: string;
  format?: string;
  bytes: number;
  secure_url?: string;
}

export interface UploadOptions {
  token?: string;
  onProgress?: (percent: number) => void;
  onSaving?: () => void;
}