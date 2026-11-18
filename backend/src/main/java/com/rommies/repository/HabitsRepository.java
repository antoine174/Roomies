package com.rommies.repository;

import com.rommies.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Iterable;

@Repository
public interface HabitsRepository extends JpaRepository<Habit, Long> {
    Optional<Habit> findByName(String name);
    Optional<Habit> findById(Long id);
    Iterable<Habit> findByCategory(String category);
    
}