package com.rommies.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "listing")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "list_id")
    private Long listId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "rental_terms", columnDefinition = "text")
    private String rentalTerms;

    @Column(name = "address_details")
    private String addressDetails;

    @Column(name = "list_user_id", nullable = false)
    private Long listUserId;

    @Column(name = "count_flags", nullable = false)
    private Integer countFlags = 0;

    @Column(name = "area_id")
    private Long areaId;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer capacity;

    private Integer beds;

    @Column(name = "available_spots", nullable = false)
    private Integer availableSpots;

    @Column(name = "available_from")
    private LocalDate availableFrom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender_restriction", nullable = false)
    private GenderRestriction genderRestriction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingStatus status = ListingStatus.PENDING;

    @JsonIgnore
    @Column(name = "is_hidden_by_ban", nullable = false)
    private boolean hiddenByBan;

    @JsonIgnore
    @Column(name = "hidden_reason", columnDefinition = "text")
    private String hiddenReason;

    @JsonIgnore
    @Column(name = "hidden_at")
    private Instant hiddenAt;
}
