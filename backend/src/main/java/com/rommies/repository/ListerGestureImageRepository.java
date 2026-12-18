package com.rommies.repository;

import com.rommies.entity.ListerGestureImage;
import com.rommies.enums.VerificationGestureType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ListerGestureImageRepository extends JpaRepository<ListerGestureImage, Long> {
    List<ListerGestureImage> findByUserId(Long userId);
    Optional<ListerGestureImage> findByUserIdAndGestureType(Long userId, VerificationGestureType gestureType);
}
