package com.rommies.repository;

import com.rommies.entity.Habits;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HabitsRepository extends JpaRepository<Habits, Long> {
    Optional<Habits> findByName(String name);
    List<Habits> findByCategoryIgnoreCase(String category);
    List<Habits> findByCategory(String category);
}
