package com.rommies.controller;

import com.rommies.dto.AuthenticationDto;
import com.rommies.dto.SignupRequestDto;
import com.rommies.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@AuthenticationPrincipal AuthenticationDto authenticationDto) {
        return userService.login(authenticationDto);
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @RequestBody(required = false) SignupRequestDto signupRequest) {
        return userService.signup(authenticationDto, signupRequest);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal AuthenticationDto authenticationDto) {
        return userService.getCurrentUser(authenticationDto);
    }

    @GetMapping("/habits")
    public ResponseEntity<?> getCurrentUserHabits(@AuthenticationPrincipal AuthenticationDto authenticationDto) {
        return userService.getCurrentUserHabits(authenticationDto);
    }

    @PutMapping("/habits")
    public ResponseEntity<?> updateCurrentUserHabits(
            @AuthenticationPrincipal AuthenticationDto authenticationDto,
            @RequestBody List<Long> habitIds) {
        return userService.updateCurrentUserHabits(authenticationDto, habitIds);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }

    @GetMapping("/{id}/habits")
    public ResponseEntity<?> getUserHabits(@PathVariable Long id) {
        return userService.getUserHabits(id);
    }

    @PutMapping("/{id}/habits")
    public ResponseEntity<?> updateUserHabits(@PathVariable Long id, @RequestBody List<Long> habitIds) {
        return userService.updateUserHabits(id, habitIds);
    }
}
