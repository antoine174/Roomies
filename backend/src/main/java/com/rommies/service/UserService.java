package com.rommies.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.UserResponseDto;
import com.rommies.entity.User;
import com.rommies.enums.Role;
import com.rommies.repository.UserRepository;
import com.rommies.enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public ResponseEntity<?> login(AuthenticationDto authenticationDto) {
        User user = userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid()).orElse(null);

        if (user != null) {
            UserResponseDto userResponse = new UserResponseDto( user.getUsername(), user.getEmail(), user.getRole());
            return ResponseEntity.ok(userResponse);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
    }

    public ResponseEntity<?> signup(AuthenticationDto authenticationDto) {
        if (userRepository.findByFirebaseUid(authenticationDto.getFirebaseUid()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Account already exists. Please sign in instead.");
        }

        User newUser = new User();
        newUser.setFirebaseUid(authenticationDto.getFirebaseUid());
        newUser.setEmail(authenticationDto.getEmail());
        newUser.setUsername(authenticationDto.getEmail().split("@")[0]);
        newUser.setRole(Role.SEEKER);
        userRepository.save(newUser);  
        User savedUser = userRepository.save(newUser);
        UserResponseDto userResponse = new UserResponseDto(
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
        return ResponseEntity.ok(userResponse);
    }

    public ResponseEntity<?> getUser(Long id) {
        User user = userRepository.findById(id).orElse(null);

        if (user != null) {
            UserResponseDto userResponse = new UserResponseDto( user.getUsername(), user.getEmail(), user.getRole());
            return ResponseEntity.ok(userResponse);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }
    }
}
