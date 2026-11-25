package com.rommies;

import com.rommies.dto.ListingCardDto;
import com.rommies.dto.ListingDetailsDto;
import com.rommies.entity.ListingMedia;
import com.rommies.mapper.ListingMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ListingMapperTest {

    private static ListingMedia media(String publicId, String format) {
        ListingMedia m = new ListingMedia();
        m.setPublicId(publicId);
        m.setFormat(format);
        return m;
    }

    @Test
    void toDetails_buildsCloudinaryUrl_withFormat() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingDetailsDto dto = mapper.toDetails(
                ListingTestData.detailsRow(), List.of(media("rooms/a1", "jpg")));

        assertThat(dto.imageUrls())
                .containsExactly("https://res.cloudinary.com/demo/image/upload/rooms/a1.jpg");
    }

    @Test
    void toDetails_buildsUrl_withoutExtension_whenFormatNull() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingDetailsDto dto = mapper.toDetails(
                ListingTestData.detailsRow(), List.of(media("rooms/a1", null)));

        assertThat(dto.imageUrls())
                .containsExactly("https://res.cloudinary.com/demo/image/upload/rooms/a1");
    }

    @Test
    void toDetails_skipsMedia_withoutPublicId() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingDetailsDto dto = mapper.toDetails(
                ListingTestData.detailsRow(), List.of(new ListingMedia()));

        assertThat(dto.imageUrls()).isEmpty();
    }

    @Test
    void toDetails_hasNoImages_whenCloudNameBlank() {
        ListingMapper mapper = new ListingMapper("");

        ListingDetailsDto dto = mapper.toDetails(
                ListingTestData.detailsRow(), List.of(media("rooms/a1", "jpg")));

        assertThat(dto.imageUrls()).isEmpty();
    }

    @Test
    void toDetails_copiesRowFields_andSetsAvailable() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingDetailsDto dto = mapper.toDetails(ListingTestData.detailsRow(), List.of());

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.title()).isEqualTo("Room in Smouha");
        assertThat(dto.areaName()).isEqualTo("Smouha");
        assertThat(dto.available()).isTrue();
    }

    @Test
    void toCard_setsAvailableTrue_whenSpotsGreaterThanZero() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingCardDto dto = mapper.toCard(ListingTestData.cardRow(2));

        assertThat(dto.available()).isTrue();
    }

    @Test
    void toCard_setsAvailableFalse_whenNoSpots() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingCardDto dto = mapper.toCard(ListingTestData.cardRow(0));

        assertThat(dto.available()).isFalse();
    }

    @Test
    void toCard_buildsCoverUrl() {
        ListingMapper mapper = new ListingMapper("demo");

        ListingCardDto dto = mapper.toCard(ListingTestData.cardRow(1));

        assertThat(dto.coverUrl())
                .isEqualTo("https://res.cloudinary.com/demo/image/upload/rooms/a1.jpg");
    }

    @Test
    void toCard_coverUrlIsNull_whenCloudNameBlank() {
        ListingMapper mapper = new ListingMapper("");

        ListingCardDto dto = mapper.toCard(ListingTestData.cardRow(1));

        assertThat(dto.coverUrl()).isNull();
    }
}