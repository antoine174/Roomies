package com.rommies.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void noArgsConstructorAndGettersSettersWork() {
        User user = new User();

        user.setId(1L);
        user.setUsername("mark");
        user.setPassword("password");
        user.setEmail("mark@example.com");
        user.setRole("USER");
        user.setProfilePic("profile.png");
        user.setPhoneNumber("0123456789");

        assertEquals(1L, user.getId());
        assertEquals("mark", user.getUsername());
        assertEquals("password", user.getPassword());
        assertEquals("mark@example.com", user.getEmail());
        assertEquals("USER", user.getRole());
        assertEquals("profile.png", user.getProfilePic());
        assertEquals("0123456789", user.getPhoneNumber());
    }

    @Test
    void allArgsConstructorPopulatesFields() {
        User user = new User(2L, "jane", "secret", "jane@example.com",
                "ADMIN", "jane.png", "0111111111");

        assertEquals(2L, user.getId());
        assertEquals("jane", user.getUsername());
        assertEquals("secret", user.getPassword());
        assertEquals("jane@example.com", user.getEmail());
        assertEquals("ADMIN", user.getRole());
        assertEquals("jane.png", user.getProfilePic());
        assertEquals("0111111111", user.getPhoneNumber());
    }
}
