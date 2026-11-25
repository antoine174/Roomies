package com.rommies.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "listing_media")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ListingMedia {

    @Id
    @Column(name = "media_id")
    private long id;

    @Column(name = "list_id")
    private Long listId;

    private Short position;         // the display order of a listing’s photos

    @Column(name = "public_id")
    private String publicId;

    private String format;

    @Column(name = "is_cover")
    private boolean cover;

}
