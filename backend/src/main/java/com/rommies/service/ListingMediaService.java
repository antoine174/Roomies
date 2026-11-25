package com.rommies.service;

import com.cloudinary.Cloudinary;
import com.rommies.dto.SaveMediaRequest;
import com.rommies.dto.UploadSignature;
import com.rommies.entity.ListingMedia;
import com.rommies.repository.ListingMediaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@Service
public class ListingMediaService {

    private static final String UPLOAD_PRESET = "rommies_listings";

    private final Cloudinary cloudinary;
    private final ListingService listingService;
    private final ListingMediaRepository mediaRepository;
    private final String apikey;
    private final String cloudName;
    private final String apiSecret;

    public ListingMediaService(
            Cloudinary cloudinary,
            ListingService listingService,
            ListingMediaRepository mediaRepository,
            @Value("${cloudinary.api-key}") String apikey,
            @Value("${cloudinary.cloud-name}") String cloudName,
            @Value("${cloudinary.api-secret}") String apiSecret) {
        this.cloudinary = cloudinary;
        this.listingService = listingService;
        this.mediaRepository = mediaRepository;
        this.apikey = apikey;
        this.cloudName = cloudName;
        this.apiSecret = apiSecret;
    }

    public UploadSignature createSignature(Long listingId, Long userId) {
        listingService.assertOwner(listingId, userId);

        long timestamp = System.currentTimeMillis() / 1000L;
        String folder = "listings/" + listingId;

        Map<String, Object> params = new HashMap<>();
        params.put("timestamp", timestamp);
        params.put("upload_preset", UPLOAD_PRESET);
        params.put("folder", folder);

        String signature = cloudinary.apiSignRequest(params, apiSecret, cloudinary.config.signatureVersion);

        return new UploadSignature(timestamp, UPLOAD_PRESET, folder, signature, apikey, cloudName);
    }

    @Transactional
    public void addMedia(Long listingId, Long userId, SaveMediaRequest req) {
        listingService.assertOwner(listingId, userId);

        if (!req.publicId().startsWith("listings/" + listingId + "/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid public id");
        }
        boolean video = "video".equals(req.resourceType());
        long maxBytes = (video ? 100L : 10L) * 1024 * 1024;
        if (req.bytes() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File too large");
        }

        long existing = mediaRepository.countByListId(listingId);
        ListingMedia media = new ListingMedia();
        media.setListId(listingId);
        media.setPublicId(req.publicId());
        media.setResourceType(req.resourceType());
        media.setFormat(req.format());
        media.setBytes(req.bytes());
        media.setPosition((short) existing);
        media.setCover(existing == 0 && !video);
        mediaRepository.save(media);
    }
}
