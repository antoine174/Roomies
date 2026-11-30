package com.rommies.repository;

import com.rommies.entity.BookingRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRequestRepository extends JpaRepository<BookingRequest, Long> {
    boolean existsByUserIdAndListIdAndActiveTrue(Long userId, Long listId);

    Optional<BookingRequest> findFirstByUserIdAndListIdOrderByRequestedAtDesc(Long userId, Long listId);

    List<BookingRequest> findByUserIdOrderByRequestedAtDesc(Long userId);
}
