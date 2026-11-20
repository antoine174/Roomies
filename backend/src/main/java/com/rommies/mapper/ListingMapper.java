package com.rommies.mapper;

import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingCardRow;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.entity.ListingMedia;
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

    public ListingCardDto toCard(ListingCardRow r) {
        return new ListingCardDto(
                r.id(), r.title(), r.price(), r.capacity(), r.beds(),
                r.availableSpots(), r.availableSpots() > 0, r.availableFrom(),
                r.type(), r.genderRestriction(), r.governateName(), r.areaName(),
                imageUrl(r.coverPublicId(), r.coverFormat()));
    }

    public ListingDetailsDto toDetails(ListingDetailsRow r, List<ListingMedia> media) {
        List<String> urls = new ArrayList<>();
        for (ListingMedia m : media) {
            String url = imageUrl(m.getPublicId(), m.getFormat());
            if (url != null) urls.add(url);
        }
        return new ListingDetailsDto(
                r.id(), r.title(), r.price(), r.capacity(), r.beds(),
                r.availableSpots(), r.availableSpots() > 0, r.availableFrom(),
                r.type(), r.genderRestriction(), r.rentalTerms(), r.addressDetails(),
                r.longitude(), r.latitude(), r.governateName(), r.areaName(), urls);
    }

    private String imageUrl(String publicId, String format) {
        if (publicId == null || cloudName.isBlank()) return null;
        return "https://res.cloudinary.com/" + cloudName + "/image/upload/"
                + publicId + (format != null ? "." + format : "");
    }
}