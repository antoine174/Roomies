package com.rommies.mapper;

import com.rommies.dto.*;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.enums.GenderRestriction;
import com.rommies.enums.ListingStatus;
import com.rommies.enums.ListingType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ListingMapper {

    private final String cloudName;
    public ListingMapper(@Value("${cloudinary.cloud-name:}") String cloudName) {
        this.cloudName = cloudName;
    }

    public Listing toEntity(CreateListingRequest r, Long listerId) {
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
        l.setListUserId(listerId);                 // from the logged-in user, never the client
        l.setStatus(ListingStatus.PENDING);      // moderation starts here
        l.setCountFlags(0);
        return l;
    }

    public ListingResponse toResponse(Listing l) {
        return new ListingResponse(l.getListId(), l.getTitle(), l.getPrice(), l.getCapacity(),
                l.getAvailableSpots(), l.getType(), l.getStatus());
    }

    public ListingCardDto toCard(ListingCardRow r) {
        return toCard(r, null, 0L);
    }

    public ListingCardDto toCard(ListingCardRow r, Double averageRating, long ratingCount) {
        return new ListingCardDto(
                r.id(), r.title(), r.price(), r.capacity(), r.beds(),
                r.availableSpots(), r.availableSpots() > 0, r.availableFrom(),
                r.type(), r.genderRestriction(), r.governateName(), r.areaName(),
                imageUrl(r.coverPublicId(), r.coverFormat()), r.listerId(),
                averageRating, ratingCount);
    }

    public ListingDetailsDto toDetails(ListingDetailsRow r, List<ListingMedia> media) {
        return toDetails(r, media, null, 0L);
    }

    public ListingDetailsDto toDetails(
            ListingDetailsRow r,
            List<ListingMedia> media,
            Double averageRating,
            long ratingCount
    ) {
        List<String> urls = new ArrayList<>();
        for (ListingMedia m : media) {
            String url = imageUrl(m.getPublicId(), m.getFormat());
            if (url != null) urls.add(url);
        }
        return new ListingDetailsDto(
                r.id(), r.title(), r.price(), r.capacity(), r.beds(),
                r.availableSpots(), r.availableSpots() > 0, r.availableFrom(),
                r.type(), r.genderRestriction(), r.rentalTerms(), r.addressDetails(),
                r.longitude(), r.latitude(), r.governateName(), r.areaName(), urls, r.listerId(),
                averageRating, ratingCount);
    }

    public MapListingDto toMapDto(MapListingRow r) {
        return toMapDto(r, null, 0L);
    }

    public MapListingDto toMapDto(MapListingRow r, Double averageRating, long ratingCount) {
        int spots = r.getAvailableSpots() != null ? r.getAvailableSpots() : 0;
        Double roundedDist = r.getDistanceKm() != null
                ? Math.round(r.getDistanceKm() * 100.0) / 100.0
                : null;
        return new MapListingDto(
                r.getId(),
                r.getTitle(),
                r.getLatitude(),
                r.getLongitude(),
                r.getAddressDetails(),
                r.getPrice(),
                r.getCapacity(),
                r.getBeds(),
                spots,
                spots > 0,
                r.getAvailableFrom(),
                r.getType() != null ? ListingType.valueOf(r.getType()) : null,
                r.getGenderRestriction() != null ? GenderRestriction.valueOf(r.getGenderRestriction()) : null,
                r.getAreaId(),
                r.getAreaName(),
                r.getGovernateName(),
                r.getCoverPublicId(),
                imageUrl(r.getCoverPublicId(), r.getCoverFormat()),
                roundedDist,
                r.getListerId(),
                averageRating,
                ratingCount
        );
    }
    public AdminListingDto toAdminCard(AdminListingRow r) {
        return new AdminListingDto(
                r.id(), r.title(), r.price(), r.capacity(), r.availableSpots(),
                r.type(), r.genderRestriction(), r.governateName(), r.areaName(),
                imageUrl(r.coverPublicId(), r.coverFormat()), r.status(), r.countFlags(),
                r.listerId(), r.listerUsername(), r.listerEmail()
        );
    }

    private String imageUrl(String publicId, String format) {
        if (publicId == null || cloudName.isBlank()) return null;
        return "https://res.cloudinary.com/" + cloudName + "/image/upload/"
                + publicId + (format != null ? "." + format : "");
    }
}