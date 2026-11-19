package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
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
        AuthenticationDto dto = new AuthenticationDto("user@example.com", "uid_123");
        ResponseEntity<?> expected = ResponseEntity.ok().build();
        doReturn(expected).when(service).login(dto);

        assertSame(expected, controller.login(dto));
        verify(service).login(dto);
    }

    @Test
    void loginPassesNullPrincipalToServiceWhenNotAuthenticated() {
        ResponseEntity<?> expected = ResponseEntity.notFound().build();
        doReturn(expected).when(service).login(null);

        assertSame(expected, controller.login(null));
        verify(service).login(null);
    }

    @Test
    void signupDelegatesToService() {
        AuthenticationDto dto = new AuthenticationDto("new@example.com", "uid_new");
        ResponseEntity<?> expected = ResponseEntity.ok(new User());
        doReturn(expected).when(service).signup(dto);

        assertSame(expected, controller.signup(dto));
        verify(service).signup(dto);
    }

    @Test
    void signupPassesNullPrincipalToServiceWhenNotAuthenticated() {
        ResponseEntity<?> expected = ResponseEntity.status(409).build();
        doReturn(expected).when(service).signup(null);

        assertSame(expected, controller.signup(null));
        verify(service).signup(null);
    }

    @Test
    void getUserDelegatesToService() {
        ResponseEntity<?> expected = ResponseEntity.ok().build();
        doReturn(expected).when(service).getUser(12L);

        assertSame(expected, controller.getUser(12L));
        verify(service).getUser(12L);
    }
}
