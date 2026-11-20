package com.rommies.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "listing_media")
public class ListingMedia {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "media_id")
  private Long id;

  @Column(name = "listing_id", nullable = false)
  private Long listingId;

  @Column(name = "public_id", nullable = false, unique = true, length = 255)
  private String publicId;

  @Column(name = "resource_type", nullable = false, length = 10)
  private String resourceType;          // "image" or "video"

  @Column(length = 10)
  private String format;

  private Long bytes;

  @Column(nullable = false)
  private short position;

  @Column(name = "is_cover", nullable = false)
  private boolean cover;

  // filled by the database default (now()), so Hibernate never writes it
  @Column(name = "created_at", insertable = false, updatable = false)
  private Instant createdAt;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Long getListingId() { return listingId; }
  public void setListingId(Long listingId) { this.listingId = listingId; }

  public String getPublicId() { return publicId; }
  public void setPublicId(String publicId) { this.publicId = publicId; }

  public String getResourceType() { return resourceType; }
  public void setResourceType(String resourceType) { this.resourceType = resourceType; }

  public String getFormat() { return format; }
  public void setFormat(String format) { this.format = format; }

  public Long getBytes() { return bytes; }
  public void setBytes(Long bytes) { this.bytes = bytes; }

  public short getPosition() { return position; }
  public void setPosition(short position) { this.position = position; }

  public boolean isCover() { return cover; }
  public void setCover(boolean cover) { this.cover = cover; }

  public Instant getCreatedAt() { return createdAt; }
}