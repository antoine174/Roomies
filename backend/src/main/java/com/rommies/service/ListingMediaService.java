package com.rommies.service;

import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import com.cloudinary.Cloudinary;
import com.rommies.dto.UploadSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ListingMediaService {
    private final Cloudinary cloudinary;
    private final ListingService listingService;
    private final String apikey;
    private final String cloudName;
    private final String apiSecret;

    public ListingMediaService(Cloudinary cloudinary, ListingService listingService,
                               @Value("${cloudinary.api-key}") String apikey,
                               @Value("${cloudinary.cloud-name}") String cloudName,
                               @Value("${cloudinary.api-secret}") String apiSecret) {
        this.cloudinary = cloudinary;
        this.listingService = listingService;
        this.apikey = apikey;
        this.cloudName = cloudName;
        this.apiSecret = apiSecret;
    }

    public UploadSignature createSignature(UUID listingId, String username) {
        listingService.assertOwner(listingId, username);

        long timestamp = System.currentTimeMillis() / 1000L; // Current time in seconds
        String folder = "listings/" + listingId;

        Map<String, Object> params = new HashMap<>();
        params.put("timestamp", timestamp);
        params.put("upload_preset", "rommies_listings");
        params.put("folder", folder);

        String signature = cloudinary.apiSignRequest(params, apiSecret, cloudinary.config.signatureVersion);

        return new UploadSignature(timestamp, "rommies_listings", folder, signature, apikey, cloudName);
    }
}
