@Service
public class HabitService {

    private final HabitRepository habitRepository;

    public HabitService(HabitRepository habitRepository) {
        this.habitRepository = habitRepository;
    }

    public ResponseEntity<?> getHabit(Long id) {
        return habitRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public ResponseEntity<?> getHabitByName(String name) {
        return habitRepository.findByName(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    public ResponseEntity<?> getHabitByCategory(String category) {
        return ResponseEntity.ok(habitRepository.findByCategory(category));
    }

    public ResponseEntity<?> getAllHabits() {
        return ResponseEntity.ok(habitRepository.findAll());
    }

    public ResponseEntity<?> addHabit(Habit habit) {
        Habit savedHabit = habitRepository.save(habit);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedHabit);
    }
}