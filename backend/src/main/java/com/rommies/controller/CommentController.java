package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.CommentResponseDto;
import com.rommies.dto.CreateCommentRequestDto;
import com.rommies.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings/{listingId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public List<CommentResponseDto> getListingComments(@PathVariable Long listingId) {
        return commentService.getListingComments(listingId);
    }

    @PostMapping
    public ResponseEntity<CommentResponseDto> addListingComment(
            @PathVariable Long listingId,
            @AuthenticationPrincipal AuthenticationDto auth,
            @Valid @RequestBody CreateCommentRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.addListingComment(listingId, auth, request));
    }
}
