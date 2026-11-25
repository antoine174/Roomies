package com.rommies;

import com.cloudinary.Cloudinary;
import com.rommies.dto.SaveMediaRequest;
import com.rommies.entity.ListingMedia;
import com.rommies.repository.ListingMediaRepository;
import com.rommies.service.ListingMediaService;
import com.rommies.service.ListingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListingMediaServiceTest {

  @Mock Cloudinary cloudinary;
  @Mock ListingService listingService;
  @Mock ListingMediaRepository mediaRepository;
  private ListingMediaService service;

  @BeforeEach
  void setUp() {
    service = new ListingMediaService(cloudinary, listingService, mediaRepository,
        "key", "cloud", "secret");
  }

  @Test
  void createSignature_isRejected_whenUserIsNotOwner() {
    doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(listingService).assertOwner(1L, 7L);

    assertThatThrownBy(() -> service.createSignature(1L, 7L))
        .isInstanceOf(ResponseStatusException.class);
    verifyNoInteractions(cloudinary);
  }

  @Test
  void addMedia_rejectsPublicIdOutsideTheListingFolder() {
    var req = new SaveMediaRequest("listings/999/abc", "image", "jpg", 1000);

    assertThatThrownBy(() -> service.addMedia(1L, 7L, req))
        .isInstanceOfSatisfying(ResponseStatusException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verify(mediaRepository, never()).save(any());
  }

  @Test
  void addMedia_rejectsImageOver10MB() {
    var req = new SaveMediaRequest("listings/1/abc", "image", "jpg", 11L * 1024 * 1024);

    assertThatThrownBy(() -> service.addMedia(1L, 7L, req))
        .isInstanceOf(ResponseStatusException.class);
  }

  @Test
  void addMedia_firstImageBecomesCover() {
    when(mediaRepository.countByListId(1L)).thenReturn(0L);

    service.addMedia(1L, 7L, new SaveMediaRequest("listings/1/abc", "image", "jpg", 5000));

    ArgumentCaptor<ListingMedia> captor = ArgumentCaptor.forClass(ListingMedia.class);
    verify(mediaRepository).save(captor.capture());
    assertThat(captor.getValue().isCover()).isTrue();
    assertThat(captor.getValue().getPosition()).isZero();
  }

  @Test
  void addMedia_secondImageIsNotCover() {
    when(mediaRepository.countByListId(1L)).thenReturn(1L);

    service.addMedia(1L, 7L, new SaveMediaRequest("listings/1/def", "image", "png", 5000));

    ArgumentCaptor<ListingMedia> captor = ArgumentCaptor.forClass(ListingMedia.class);
    verify(mediaRepository).save(captor.capture());
    assertThat(captor.getValue().isCover()).isFalse();
    assertThat(captor.getValue().getPosition()).isEqualTo((short) 1);
  }
}
