package com.rommies.service;

import com.rommies.entity.User;
import com.rommies.repository.HabitsRepository;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository repository;
    private HabitsRepository habitsRepository;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        habitsRepository = mock(HabitsRepository.class);
        service = new UserService(repository, habitsRepository);
    }

    @Test
    void loginReturnsUserForValidCredentials() {
        User user = new User();
        user.setEmail("mark@example.com");
        user.setPassword("correctPassword");

        User existingUser = new User();
        existingUser.setEmail("mark@example.com");
        existingUser.setPassword("correctPassword");

        when(repository.findByEmail("mark@example.com")).thenReturn(Optional.of(existingUser));

        ResponseEntity<?> response = service.login(user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(existingUser, response.getBody());
    }

    @Test
    void loginReturnsUnauthorizedWhenEmailDoesNotExist() {
        User user = new User();
        user.setEmail("nonexistent@example.com");
        user.setPassword("password");

        when(repository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = service.login(user);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid credentials", response.getBody());
    }

    @Test
    void loginReturnsUnauthorizedForWrongPassword() {
        User user = new User();
        user.setEmail("mark@example.com");
        user.setPassword("wrongPassword");

        User existingUser = new User();
        existingUser.setEmail("mark@example.com");
        existingUser.setPassword("correctPassword");

        when(repository.findByEmail("mark@example.com")).thenReturn(Optional.of(existingUser));

        ResponseEntity<?> response = service.login(user);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid credentials", response.getBody());
    }

    @Test
    void getUserReturnsUserWhenFound() {
        User user = new User();
        user.setId(5L);

        when(repository.findById(5L)).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.getUser(5L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(user, response.getBody());
    }

    @Test
    void getUserReturnsNotFoundWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = service.getUser(99L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
    }
}
