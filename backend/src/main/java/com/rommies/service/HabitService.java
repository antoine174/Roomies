package com.rommies.service;

import com.rommies.dto.CreateHabitDto;
import com.rommies.entity.Category;
import com.rommies.entity.Habits;
import com.rommies.repository.CategoryRepository;
import com.rommies.repository.HabitsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HabitService {

    private final HabitsRepository habitsRepository;
    private final CategoryRepository categoryRepository;

    public HabitService(HabitsRepository habitsRepository, CategoryRepository categoryRepository) {
        this.habitsRepository = habitsRepository;
        this.categoryRepository = categoryRepository;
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

        // Resolve or create the category
        String categoryName = dto.getCategory().trim();
        Category category = categoryRepository.findByNameIgnoreCase(categoryName)
                .orElseGet(() -> categoryRepository.save(new Category(null, categoryName, List.of())));

        Habits habit = new Habits();
        habit.setName(name);
        habit.setDescription(dto.getDescription().trim());
        habit.setCategories(List.of(category));

        Habits savedHabit = habitsRepository.save(habit);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedHabit);
    }
}
