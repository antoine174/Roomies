package com.rommies.dto;

import java.math.BigDecimal;
import java.sql.Date;

public interface MyListingRow {
    Long getListId();
    String getTitle();
    BigDecimal getPrice();
    String getType();
    String getStatus();
    Integer getCapacity();
    Integer getAvailableSpots();
    Integer getBeds();
    Date getAvailableFrom();
    Integer getCountFlags();
    String getAreaName();
    String getCoverUrl();
}