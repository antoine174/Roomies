package com.rommies.entity;

import com.rommies.enums.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void noArgsConstructorAndGettersSettersWork() {
        User user = new User();

        user.setId(1L);
        user.setFirebaseUid("uid_123");
        user.setUsername("mark");
        user.setEmail("mark@example.com");
        user.setRole(Role.SEEKER);
        user.setProfilePic("profile.png");
        user.setPhoneNumber("0123456789");

        assertEquals(1L, user.getId());
        assertEquals("uid_123", user.getFirebaseUid());
        assertEquals("mark", user.getUsername());
        assertEquals("mark@example.com", user.getEmail());
        assertEquals(Role.SEEKER, user.getRole());
        assertEquals("profile.png", user.getProfilePic());
        assertEquals("0123456789", user.getPhoneNumber());
    }

    @Test
    void allArgsConstructorPopulatesFields() {
        User user = new User(2L, "uid_456", "jane", "jane@example.com",
                Role.ADMIN, "jane.png", "0111111111");

        assertEquals(2L, user.getId());
        assertEquals("uid_456", user.getFirebaseUid());
        assertEquals("jane", user.getUsername());
        assertEquals("jane@example.com", user.getEmail());
        assertEquals(Role.ADMIN, user.getRole());
        assertEquals("jane.png", user.getProfilePic());
        assertEquals("0111111111", user.getPhoneNumber());
    }
}
