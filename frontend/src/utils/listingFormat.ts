import type { GenderRestriction, ListingType } from '../types/listing'

export function formatType(type: ListingType): string {
  switch (type) {
    case 'SHARED_ROOM':
      return 'Shared Room'
    case 'PRIVATE_ROOM':
      return 'Private Room'
    case 'APARTMENT':
      return 'Apartment'
  }
}

export function formatGender(g: GenderRestriction): string {
  switch (g) {
    case 'FEMALE':
      return 'Female Only'
    case 'MALE':
      return 'Male Only'
    case 'ANY':
      return 'Any Gender'
  }
}
