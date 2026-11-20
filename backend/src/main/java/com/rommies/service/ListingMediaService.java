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
  private final String apiKey;
  private final String apiSecret;
  private final String cloudName;

  public ListingMediaService(
      Cloudinary cloudinary,
      ListingService listingService,
      ListingMediaRepository mediaRepository,
      @Value("${cloudinary.api-key}") String apiKey,
      @Value("${cloudinary.api-secret}") String apiSecret,
      @Value("${cloudinary.cloud-name}") String cloudName) {
    this.cloudinary = cloudinary;
    this.listingService = listingService;
    this.mediaRepository = mediaRepository;
    this.apiKey = apiKey;
    this.apiSecret = apiSecret;
    this.cloudName = cloudName;
  }

  public UploadSignature createSignature(Long listingId, Integer userId) {
    listingService.assertOwner(listingId, userId);

    long timestamp = System.currentTimeMillis() / 1000;
    String folder = "listings/" + listingId;

    Map<String, Object> params = new HashMap<>();
    params.put("timestamp", timestamp);
    params.put("upload_preset", UPLOAD_PRESET);
    params.put("folder", folder);

    String signature = cloudinary.apiSignRequest(params, apiSecret, cloudinary.config.signatureVersion);
    return new UploadSignature(timestamp, UPLOAD_PRESET, folder, signature, apiKey, cloudName);
  }

  @Transactional
  public void addMedia(Long listingId, Integer userId, SaveMediaRequest req) {
    listingService.assertOwner(listingId, userId);

    if (!req.publicId().startsWith("listings/" + listingId + "/")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid public id");
    }
    boolean video = "video".equals(req.resourceType());
    long maxBytes = (video ? 100L : 10L) * 1024 * 1024;
    if (req.bytes() > maxBytes) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File too large");
    }

    long existing = mediaRepository.countByListingId(listingId);
    ListingMedia media = new ListingMedia();
    media.setListingId(listingId);
    media.setPublicId(req.publicId());
    media.setResourceType(req.resourceType());
    media.setFormat(req.format());
    media.setBytes(req.bytes());
    media.setPosition((short) existing);
    media.setCover(existing == 0 && !video);
    mediaRepository.save(media);
  }
}