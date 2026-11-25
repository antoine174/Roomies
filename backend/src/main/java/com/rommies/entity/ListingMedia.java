package com.rommies.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "listing_media")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ListingMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "media_id")
    private Long id;

    @Column(name = "list_id", nullable = false)
    private Long listId;

    @Column(name = "resource_type", nullable = false, length = 20)
    private String resourceType;

    @Column(name = "public_id", nullable = false, unique = true)
    private String publicId;

    @Column(length = 20)
    private String format;

    @Column(name = "size_bytes")
    private Long bytes;

    @Column(nullable = false)
    private Short position = 0;

    @Column(name = "is_cover", nullable = false)
    private boolean cover;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
