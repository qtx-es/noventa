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
    X3_SAME_AS.filter { it.key !in base }.mapValues { base.getValue(it.value) }
