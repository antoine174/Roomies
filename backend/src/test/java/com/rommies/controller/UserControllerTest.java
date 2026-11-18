package com.rommies.controller;

import com.rommies.entity.User;
import com.rommies.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class UserControllerTest {

    private UserService service;
    private UserController controller;

    @BeforeEach
    void setUp() {
        service = mock(UserService.class);
        controller = new UserController(service);
    }

    @Test
    void loginDelegatesToService() {
        User user = new User();
        ResponseEntity<?> expected = ResponseEntity.ok(user);
        doReturn(expected).when(service).login(user);

        assertSame(expected, controller.login(user));
        verify(service).login(user);
    }

    @Test
    void getUserDelegatesToService() {
        ResponseEntity<?> expected = ResponseEntity.ok().build();
        doReturn(expected).when(service).getUser(12L);

        assertSame(expected, controller.getUser(12L));
        verify(service).getUser(12L);
    }

    @Test
    void getAllUsersDelegatesToService() {
        ResponseEntity<?> expected = ResponseEntity.ok().build();
        doReturn(expected).when(service).getAllUsers();

        assertSame(expected, controller.getAllUsers());
        verify(service).getAllUsers();
    }
}
