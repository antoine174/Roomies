package com.rommies.repository;

import com.rommies.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.rommies.dto.CommentResponseDto;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("""
            select new com.rommies.dto.CommentResponseDto(
                c.id, c.listingId, u.id, u.username, c.content, c.createdAt, r.score)
            from Comment c
            join User u on u.id = c.userId
            left join ListingRating r on r.listingId = c.listingId and r.userId = c.userId
            where c.listingId = :listingId
            order by c.createdAt, c.id
            """)
    List<CommentResponseDto> findResponsesByListingId(@Param("listingId") Long listingId);
}
