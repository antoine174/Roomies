package com.rommies.service;

import com.rommies.dto.*;
import com.rommies.entity.Listing;
import com.rommies.entity.ListingMedia;
import com.rommies.enums.ListingStatus;
import com.rommies.mapper.ListingMapper;
import com.rommies.repository.ListingMediaRepository;
import jakarta.transaction.Transactional;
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

    @Transactional
    public ListingResponse createListing(CreateListingRequest request, Long userId) {
        Listing saved = listingRepository.save(listingMapper.toEntity(request, userId));
        return listingMapper.toResponse(saved);
    }

    public void assertOwner(Long listingId, Long userId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        if (listing.getListUserId() != null && !listing.getListUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't own this listing");
        }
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

    public Page<AdminListingDto> getAdminListings(ListingStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return listingRepository.findAdminListings(status, pageable).map(listingMapper::toAdminCard);
    }

    public ListingDetailsDto getAdminListingDetails(Long id) {
        ListingDetailsRow row = listingRepository.findAdminDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
        List<ListingMedia> media = listingMediaRepository.findByListIdOrderByCoverDescPositionAsc(id);
        return listingMapper.toDetails(row, media);
    }

    @Transactional
    public ListingResponse reviewListing(Long id, ListingStatus decision) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));

        // A pending listing can be approved or declined
        // An approved listing can be declined
        ListingStatus current = listing.getStatus();
        boolean allowed = current == ListingStatus.PENDING
                || (current == ListingStatus.APPROVED && decision == ListingStatus.DECLINED);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Listing was already reviewed");
        }

        listing.setStatus(decision);
        return listingMapper.toResponse(listingRepository.save(listing));
    }

    @Transactional
    public void deleteListing(Long id) {
        if (!listingRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found");
        }
        listingRepository.deleteById(id);
    }
}
