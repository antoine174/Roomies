package com.rommies.repository;

import com.rommies.entity.BookingRequest;
import com.rommies.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRequestRepository extends JpaRepository<BookingRequest, Long> {
    boolean existsByUserIdAndListIdAndActiveTrue(Long userId, Long listId);

    boolean existsByUserIdAndListIdAndStatus(Long userId, Long listId, BookingStatus status);

    Optional<BookingRequest> findFirstByUserIdAndListIdOrderByRequestedAtDesc(Long userId, Long listId);

    List<BookingRequest> findByUserIdOrderByRequestedAtDesc(Long userId);

    List<BookingRequest> findByListIdOrderByRequestedAtDesc(Long listId);

    @Query("""
            select r from BookingRequest r
            join Listing l on l.listId = r.listId
            where l.listUserId = :listerId
            order by r.requestedAt desc
            """)
    List<BookingRequest> findByListerId(@Param("listerId") Long listerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from BookingRequest r where r.requestId = :id")
    Optional<BookingRequest> findByIdForUpdate(@Param("id") Long id);
}
