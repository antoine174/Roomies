package com.rommies.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import java.math.BigDecimal;
import com.rommies.enums.ListingType;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.GenderRestriction;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "listing")
public class Listing {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "list_id")
  private Long id;

  private String title;
  private BigDecimal longitude;
  private BigDecimal latitude;
  @Column(name = "rental_terms")    private String rentalTerms;
  @Column(name = "address_details") private String addressDetails;
  @Column(name = "list_user_id")    private Integer listerId;
  @Column(name = "count_flags")     private int countFlags;
  @Column(name = "area_id")         private Integer areaId;
  private BigDecimal price;
  private int capacity;
  private Integer beds;
  @Column(name = "available_spots") private int availableSpots;
  @Column(name = "available_from")  private LocalDate availableFrom;
  @Enumerated(EnumType.STRING) private ListingType type;
  @Enumerated(EnumType.STRING) @Column(name = "gender_restriction")
  private GenderRestriction genderRestriction;
  @Enumerated(EnumType.STRING) private ListingStatus status;
}
