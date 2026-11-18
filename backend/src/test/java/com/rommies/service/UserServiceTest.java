package com.rommies.service;

import com.rommies.entity.User;
import com.rommies.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository repository;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        service = new UserService(repository);
    }

    @Test
    void loginReturnsUserForValidCredentials() {
        User user = new User();
        user.setEmail("mark@example.com");
        user.setPassword("secret");
        when(repository.findByEmail("mark@example.com")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.login(user);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(user, response.getBody());
    }

    @Test
    void loginReturnsUnauthorizedWhenEmailDoesNotExist() {
        User user = new User();
        user.setEmail("missing@example.com");
        user.setPassword("secret");
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = service.login(user);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid credentials", response.getBody());
    }

    @Test
    void loginReturnsUnauthorizedForWrongPassword() {
        User stored = new User();
        stored.setEmail("mark@example.com");
        stored.setPassword("correct");
        User attempted = new User();
        attempted.setEmail("mark@example.com");
        attempted.setPassword("wrong");
        when(repository.findByEmail("mark@example.com")).thenReturn(Optional.of(stored));

        ResponseEntity<?> response = service.login(attempted);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid credentials", response.getBody());
    }

    @Test
    void getUserReturnsUserWhenFound() {
        User user = new User();
        user.setId(7L);
        when(repository.findById(7L)).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.getUser(7L);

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

    @Test
    void getAllUsersReturnsRepositoryList() {
        List<User> users = List.of(new User(), new User());
        when(repository.findAll()).thenReturn(users);

        ResponseEntity<?> response = service.getAllUsers();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(users, response.getBody());
        verify(repository).findAll();
    }
}
