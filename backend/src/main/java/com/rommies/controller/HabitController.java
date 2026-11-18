package com.rommies.controller;

import com.rommies.entity.Habits;
import com.rommies.service.HabitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/habits")
public class HabitController {

    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @GetMapping
    public ResponseEntity<?> getAllHabits() {
        return habitService.getAllHabits();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getHabit(@PathVariable Long id) {
        return habitService.getHabit(id);
    }

    @GetMapping("/allHabits")
    public ResponseEntity<?> getAllHabitsAlias() {
        return habitService.getAllHabits();
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<?> getHabitByCategory(@PathVariable String category) {
        return habitService.getHabitByCategory(category);
    }

 
    @GetMapping("/habitbyname/{name}")
    public ResponseEntity<?> getHabitByName(@PathVariable String name) {
        return habitService.getHabitByName(name);
    }

    @PostMapping
    public ResponseEntity<?> createHabit(@RequestBody Habits habit) {
        return habitService.createHabit(habit);
    }
}
