package app.noventa

/** P90X3 exercises that are done like one the older sessions already draw: the name in P90X3 and the one it borrows. */
private val X3_SAME_AS = mapOf(
    "Wide Pull-Up" to "Wide Front Pull-Ups",
    "Standard Push-Up" to "Standard Push-Ups",
    "Chin-Up" to "Reverse Grip Chin-Ups",
    "Military Push-Up" to "Military Push-Ups",
    "Close Grip Pull-Up" to "Closed Grip Overhand Pull-Ups",
    "Wide Push-Up" to "Wide Fly Push-Ups",
    "Staggered Push-Up" to "Stacked Foot / Staggered Hands Push-Ups",
    "Push-Ups" to "Standard Push-Ups",
    "Pull-Ups" to "Wide Front Pull-Ups",
    "Standard Pull-Ups" to "Wide Front Pull-Ups",
    "Plank Walkers" to "Plank Sphinx Push-Ups",
    "Plank / Sphinx Combo" to "Plank Sphinx Push-Ups",
    "Joel Jumps" to "Joel Jump Squats",
    "Vaulter Pull-Ups" to "Vaulter Pull-Up",
    "Staggered Push-Ups" to "Stacked Foot / Staggered Hands Push-Ups",
    "Skyfers" to "Tricep Skyfers",
    "Big Brother Burpees" to "Super Burpee",
    "Skater Plyo" to "Speed Skater",
    "Plyo Push-Up" to "Plyo Push-Ups",
    "Fifer Scissor Twist" to "Scissor Twist",
)

internal fun x3Aliased(base: Map<String, Scene>): Map<String, Scene> =
    X3_SAME_AS.filter { it.key !in base && it.value in base && it.key in x3Used }.mapValues { base.getValue(it.value) }

/**
 * The P90X3 figures, all drawn, but only those of exercises some session has are used: the P90X3 sessions themselves
 * are kept out of the app until 3.0, and the P.A.P. sessions of P90X2 borrow a few of them.
 */
internal val x3Used: Set<String> by lazy { WORKOUTS.values.flatMap { it.exercises }.map { it.name }.toSet() }

internal val x3Scenes: Map<String, Scene> by lazy {
    val all = x3TotalSynergisticsScenes + x3AgilityScenes + x3ChallengeScenes + x3CvxScenes + x3WarriorScenes + x3IsometrixScenes +
        x3DynamixScenes + x3AcceleratorScenes + x3PilatesScenes + x3EccentricUpperScenes + x3TriometricsScenes +
        x3EccentricLowerScenes + x3MmxScenes + x3IncineratorScenes + x3DeceleratorScenes
    x3Used.mapNotNull { name -> (all[name] ?: all[X3_SAME_AS[name]])?.let { name to it } }.toMap()
}
