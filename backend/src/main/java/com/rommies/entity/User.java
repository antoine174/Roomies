package com.rommies.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    @Column (name = "firebase_uid", nullable = false, unique = true)
    private String firebaseUid;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "profile_pic")
    private String profilePic;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @JsonIgnore
    @Column(name = "account_status", nullable = false, length = 30)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @JsonIgnore
    @Column(name = "banned_at")
    private Instant bannedAt;

    @JsonIgnore
    @Column(name = "banned_by")
    private Long bannedBy;

    @JsonIgnore
    @Column(name = "ban_reason", columnDefinition = "text")
    private String banReason;

    @JsonIgnore
    @Column(name = "token_version", nullable = false)
    private Integer tokenVersion = 0;

    @JsonIgnore
    @Column(name = "is_verified", nullable = false)
    private boolean isVerified = false;

    @JsonIgnore
    @Column(name = "gov_id_image", columnDefinition = "text")
    private String govIdImage;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_habits",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "habit_id")
    )
    @JsonIgnoreProperties("users")
    private List<Habits> habits = new ArrayList<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_favorites",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "list_id")
    )
    @JsonIgnore
    private Set<Listing> favoriteListings = new LinkedHashSet<>();

    public User(Long id, String firebaseUid, String username, String email, Role role, String profilePic, String phoneNumber) {
        this.id = id;
        this.firebaseUid = firebaseUid;
        this.username = username;
        this.email = email;
        this.role = role;
        this.profilePic = profilePic;
        this.phoneNumber = phoneNumber;
        this.habits = new ArrayList<>();
    }
}
