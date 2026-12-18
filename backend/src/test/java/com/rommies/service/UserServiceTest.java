package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ApiErrorResponse;
import com.rommies.dto.SignupRequestDto;
import com.rommies.dto.UserResponseDto;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.repository.HabitsRepository;
import com.rommies.enums.Role;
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
    private HabitsRepository habitsRepository;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        habitsRepository = mock(HabitsRepository.class);
        service = new UserService(repository, habitsRepository);
    }

    @Test
    void loginReturnsUserResponseWhenFirebaseUidExists() {
        User user = new User(1L, "uid_abc", "mark", "mark@example.com", Role.SEEKER, null, null);
        when(repository.findByFirebaseUid("uid_abc")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.login(new AuthenticationDto("mark@example.com", "uid_abc"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        UserResponseDto body = (UserResponseDto) response.getBody();
        assertNotNull(body);
        assertEquals(1L, body.getId());
        assertEquals("mark", body.getUsername());
        assertEquals("mark@example.com", body.getEmail());
        assertEquals(Role.SEEKER, body.getRole());
        assertFalse(body.isVerified());
    }

    @Test
    void loginReturnsVerifiedTrueForApprovedLister() {
        User user = new User(2L, "uid_verified", "host", "host@example.com", Role.LISTER, null, null);
        user.setVerified(true);
        when(repository.findByFirebaseUid("uid_verified")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.login(new AuthenticationDto("host@example.com", "uid_verified"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        UserResponseDto body = (UserResponseDto) response.getBody();
        assertNotNull(body);
        assertEquals(Role.LISTER, body.getRole());
        assertTrue(body.isVerified());
    }

    @Test
    void loginReturnsNotFoundWhenFirebaseUidDoesNotExist() {
        when(repository.findByFirebaseUid("uid_unknown")).thenReturn(Optional.empty());

        ResponseEntity<?> response = service.login(new AuthenticationDto("nobody@example.com", "uid_unknown"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("User not found", response.getBody());
    }

    @Test
    void loginReturnsStructuredSuspendedAccountErrorForBannedUser() {
        User user = new User(4L, "uid_banned", "banned", "banned@example.com", Role.SEEKER, null, null);
        user.setAccountStatus(AccountStatus.BANNED_SPAM);
        when(repository.findByFirebaseUid("uid_banned")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.login(new AuthenticationDto("banned@example.com", "uid_banned"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(new ApiErrorResponse("ACCOUNT_BANNED", "Account is unavailable."), response.getBody());
    }

    @Test
    void signupReturnsSameSuspendedAccountErrorForBannedUser() {
        User user = new User(4L, "uid_banned", "banned", "banned@example.com", Role.SEEKER, null, null);
        user.setAccountStatus(AccountStatus.BANNED_SCAMMER);
        when(repository.findByFirebaseUid("uid_banned")).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.signup(
                new AuthenticationDto("banned@example.com", "uid_banned"),
                new SignupRequestDto(Role.SEEKER));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(new ApiErrorResponse("ACCOUNT_BANNED", "Account is unavailable."), response.getBody());
        verify(repository, never()).save(any());
    }

    @Test
    void signupCreatesAndReturnsNewUserWhenFirebaseUidIsNew() {
        when(repository.findByFirebaseUid("uid_new")).thenReturn(Optional.empty());
        User savedUser = new User(2L, "uid_new", "jane", "jane@example.com", Role.SEEKER, null, null);
        when(repository.save(any(User.class))).thenReturn(savedUser);

        ResponseEntity<?> response = service.signup(
                new AuthenticationDto("jane@example.com", "uid_new"),
                new SignupRequestDto(Role.SEEKER)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        UserResponseDto body = (UserResponseDto) response.getBody();
        assertNotNull(body);
        assertEquals("jane", body.getUsername());
        verify(repository).save(any(User.class));
    }

    @Test
    void signupReturnsConflictWhenUserAlreadyExists() {
        User existing = new User(3L, "uid_existing", "admin", "admin@example.com", Role.ADMIN, null, null);
        when(repository.findByFirebaseUid("uid_existing")).thenReturn(Optional.of(existing));

        ResponseEntity<?> response = service.signup(
                new AuthenticationDto("admin@example.com", "uid_existing"),
                new SignupRequestDto(Role.SEEKER)
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Account already exists. Please sign in instead.", response.getBody());
        verify(repository, never()).save(any());
    }

    @Test
    void signupSetsUsernameToEmailLocalPart() {
        when(repository.findByFirebaseUid("uid_x")).thenReturn(Optional.empty());
        when(repository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        service.signup(new AuthenticationDto("hello@rommies.com", "uid_x"), new SignupRequestDto(Role.SEEKER));

        verify(repository).save(argThat(u -> "hello".equals(u.getUsername())));
    }

    @Test
    void signupDefaultsRoleToSeekerWhenRoleIsNotSpecified() {
        when(repository.findByFirebaseUid("uid_y")).thenReturn(Optional.empty());
        when(repository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        service.signup(new AuthenticationDto("test@rommies.com", "uid_y"), null);

        verify(repository).save(argThat(u -> Role.SEEKER == u.getRole()));
    }

    @Test
    void signupSetsRoleToLister() {
        when(repository.findByFirebaseUid("uid_lister")).thenReturn(Optional.empty());
        when(repository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(11L);
            return u;
        });

        ResponseEntity<?> response = service.signup(
                new AuthenticationDto("host@rommies.com", "uid_lister"),
                new SignupRequestDto(Role.LISTER)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        UserResponseDto body = (UserResponseDto) response.getBody();
        assertNotNull(body);
        assertEquals(Role.LISTER, body.getRole());
        assertFalse(body.isVerified());
        verify(repository).save(argThat(u -> Role.LISTER == u.getRole() && !u.isVerified()));
    }

    @Test
    void signupRejectsAdminRole() {
        ResponseEntity<?> response = service.signup(
                new AuthenticationDto("bad@rommies.com", "uid_bad"),
                new SignupRequestDto(Role.ADMIN)
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid role. Allowed roles are LISTER or SEEKER.", response.getBody());
        verify(repository, never()).save(any());
    }

    @Test
    void getUserReturnsUserResponseWhenFound() {
        User user = new User(7L, "uid_7", "alice", "alice@example.com", Role.LISTER, null, null);
        when(repository.findById(7L)).thenReturn(Optional.of(user));

        ResponseEntity<?> response = service.getUser(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        UserResponseDto body = (UserResponseDto) response.getBody();
        assertNotNull(body);
        assertEquals("alice", body.getUsername());
    }

    @Test
    void getUserReturnsNotFoundWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseEntity<?> response = service.getUser(99L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("User not found", response.getBody());
    }

    @Test
    void getCurrentUserReturnsLiveVerificationStatus() {
        User pending = new User(12L, "uid_pending", "pending", "pending@example.com", Role.LISTER, null, null);
        pending.setVerified(false);
        when(repository.findByFirebaseUid("uid_pending")).thenReturn(Optional.of(pending));

        ResponseEntity<?> pendingResponse = service.getCurrentUser(
                new AuthenticationDto("pending@example.com", "uid_pending"));
        assertEquals(HttpStatus.OK, pendingResponse.getStatusCode());
        UserResponseDto pendingBody = (UserResponseDto) pendingResponse.getBody();
        assertNotNull(pendingBody);
        assertFalse(pendingBody.isVerified());

        pending.setVerified(true);
        ResponseEntity<?> approvedResponse = service.getCurrentUser(
                new AuthenticationDto("pending@example.com", "uid_pending"));
        assertEquals(HttpStatus.OK, approvedResponse.getStatusCode());
        UserResponseDto approvedBody = (UserResponseDto) approvedResponse.getBody();
        assertNotNull(approvedBody);
        assertTrue(approvedBody.isVerified());
    }

    @Test
    void getCurrentUserReturnsUnauthorizedWhenNotAuthenticated() {
        ResponseEntity<?> response = service.getCurrentUser(null);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Not authenticated", response.getBody());
        verifyNoInteractions(repository);
    }

    @Test
    void getCurrentUserReturnsBannedErrorForSuspendedUser() {
        User banned = new User(13L, "uid_banned_me", "banned", "banned@example.com", Role.LISTER, null, null);
        banned.setAccountStatus(AccountStatus.BANNED_SCAMMER);
        when(repository.findByFirebaseUid("uid_banned_me")).thenReturn(Optional.of(banned));

        ResponseEntity<?> response = service.getCurrentUser(
                new AuthenticationDto("banned@example.com", "uid_banned_me"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(new ApiErrorResponse("ACCOUNT_BANNED", "Account is unavailable."), response.getBody());
    }

    @Test
    void updateCurrentUserHabitsDoesNotFlipIsVerified() {
        User lister = new User(14L, "uid_lister_habits", "host", "host@example.com", Role.LISTER, null, null);
        lister.setVerified(false);
        when(repository.findByFirebaseUid("uid_lister_habits")).thenReturn(Optional.of(lister));
        when(habitsRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of());
        when(repository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<?> response = service.updateCurrentUserHabits(
                new AuthenticationDto("host@example.com", "uid_lister_habits"),
                List.of(1L, 2L));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(lister.isVerified());
        verify(repository).save(argThat(u -> !u.isVerified()));
    }
}
