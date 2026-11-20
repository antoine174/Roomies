package com.rommies.mapper;

import com.rommies.dto.CreateListingRequest;
import com.rommies.dto.ListingResponse;
import com.rommies.entity.Listing;
import com.rommies.enums.ListingStatus;
import org.springframework.stereotype.Component;

@Component
public class ListingMapper {

  public Listing toEntity(CreateListingRequest r, Integer listerId) {
    Listing l = new Listing();
    l.setTitle(r.title());
    l.setLongitude(r.longitude());
    l.setLatitude(r.latitude());
    l.setRentalTerms(r.rentalTerms());
    l.setAddressDetails(r.addressDetails());
    l.setAreaId(r.areaId());
    l.setPrice(r.price());
    l.setCapacity(r.capacity());
    l.setBeds(r.beds());
    l.setAvailableSpots(r.availableSpots());
    l.setAvailableFrom(r.availableFrom());
    l.setType(r.type());
    l.setGenderRestriction(r.genderRestriction());
    l.setListerId(listerId);                 // from the logged-in user, never the client
    l.setStatus(ListingStatus.PENDING);      // moderation starts here
    l.setCountFlags(0);
    return l;
  }

  public ListingResponse toResponse(Listing l) {
    return new ListingResponse(l.getId(), l.getTitle(), l.getPrice(), l.getCapacity(),
        l.getAvailableSpots(), l.getType(), l.getStatus());
  }
}