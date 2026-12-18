package com.rommies.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface MapListingRow {
    Long getId();
    String getTitle();
    BigDecimal getLatitude();
    BigDecimal getLongitude();
    String getAddressDetails();
    BigDecimal getPrice();
    Integer getCapacity();
    Integer getBeds();
    Integer getAvailableSpots();
    LocalDate getAvailableFrom();
    String getType();
    String getGenderRestriction();
    Long getAreaId();
    String getAreaName();
    String getGovernateName();
    String getCoverPublicId();
    String getCoverFormat();
    Double getDistanceKm();
    Long getListerId();
}
