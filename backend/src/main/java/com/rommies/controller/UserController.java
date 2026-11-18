package com.rommies.controller;

import com.rommies.entity.User;
import com.rommies.service.UserService;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<?> login(@RequestBody User user) {
        return userService.login(user);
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
