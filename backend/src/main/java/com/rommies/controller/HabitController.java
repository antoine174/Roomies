@RestController
@RequestMapping("/users/{userId}/habits")
public class HabitController {

    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @PostMapping
    public ResponseEntity<?> createHabit(@RequestBody Habit habit) {
        return habitService.createHabit(habit);
    }

    @GetMapping("/habitbyid/{id}")
    public ResponseEntity<?> getHabit(@PathVariable Long id) {
        return habitService.getHabit(id);
    }

    @GetMapping("/allHabits")
    public ResponseEntity<?> getAllHabits() {
        return habitService.getAllHabits();
    }

    @GetMapping("/habitbyname/{name}")
    public ResponseEntity<?> getHabitByName(@PathVariable String name) {
        return habitService.getHabitByName(name);
    }

    @GetMapping("/habitbycategory/{category}")
    public ResponseEntity<?> getHabitByCategory(@PathVariable String category) {
        return habitService.getHabitByCategory(category);
    }
}