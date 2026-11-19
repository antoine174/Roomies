package com.rommies.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
public class Listing {
    @Id
    UUID listingId;
    String ownerUsername;

    public UUID getListingId() {
        return listingId;
    }
    public String getOwnerUsername() {
        return ownerUsername;
    }
}
