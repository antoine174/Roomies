package com.rommies.service;

import com.rommies.entity.Habits;
import com.rommies.entity.User;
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

    public ResponseEntity<?> login(User user) {
        Optional<User> found = userRepository.findByEmail(user.getEmail());
        if (found.isPresent() && found.get().getPassword().equals(user.getPassword())) {
            return ResponseEntity.ok(found.get());
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
    }

    public ResponseEntity<?> getUser(Long id) {
        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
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
        return ResponseEntity.ok(saved);
    }
}
