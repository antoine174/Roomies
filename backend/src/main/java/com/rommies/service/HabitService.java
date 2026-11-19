package com.rommies.service;

import com.rommies.dto.CreateHabitDto;
import com.rommies.entity.HabitCategory;
import com.rommies.entity.Habits;
import com.rommies.repository.HabitsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class HabitService {

    private final HabitsRepository habitsRepository;

    public HabitService(HabitsRepository habitsRepository) {
        this.habitsRepository = habitsRepository;
    }

    public ResponseEntity<?> getHabit(Long id) {
        return habitsRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public ResponseEntity<?> getHabitByName(String name) {
        return habitsRepository.findByNameIgnoreCase(name.trim())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public ResponseEntity<?> getHabitByCategory(String category) {
        return ResponseEntity.ok(habitsRepository.findByCategories_NameIgnoreCase(category));
    }

    public ResponseEntity<?> getAllHabits() {
        return ResponseEntity.ok(habitsRepository.findAll());
    }

    public ResponseEntity<?> createHabit(CreateHabitDto dto) {
        String name = dto.getName().trim();

        if (habitsRepository.existsByNameIgnoreCase(name)) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("A habit with the name '" + name + "' already exists.");
        }

        Habits habit = new Habits();
        habit.setName(name);
        habit.setDescription(dto.getDescription().trim());
        habit.setCategory(dto.getCategory());

        Habits savedHabit = habitsRepository.save(habit);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedHabit);
    }
}