package com.rommies.dto;

import java.time.Instant;

public record CommentResponseDto(
        Long id,
        Long listingId,
        Long userId,
        String username,
        String content,
        Instant createdAt,
        Integer rating
) {
}
