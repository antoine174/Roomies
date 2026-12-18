package com.rommies.middleware;

import com.google.firebase.auth.FirebaseToken;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;
import com.rommies.repository.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FirebaseAuthFilterTest {

    private UserRepository userRepository;
    private FirebaseIdentityProvider identityProvider;
    private FirebaseAuthFilter filter;
    private FirebaseToken token;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() throws Exception {
        userRepository = mock(UserRepository.class);
        identityProvider = mock(FirebaseIdentityProvider.class);
        filter = new FirebaseAuthFilter(userRepository, identityProvider);
        token = mock(FirebaseToken.class);
        request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        response = new MockHttpServletResponse();
        filterChain = mock(FilterChain.class);

        when(token.getUid()).thenReturn("firebase-user");
        when(token.getEmail()).thenReturn("user@example.com");
        when(token.getClaims()).thenReturn(Map.of("token_version", 0));
        when(identityProvider.verifyIdToken("valid-token", false)).thenReturn(token);
        when(identityProvider.verifyIdToken("valid-token", true)).thenReturn(token);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsBannedAccountWithStableStructuredErrorBeforeTokenRefreshCheck() throws Exception {
        User user = user(AccountStatus.BANNED_SPAM, 0);
        when(userRepository.findByFirebaseUid("firebase-user")).thenReturn(Optional.of(user));

        filter.doFilter(request, response, filterChain);

        assertEquals(403, response.getStatus());
        assertEquals("{\"code\":\"ACCOUNT_BANNED\",\"message\":\"Account is unavailable.\"}",
                response.getContentAsString());
        verify(identityProvider, never()).verifyIdToken("valid-token", true);
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void rejectsTokenWhoseVersionWasRevoked() throws Exception {
        User user = user(AccountStatus.ACTIVE, 1);
        when(userRepository.findByFirebaseUid("firebase-user")).thenReturn(Optional.of(user));

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertEquals("{\"code\":\"TOKEN_VERSION_MISMATCH\",\"message\":\"Authentication failed.\"}",
                response.getContentAsString());
        verify(identityProvider, never()).verifyIdToken("valid-token", true);
    }

    @Test
    void acceptsActiveAccountAndChecksProviderRevocation() throws Exception {
        User user = user(AccountStatus.ACTIVE, 0);
        when(userRepository.findByFirebaseUid("firebase-user")).thenReturn(Optional.of(user));

        filter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        assertEquals("firebase-user", SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal() instanceof com.rommies.dto.AuthenticationDto principal
                ? principal.getFirebaseUid()
                : null);
        verify(identityProvider).verifyIdToken("valid-token", true);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void rejectsBannedAccountBeforeProviderRevocationCheck() throws Exception {
        User user = user(AccountStatus.BANNED_SCAMMER, 0);
        when(userRepository.findByFirebaseUid("firebase-user")).thenReturn(Optional.of(user));

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(403, response.getStatus());
    }

    private User user(AccountStatus status, int tokenVersion) {
        User user = new User();
        user.setId(5L);
        user.setFirebaseUid("firebase-user");
        user.setRole(Role.SEEKER);
        user.setAccountStatus(status);
        user.setTokenVersion(tokenVersion);
        return user;
    }
}
