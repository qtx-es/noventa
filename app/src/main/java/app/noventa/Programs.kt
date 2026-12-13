package app.noventa

import kotlinx.serialization.Serializable

/**
 * A tracked movement. [weighted] adds a weight (or band) field next to the count,
 * [seconds] makes the count a time held, [sides] logs right and left apart and
 * [optional] ones are extras that a session is complete without.
 */
data class Exercise(
    val name: String,
    val weighted: Boolean = false,
    val seconds: Boolean = false,
    val sides: Boolean = false,
    val optional: Boolean = false,
)

/** One set of a session: an exercise, the how many times before and its number in the order. */
data class Step(val exercise: Exercise, val round: Int)

/** A session. [sequence] is every set in the order it is done; with none it is just "done" or not. */
data class Workout(
    val id: String,
    val name: String,
    val short: String,
    val sequence: List<Exercise> = emptyList(),
) {
    val exercises: List<Exercise> = sequence.distinct()
    val steps: List<Step> = sequence.mapIndexed { i, exercise -> Step(exercise, sequence.take(i).count { it == exercise }) }

    /** How many times [exercise] is done. */
    fun rounds(exercise: Exercise) = sequence.count { it == exercise }
}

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
private fun timed(name: String) = Exercise(name, seconds = true)
private fun sided(name: String) = Exercise(name, sides = true)
private fun r(name: String) = Exercise(name)

// The sessions below follow the order of the P90X worksheets.

// The second round swaps the two exercises of each pair.
private val chestBack = listOf(
    r("Standard Push-Ups"), r("Wide Front Pull-Ups"), r("Military Push-Ups"),
    r("Reverse Grip Chin-Ups"), r("Wide Fly Push-Ups"), r("Closed Grip Overhand Pull-Ups"),
    r("Decline Push-Ups"), weighted("Heavy Pants"), r("Diamond Push-Ups"),
    weighted("Lawnmowers"), r("Dive-Bomber Push-Ups"), weighted("Back Flys"),
).let { first -> first + first.chunked(2).flatMap { it.reversed() } }

// Five trios of shoulders, biceps and triceps, each done twice in a row. The last is extra.
private val shouldersArms = listOf(
    weighted("Alternating Shoulder Presses"), weighted("In & Out Bicep Curls"), weighted("Two-Arm Tricep Kickbacks"),
    weighted("Deep Swimmer's Presses"), weighted("Full Supination Concentration Curls"), r("Chair Dips"),
    weighted("Upright Rows"), weighted("Static Arm Curls"), weighted("Flip-Grip Twist Tricep Kickbacks"),
    weighted("Two-Angle Shoulder Flys"), weighted("Crouching Cohen Curls"), weighted("Lying-Down Tricep Extensions"),
    weighted("In & Out Straight-Arm Shoulder Flys").copy(optional = true),
    weighted("Congdon Curls").copy(optional = true),
    sided("Side Tri-Rises").copy(optional = true),
).chunked(3).flatMap { it + it }

private val reverseChins = r("Reverse Grip Chin-Ups")
private val widePulls = r("Wide Front Pull-Ups")
private val closedPulls = r("Closed Grip Overhand Pull-Ups")
private val switchPulls = r("Switch Grip Pull-Ups")

private val legsBack = listOf(
    sided("Balanced Lunges"), weighted("Calf-Raise Squats"), reverseChins,
    sided("Super Skaters"), timed("Wall Squats"), widePulls,
    weighted("Step Back Lunges"), weighted("Alternating Side Lunges"), closedPulls,
    timed("Single-Leg Wall Squat"), sided("Deadlift Squats"), switchPulls,
    sided("Three-Way Lunges"), r("Sneaky Lunges"), reverseChins,
    timed("Chair Salutations"), weighted("Toe-Roll Iso Lunges"), widePulls,
    timed("Groucho Walk"),
    weighted("Calf Raises, Toes Out"), weighted("Calf Raises, Feet Parallel"), weighted("Calf Raises, Toes In"),
    closedPulls, sided("80/20 Siebers Speed Squats"), switchPulls,
)

private val coreSynergistics = listOf(
    r("Stacked Foot / Staggered Hands Push-Ups"), r("Banana Rolls"), weighted("Leaning Crescent Lunges"),
    weighted("Squat Runs"), r("Sphinx Push-Ups"), r("Bow to Boat"), r("Low Lateral Skaters"),
    weighted("Lunge & Reach"), r("Prison Cell Push-Ups"), sided("Side Hip Raise"), weighted("Squat X-Press"),
    r("Plank to Chaturanga Run"), r("Walking Push-Ups"), r("Superman Banana"),
    weighted("Lunge Kickback Curl Press"), r("Towel Hoppers"), r("Reach High & Under Push-Ups"),
    r("Steam Engine"), r("Dreya Rolls"), r("Plank to Chaturanga Iso"), r("Halfback"), r("Table Dip Leg Raises"),
)

val WORKOUTS: Map<String, Workout> = listOf(
    Workout("cb", "Chest & Back", "C&B", chestBack),
    Workout("sa", "Shoulders & Arms", "S&A", shouldersArms),
    Workout("lb", "Legs & Back", "L&B", legsBack),
    Workout(
        "cst", "Chest, Shoulders & Triceps", "CST",
        listOf(
            r("Slow-Motion 3-in-1 Push-Ups"), weighted("In & Out Shoulder Flys"), r("Chair Dips"),
            r("Plange Push-Ups"), r("Pike Presses"), sided("Side Tri-Rises"), r("Floor Flys"),
            weighted("Scarecrows"), weighted("Overhead Tricep Extensions"), r("Two-Twitch Speed Push-Ups"),
            weighted("Y-Presses"), weighted("Lying Tricep Extensions"), r("Side-to-Side Push-Ups"),
            weighted("Pour Flys"), weighted("Side-Leaning Tricep Extensions"), sided("One-Arm Push-Ups"),
            weighted("Weighted Circles"), weighted("Throw the Bomb"), r("Clap or Plyo Push-Ups"),
            weighted("Slo-Mo Throws"), weighted("Front-to-Back Tricep Extensions"),
            r("One-Arm Balance Push-Ups"), weighted("Fly-Row Presses"), weighted("Dumbbell Cross-Body Blows"),
        ),
    ),
    Workout(
        "bb", "Back & Biceps", "B&B",
        listOf(
            r("Wide Front Pull-Ups"), weighted("Lawnmowers"), weighted("Twenty-Ones"),
            weighted("One-Arm Cross-Body Curls"), r("Switch Grip Pull-Ups"), weighted("Elbows-Out Lawnmowers"),
            weighted("Standing Bicep Curls"), weighted("One-Arm Concentration Curls"), r("Corn Cob Pull-Ups"),
            weighted("Reverse Grip Bent-Over Rows"), weighted("Open Arm Curls"), weighted("Static Arm Curls"),
            r("Towel Pull-Ups"), weighted("Congdon Locomotives"), weighted("Crouching Cohen Curls"),
            weighted("One-Arm Corkscrew Curls"), r("Chin-Ups"), weighted("Seated Bent-Over Back Flys"),
            r("Curl-Up/Hammer Downs"), weighted("Hammer Curls"), r("Max Rep Pull-Ups"), r("Superman"),
            weighted("In-Out Hammer Curls"),
        ) + List(4) { weighted("Strip-Set Curls") },
    ),
    Workout(
        "arx", "Ab Ripper X", "ARX",
        reps(
            "In & Outs", "Bicycles", "Reverse Bicycles", "Crunchy Frog", "Wide Leg Sit-Ups",
            "Fifer Scissors", "Hip Rock 'n Raise", "Pulse Ups", "V-Up / Roll-Up", "Oblique V-Ups",
            "Leg Climbs", "Mason Twist",
        ),
    ),
    Workout("plyo", "Plyometrics", "Plyo"),
    Workout("cardiox", "Cardio X", "Cardio"),
    Workout("yoga", "Yoga X", "Yoga"),
    Workout("kenpo", "Kenpo X", "Kenpo"),
    Workout("core", "Core Synergistics", "Core", coreSynergistics),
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
