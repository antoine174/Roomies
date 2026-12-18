package com.rommies.service;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.ApiErrorResponse;
import com.rommies.dto.SignupRequestDto;
import com.rommies.dto.UserResponseDto;
import com.rommies.entity.Habits;
import com.rommies.entity.User;
import com.rommies.enums.AccountStatus;
import com.rommies.enums.Role;
import com.rommies.repository.HabitsRepository;
import com.rommies.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final HabitsRepository habitsRepository;

    public UserService(UserRepository userRepository, HabitsRepository habitsRepository) {
        this.userRepository = userRepository;
        this.habitsRepository = habitsRepository;
    }

    public ResponseEntity<?> login(AuthenticationDto authenticationDto) {
        if (authenticationDto == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }
        User user = userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid()).orElse(null);

        if (user != null) {
            if (user.getAccountStatus() != AccountStatus.ACTIVE) {
                return accountBannedResponse();
            }
            return ResponseEntity.ok(toUserResponse(user));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
    }

    public ResponseEntity<?> signup(AuthenticationDto authenticationDto, SignupRequestDto signupRequest) {
        if (authenticationDto == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }
        Role targetRole = (signupRequest != null && signupRequest.getRole() != null)
                ? signupRequest.getRole()
                : Role.SEEKER;
        if (targetRole == Role.ADMIN) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid role. Allowed roles are LISTER or SEEKER.");
        }
        Optional<User> existingUser = userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid());
        if (existingUser.isPresent() && existingUser.get().getAccountStatus() != AccountStatus.ACTIVE) {
            return accountBannedResponse();
        }
        if (existingUser.isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Account already exists. Please sign in instead.");
        }

        User newUser = new User();
        newUser.setFirebaseUid(authenticationDto.getFirebaseUid());
        newUser.setEmail(authenticationDto.getEmail());
        newUser.setUsername(authenticationDto.getEmail().split("@")[0]);
        newUser.setRole(targetRole);
        newUser.setVerified(false);
        User savedUser = userRepository.save(newUser);
        return ResponseEntity.ok(toUserResponse(savedUser));
    }

    public ResponseEntity<?> getCurrentUser(AuthenticationDto authenticationDto) {
        if (authenticationDto == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }
        User user = userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            return accountBannedResponse();
        }
        return ResponseEntity.ok(toUserResponse(user));
    }

    private UserResponseDto toUserResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.isVerified()
        );
    }

    private ResponseEntity<ApiErrorResponse> accountBannedResponse() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiErrorResponse("ACCOUNT_BANNED", "Account is unavailable."));
    }

    public ResponseEntity<?> getCurrentUserHabits(AuthenticationDto authenticationDto) {
        if (authenticationDto == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }
        return userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid())
                .<ResponseEntity<?>>map(user -> ResponseEntity.ok(user.getHabits()))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found"));
    }

    public ResponseEntity<?> updateCurrentUserHabits(AuthenticationDto authenticationDto, List<Long> habitIds) {
        if (authenticationDto == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }
        Optional<User> userOpt = userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
        User user = userOpt.get();
        List<Habits> selected = habitsRepository.findAllById(habitIds);
        user.setHabits(selected);
        User saved = userRepository.save(user);
        return ResponseEntity.ok(saved.getHabits());
    }

    public ResponseEntity<?> getUserHabits(Long id) {
        return userRepository.findById(id)
                .map(user -> ResponseEntity.ok(user.getHabits()))
                .orElse(ResponseEntity.notFound().build());
    }

    public ResponseEntity<?> updateUserHabits(Long userId, List<Long> habitIds) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        User user = userOpt.get();
        List<Habits> selected = habitsRepository.findAllById(habitIds);
        user.setHabits(selected);
        User saved = userRepository.save(user);
        return ResponseEntity.ok(saved.getHabits());
    }

    public ResponseEntity<?> getUser(Long id) {
        User user = userRepository.findById(id).orElse(null);

        if (user != null) {
            return ResponseEntity.ok(toUserResponse(user));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
    }
}
