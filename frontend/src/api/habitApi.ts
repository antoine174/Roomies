import { apiRequest } from './client'
import type { CreateHabitDto, Habit } from '../types/habit'

/**
 * Talks to backend HabitController (/habits)
 */

/** GET /habits */
export function getAllHabits(): Promise<Habit[]> {
  return apiRequest<Habit[]>('/habits')
}

/** GET /habits/category/{category} */
export function getHabitsByCategory(category: string): Promise<Habit[]> {
  return apiRequest<Habit[]>(`/habits/category/${encodeURIComponent(category)}`)
}

/** POST /habits */
export function createHabit(dto: CreateHabitDto): Promise<Habit> {
  return apiRequest<Habit>('/habits', {
    method: 'POST',
    body: dto,
  })
}
