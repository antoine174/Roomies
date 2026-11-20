package com.rommies;

import com.rommies.dto.CreateListingRequest;
import java.time.LocalDate;
import java.math.BigDecimal;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;

public final class ListingTestData {
  private ListingTestData() {}

  public static CreateListingRequest request(String title, double lat, int capacity, int spots) {
    return new CreateListingRequest(title, BigDecimal.valueOf(29.9187), BigDecimal.valueOf(lat),
        "No smoking", "Building 4, floor 2", 1, BigDecimal.valueOf(3500),
        capacity, 2, spots, LocalDate.now().plusDays(7),
        ListingType.SHARED_ROOM, GenderRestriction.ANY);
  }

  public static CreateListingRequest validRequest() {
    return request("Room in Smouha", 31.2001, 3, 1);
  }
}
