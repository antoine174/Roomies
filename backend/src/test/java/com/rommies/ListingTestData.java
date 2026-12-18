package com.rommies;

import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ListingTestData {
  private ListingTestData() {}

  public static CreateListingRequest request(String title, double lat, int capacity, int spots) {
    return new CreateListingRequest(title, BigDecimal.valueOf(29.9187), BigDecimal.valueOf(lat),
            "No smoking", "Building 4, floor 2", 1L, BigDecimal.valueOf(3500),
            capacity, 2, spots, LocalDate.now().plusDays(7),
            ListingType.SHARED_ROOM, GenderRestriction.ANY);
  }

  public static CreateListingRequest validRequest() {
    return request("Room in Smouha", 31.2001, 3, 1);
  }

  public static ListingDetailsRow detailsRow() {
    return new ListingDetailsRow(
            1L,                               // id
            "Room in Smouha",                 // title
            BigDecimal.valueOf(3500),         // price
            3,                                // capacity
            2,                                // beds
            1,                                // availableSpots
            LocalDate.now().plusDays(7),      // availableFrom
            ListingType.SHARED_ROOM,          // type
            GenderRestriction.ANY,            // genderRestriction
            "No smoking",                     // rentalTerms
            "Building 4, floor 2",            // addressDetails
            BigDecimal.valueOf(29.9187),      // longitude
            BigDecimal.valueOf(31.2001),      // latitude
            "Alexandria",                     // governateName
            "Smouha",                         // areaName
            2L                                // listerId
    );
  }

  public static ListingCardRow cardRow(int availableSpots) {
    return new ListingCardRow(
            1L,                               // id
            "Room in Smouha",                 // title
            BigDecimal.valueOf(3500),         // price
            3,                                // capacity
            2,                                // beds
            availableSpots,                   // availableSpots
            LocalDate.now().plusDays(7),      // availableFrom
            ListingType.SHARED_ROOM,          // type
            GenderRestriction.ANY,            // genderRestriction
            "Alexandria",                     // governateName
            "Smouha",                         // areaName
            "rooms/a1",                       // coverPublicId
            "jpg",                            // coverFormat
            2L                                // listerId
    );
  }
}