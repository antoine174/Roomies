package com.rommies.entity;

import com.rommies.enums.VerificationGestureType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "lister_gesture_image",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_lister_gesture_user_type",
                columnNames = {"user_id", "gesture_type"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ListerGestureImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "gesture_type", nullable = false, length = 50)
    private VerificationGestureType gestureType;

    @Column(name = "public_id", nullable = false, unique = true, columnDefinition = "text")
    private String publicId;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt = Instant.now();
}
