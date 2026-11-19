package com.rommies.repository;

import com.rommies.entity.Habits;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HabitsRepository extends JpaRepository<Habits, Long> {
    Optional<Habits> findByName(String name);
    Optional<Habits> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
    List<Habits> findByCategories_NameIgnoreCase(String category);
}
