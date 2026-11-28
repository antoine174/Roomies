/** Mirrors backend com.rommies.entity.Category */
export interface Category {
  categoryId: number
  name: string
}

/** Mirrors backend com.rommies.entity.Habits */
export interface Habit {
  id: number
  name: string
  description: string
  category?: string
  categories?: Category[]
}

/** Mirrors backend com.rommies.dto.CreateHabitDto */
export interface CreateHabitDto {
  name: string
  description: string
  category: string
}
