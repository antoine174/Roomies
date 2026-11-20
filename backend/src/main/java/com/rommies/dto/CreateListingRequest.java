package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateListingRequest(
    @NotBlank @Size(max = 255) String title,
    @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
    @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
    String rentalTerms,
    @Size(max = 255) String addressDetails,
    Integer areaId,
    @NotNull @PositiveOrZero BigDecimal price,
    @NotNull @Positive Integer capacity,
    @PositiveOrZero Integer beds,
    @NotNull @PositiveOrZero Integer availableSpots,
    @FutureOrPresent LocalDate availableFrom,
    @NotNull ListingType type,
    @NotNull GenderRestriction genderRestriction) {

  @AssertTrue(message = "availableSpots must not exceed capacity")
  public boolean isAvailableSpotsWithinCapacity() {
    return capacity == null || availableSpots == null || availableSpots <= capacity;
  }
}


