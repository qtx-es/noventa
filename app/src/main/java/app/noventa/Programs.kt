package app.noventa

import kotlinx.serialization.Serializable

/** A tracked movement. [weighted] adds a weight (or band) field next to the count. */
data class Exercise(val name: String, val weighted: Boolean = false)

/** A session. [rounds] is how many times each exercise is logged; no exercises means "done" only. */
data class Workout(
    val id: String,
    val name: String,
    val short: String,
    val exercises: List<Exercise> = emptyList(),
    val rounds: Int = 1,
)

/**
 * A plan: some [weeks], each with the workout ids of its seven days from Monday,
 * and the [order] they are done in, as positions in [weeks].
 */
@Serializable
data class Program(
    val id: String,
    val name: String,
    val weeks: List<List<List<String>>>,
    val order: List<Int>,
) {
    /** Every day of the plan in turn. */
    val days: List<List<String>> by lazy { order.flatMap { weeks[it] } }
}

private fun reps(vararg names: String) = names.map { Exercise(it) }
private fun weighted(name: String) = Exercise(name, weighted = true)
private fun r(name: String) = Exercise(name)

// Exercise lists follow the P90X worksheets, except Ab Ripper X, which has none.
val WORKOUTS: Map<String, Workout> = listOf(
    Workout(
        "cb", "Chest & Back", "C&B", rounds = 2,
        exercises = listOf(
            r("Standard Push-Ups"), r("Wide Front Pull-Ups"), r("Military Push-Ups"),
            r("Reverse Grip Chin-Ups"), r("Wide Fly Push-Ups"), r("Closed Grip Overhand Pull-Ups"),
            r("Decline Push-Ups"), weighted("Heavy Pants"), r("Diamond Push-Ups"),
            weighted("Lawnmowers"), r("Dive-Bomber Push-Ups"), weighted("Back Flys"),
        ),
    ),
    Workout(
        "sa", "Shoulders & Arms", "S&A", rounds = 2,
        exercises = listOf(
            weighted("Alternating Shoulder Presses"), weighted("In & Out Bicep Curls"),
            weighted("Two-Arm Tricep Kickbacks"), weighted("Deep Swimmer's Presses"),
            weighted("Full Supination Concentration Curls"), r("Chair Dips"), weighted("Upright Rows"),
            weighted("Static Arm Curls"), weighted("Flip-Grip Twist Tricep Kickbacks"),
            weighted("Two-Angle Shoulder Flys"), weighted("Crouching Cohen Curls"),
            weighted("Lying-Down Tricep Extensions"), weighted("In & Out Straight-Arm Shoulder Flys"),
            weighted("Congdon Curls"), r("Side Tri-Rises"),
        ),
    ),
    // The worksheet only records the pull-ups of this session.
    Workout(
        "lb", "Legs & Back", "L&B", rounds = 2,
        exercises = reps(
            "Reverse Grip Chin-Ups", "Wide Front Pull-Ups",
            "Closed Grip Overhand Pull-Ups", "Switch Grip Pull-Ups",
        ),
    ),
    Workout(
        "cst", "Chest, Shoulders & Triceps", "CST",
        exercises = listOf(
            r("Slow-Motion 3-in-1 Push-Ups"), weighted("In & Out Shoulder Flys"), r("Chair Dips"),
            r("Plange Push-Ups"), r("Pike Presses"), r("Side Tri-Rises"), r("Floor Flys"),
            weighted("Scarecrows"), weighted("Overhead Tricep Extensions"), r("Two-Twitch Speed Push-Ups"),
            weighted("Y-Presses"), weighted("Lying Tricep Extensions"), r("Side-to-Side Push-Ups"),
            weighted("Pour Flys"), weighted("Side-Leaning Tricep Extensions"), r("One-Arm Push-Ups"),
            weighted("Weighted Circles"), weighted("Throw the Bomb"), r("Clap or Plyo Push-Ups"),
            weighted("Slo-Mo Throws"), weighted("Front-to-Back Tricep Extensions"),
            r("One-Arm Balance Push-Ups"), weighted("Fly-Row Presses"), weighted("Dumbbell Cross-Body Blows"),
        ),
    ),
    Workout(
        "bb", "Back & Biceps", "B&B",
        exercises = listOf(
            r("Wide Front Pull-Ups"), weighted("Lawnmowers"), weighted("Twenty-Ones"),
            weighted("One-Arm Cross-Body Curls"), r("Switch Grip Pull-Ups"), weighted("Elbows-Out Lawnmowers"),
            weighted("Standing Bicep Curls"), weighted("One-Arm Concentration Curls"), r("Corn Cob Pull-Ups"),
            weighted("Reverse Grip Bent-Over Rows"), weighted("Open Arm Curls"), weighted("Static Arm Curls"),
            r("Towel Pull-Ups"), weighted("Congdon Locomotives"), weighted("Crouching Cohen Curls"),
            weighted("One-Arm Corkscrew Curls"), r("Chin-Ups"), weighted("Seated Bent-Over Back Flys"),
            r("Curl-Up/Hammer Downs"), weighted("Hammer Curls"), r("Max Rep Pull-Ups"), r("Superman"),
            weighted("In-Out Hammer Curls"), weighted("Strip-Set Curls"),
        ),
    ),
    Workout(
        "arx", "Ab Ripper X", "ARX",
        exercises = reps(
            "In & Outs", "Bicycles", "Reverse Bicycles", "Crunchy Frog", "Wide Leg Sit-Ups",
            "Fifer Scissors", "Hip Rock 'n Raise", "Pulse Ups", "V-Up / Roll-Up", "Oblique V-Ups",
            "Leg Climbs", "Mason Twist",
        ),
    ),
    Workout("plyo", "Plyometrics", "Plyo"),
    Workout("cardiox", "Cardio X", "Cardio"),
    Workout("yoga", "Yoga X", "Yoga"),
    Workout("kenpo", "Kenpo X", "Kenpo"),
    Workout("core", "Core Synergistics", "Core"),
    Workout("stretch", "X Stretch", "Stretch"),
    Workout("hiit", "Cardio HIIT (20-25 min)", "HIIT", reps("Minutos", "Metros")),
    Workout("liss", "Easy cardio (30 min)", "Easy", reps("Minutos", "Metros")),
).associateBy { it.id }

private fun week(vararg days: String) = days.map { day -> day.split('+').filter { it.isNotBlank() } }

private val phase1 = week("cb+arx", "plyo", "sa+arx", "yoga", "lb+arx", "kenpo", "")
private val phase2 = week("cst+arx", "plyo", "bb+arx", "yoga", "lb+arx", "kenpo", "")
private val recovery = week("yoga", "core", "kenpo", "stretch", "core", "yoga", "")

// Lean and Doubles as in Beachbody's own calendar; day 7 is rest or X Stretch.
private val leanPhase1 = week("core", "cardiox", "sa+arx", "yoga", "lb+arx", "kenpo", "")
private val leanPhase2 = week("core", "cardiox", "cst+arx", "yoga", "lb+arx", "kenpo", "")
private val leanPhase3a = week("cb+arx", "cardiox", "sa+arx", "yoga", "core", "kenpo", "")
private val leanPhase3b = week("cst+arx", "cardiox", "bb+arx", "yoga", "core", "kenpo", "")
private val leanRecovery = week("yoga", "core", "kenpo", "stretch", "cardiox", "yoga", "")

// Doubles is Classic in the first month, then adds Cardio X in the morning.
private val doublesPhase2 = week("cardiox+cst+arx", "plyo", "cardiox+bb+arx", "yoga", "cardiox+lb+arx", "kenpo", "")
private val doublesPhase3a =
    week("cardiox+cb+arx", "cardiox+plyo", "sa+arx", "cardiox+yoga", "cardiox+lb+arx", "kenpo", "")
private val doublesPhase3b =
    week("cardiox+cst+arx", "cardiox+plyo", "bb+arx", "cardiox+yoga", "cardiox+lb+arx", "kenpo", "")

// An example of a plan of one's own: P90X with cardio in place of some sessions and on top of others.
private val cardioPhase1 = week("cb+arx", "hiit", "sa+arx", "yoga+liss", "lb+arx", "plyo", "")
private val cardioPhase2 = week("cst+arx", "hiit", "bb+arx", "yoga+liss", "lb+arx", "plyo", "")

/** The plans that come with the app; anyone's own ones are stored with their data. */
val PROGRAMS: List<Program> = listOf(
    Program(
        "classic", "P90X Classic (13 weeks)",
        listOf(phase1, phase2, recovery),
        listOf(0, 0, 0, 2, 1, 1, 1, 2, 0, 1, 0, 1, 2),
    ),
    Program(
        "lean", "P90X Lean (13 weeks)",
        listOf(leanPhase1, leanPhase2, leanPhase3a, leanPhase3b, leanRecovery),
        listOf(0, 0, 0, 4, 1, 1, 1, 4, 2, 3, 2, 3, 4),
    ),
    Program(
        "doubles", "P90X Doubles (13 weeks)",
        listOf(phase1, doublesPhase2, doublesPhase3a, doublesPhase3b, recovery),
        listOf(0, 0, 0, 4, 1, 1, 1, 4, 2, 3, 2, 3, 4),
    ),
)

/**
 * The plan of one's own that everybody starts with, to edit or delete. Its id is
 * the one the first versions used, so that blocks created then keep working.
 */
val EXAMPLE_PLAN = Program(
    "rowing", "Example: P90X + cardio",
    listOf(cardioPhase1, cardioPhase2),
    listOf(0, 0, 0, 0, 1, 1, 1, 1),
)
