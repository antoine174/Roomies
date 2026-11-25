package com.rommies;

import com.rommies.dto.CreateListingRequest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import jakarta.validation.Validator;
import jakarta.validation.Validation;
import java.util.Set;
import java.util.stream.Collectors;
import static org.assertj.core.api.Assertions.assertThat;

class CreateListingRequestValidationTest {

  private static Validator validator;

  @BeforeAll
  static void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  private Set<String> invalidFields(CreateListingRequest r) {
    return validator.validate(r).stream()
        .map(v -> v.getPropertyPath().toString())
        .collect(Collectors.toSet());
  }

  @Test
  void validRequest_hasNoViolations() {
    assertThat(validator.validate(ListingTestData.validRequest())).isEmpty();
  }

  @Test
  void availableSpotsAboveCapacity_isRejected() {
    assertThat(invalidFields(ListingTestData.request("Room", 31.2, 2, 3)))
        .contains("availableSpotsWithinCapacity");
  }

  @Test
  void zeroCapacity_isRejected() {
    assertThat(invalidFields(ListingTestData.request("Room", 31.2, 0, 0)))
        .contains("capacity");
  }

  @Test
  void blankTitle_isRejected() {
    assertThat(invalidFields(ListingTestData.request(" ", 31.2, 3, 1))).contains("title");
  }

  @Test
  void latitudeOutOfRange_isRejected() {
    assertThat(invalidFields(ListingTestData.request("Room", 95.0, 3, 1))).contains("latitude");
  }
}
