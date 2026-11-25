package com.rommies.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateHabitDto {

    @NotBlank(message = "Habit name is required")
    private String name;

    @NotBlank(message = "Habit description is required")
    private String description;

    @NotNull(message = "Habit category is required")
    private String category;
}