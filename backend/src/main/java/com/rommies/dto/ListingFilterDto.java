package com.rommies.dto;

import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ListingFilterDto {
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Long areaId;
    private ListingType type;
    private Integer minBeds;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate moveInDate;
    private GenderRestriction genderRestriction;
    private Integer page = 0;
    private Integer size = 12;
}