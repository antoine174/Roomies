package com.rommies.service;

import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.dto.ListingDetailsRow;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.ListingMediaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import com.rommies.repository.ListingRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ListingService {
    private final ListingRepository listingRepository;
    private final ListingMediaRepository listingMediaRepository;
    private final ListingMapper listingMapper;

    public ListingService(ListingRepository listingRepository, ListingMediaRepository listingMediaRepository, ListingMapper listingMapper) {
        this.listingRepository = listingRepository;
        this.listingMediaRepository = listingMediaRepository;
        this.listingMapper = listingMapper;
    }
    
    public void assertOwner(Long listingId, String username) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        // wil be changed laterrr
//        if(!listing.getOwnerUsername().equals(username)) {
//            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not the owner of the listing");
//        }
    }

    public Page<ListingCardDto> getHomeListings(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return listingRepository.findHomeListings(pageable).map(listingMapper::toCard);
    }

    public ListingDetailsDto getListingDetails(Long id) {
        ListingDetailsRow row = listingRepository.findDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        List<ListingMedia> media = listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(id);
        return listingMapper.toDetails(row, media);
    }
}
