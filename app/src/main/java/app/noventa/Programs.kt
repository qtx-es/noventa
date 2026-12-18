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
private fun sidedWeighted(name: String) = Exercise(name, weighted = true, sides = true)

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
    sidedWeighted("Balanced Lunges"), weighted("Calf-Raise Squats"), reverseChins,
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

// P.A.P. is two circuits of four one-minute stations, each circuit gone round four times.
private fun pap(vararg station: Exercise) = (1..4).flatMap { station.toList() }

private val x2PapLower =
    pap(Exercise("Step-Up Convict", weighted = true, seconds = true), timed("Skater Plyo"), timed("One Leg Line Hop"), timed("Tony's Triangle")) +
        pap(Exercise("Squat Cross Reach", weighted = true, seconds = true), timed("Split Squat Jump"), timed("Monster Slalom"), timed("Side Bridge Leg Lift"))

private val x2PapUpper =
    pap(Exercise("Renegade Row", weighted = true, seconds = true), timed("Plyo Push-Up"), timed("Plank on Med Ball"), timed("Superman")) +
        pap(timed("Towel Pull-Up"), timed("Med Ball Pike"), Exercise("Step-Up Hammer Press", weighted = true, seconds = true), timed("Roller Angel"))

// The P90X2 sessions follow its worksheets. The bands of V Sculpt are not logged.
// P.A.P. Lower and Upper follow their videos, as does the Ab Ripper.

private val x2Core = listOf(
    r("Sphinx Plank Crunch"), sided("Warrior 3 Cross Crunch"), sided("Single Leg Walk Out to Sphinx"),
    sided("Half Angel"), r("Roller Boat"), r("3 Speed Med Ball Push-Up"), r("One Leg Lateral Leap Squat"),
    Exercise("Core Circle", seconds = true, sides = true), sided("Holmsen Screamer Lunge"),
    weighted("Med Ball Dreya Roll"), sided("Plank Burpee on Stability Ball"), r("Banana Ball Switch Crunch"),
    r("3-Point Squat Press with Med Ball"), r("Slo-Mo Balance Climber"), r("X2 Diver"),
    sided("Ryan Sphinx Twist Crunch"), r("One Leg Med Ball Burpee"),
)

// Two rounds of the same twelve.
private val x2TotalBody = listOf(
    sidedWeighted("1-Arm Chest Press"), r("4-Position Pull-Up"), r("Push-Up Side Arm Balance"),
    sidedWeighted("Switch Lunge Press"), sidedWeighted("Warrior 3 Kickback"), sidedWeighted("Warrior 3 Curl"),
    r("Boing Push-Up"), r("Crunchy Lever Pull-Up"), r("Mule Kick Burpee"),
    weighted("Swimmer's Curl Press in Half Chair"), sidedWeighted("Balance Kickback on Stability Ball"),
    weighted("Rocket Launcher Preacher Curl"),
).let { it + it }

private val x2BalancePower = listOf(
    r("Sphinx to Plank Plyo Bounce"), r("1-Leg Plyo Squat Reach"), r("Russian Twist"), r("Sphinx to Plank Roll Up"),
    sided("4-Direction 1-Leg Squat Hop"), sided("Forearm Alt Side Plank"),
    r("Decline Sphinx Plank Press"), r("Weighted Katherine"), r("Plank X Crunch"), weighted("Renegade Row Half Lolasana"),
    r("Glute Bridge Roll Out"), r("Over/Under Boat"),
    sidedWeighted("Warrior Row Press"), sided("Split Lunge"), sidedWeighted("Crawly Crab Press"),
    r("Lateral Plyo Push-Up"), sidedWeighted("Lunge Kneel Knee Raise"), r("X Plank Spider Twist"),
    sidedWeighted("Dumbbell Row to Side Plank"), sidedWeighted("Dumbbell Super Burpee"), r("Plank Ball Crunch"),
)

private val x2ChestBackBalance = listOf(
    r("Pull-Up X"), r("Plyo Stability Ball Push-Up"), r("Core Crunch Chin-Up"), r("Push-Up Side Arm Balance"),
    r("Lever"), r("4-Ball Push-Up"), r("Chin Pull, Chin-Up"), r("Chin Pull, Pull-Up"),
    r("The Impossible/Possible"), r("\"L\" Pull-Up"), r("3-Ball Plyo Push-Up"),
    r("Vaulter Pull-Up"), r("Elevated Stability Ball Push-Up"), r("In & Out Pull-Up"), r("Swimmer's Push-Up"),
    r("4-Grip Pull-Up, Wide Hand Grip"), r("4-Grip Pull-Up, Palm to Palm Grip"),
    r("4-Grip Pull-Up, Overhand Close Pull-Up"), r("4-Grip Pull-Up, Chin-Up"),
    r("Double Wide Push-Up"), r("Double Wide Pull-Up"), r("Chattarocker"), r("Towel Pull-Up"),
    r("Med Ball Plyo Push-Up"),
)

// A Balance Curl opens each of the three rounds.
private val x2ShouldersArms = listOf(
    weighted("Balance Curl"), weighted("Arnold Press"), weighted("Overhead Tricep Pull"),
    weighted("Six Direction Shoulder Fly"), weighted("Crazy Eight"), weighted("Y-T Fly"),
    weighted("Rocket Launcher Tricep Kickback"),
).let { it + it + it }

private val x2BaseBack = listOf(
    r("No Kip Pull-Up"), r("Plyo Frog Squat"), r("Wide Leg Close Grip Chin-Up"), r("Chair Jump"), r("Chin Pull"),
    weighted("Plyo Lunge Press"), r("V Pull-Up"), r("Surfer Spin"), r("Kippy Cross Fugly Pull"),
    r("Jack-in-the-Box Knee Tuck"),
).let { it + it }

// The Callahan Press is done with one leg raised in the first round and the other in the second.
private val x2ChestShouldersTris = listOf(
    r("Chattarocker Push-Up"), weighted("Strip Press 1"), weighted("Strip Press 2"), weighted("Strip Press 3"),
    weighted("Tricep Extension on Stability Ball"), r("3-Ball Extravaganza"), weighted("Callahan Press, Left Leg"),
    weighted("Iron Man Kickback"), r("Push-Up Side Arm Balance"), r("X2 Circle Fly"), r("3-Ball Dip"),
).let { round -> round + round.map { if (it.name == "Callahan Press, Left Leg") weighted("Callahan Press, Right Leg") else it } }

private val x2AbRipper = reps(
    "Scissor Twist", "Row Your Boat", "Superman Banana X", "Oblique Roll Crunch", "Roll V Hold", "Abrinome",
    "Gate Bridge Lift", "Phelon Twist", "Scissor Clapper", "Tornado", "Balance Bike Crunch",
)

private val x2VSculpt = listOf(
    r("Around the World Pull-Up"), weighted("Alt Hammer Curl"), weighted("Med Ball Renegade Row"),
    r("Band Bicep Curl"), r("Pull-Up X"), weighted("Med Ball Renegade Curl"), r("Wide Leg Row Twist"),
    weighted("Balance Dumbbell Curl"), r("Switch Grip Pull-Up"), r("Roman Band Curl"),
    r("21 Pull-Up, 7 Low"), r("21 Pull-Up, 7 High"), r("21 Pull-Up, 7 Full-Range"),
    r("Entman's Chin-Up"), weighted("Ball Preacher"), weighted("Stability Ball Lawnmower"),
    weighted("Renegade Roman Curl"), r("Zip Kip Pull-Up"), weighted("High-Rep Balance Curl"),
    weighted("Straight Arm Pullover"), weighted("Renegade Hammer Curl"), r("Zip Kip Chin-Up"),
    weighted("Close Body Curl"), r("Cross Fugly Pull-Up"),
)

private val X2_WORKOUTS = listOf(
    Workout("x2core", "X2 Core", "X2 Core", x2Core),
    Workout("plyocide", "Plyocide", "Plyocide"),
    Workout("x2rec", "X2 Recovery + Mobility", "Recov"),
    Workout("x2total", "X2 Total Body", "X2 Total", x2TotalBody),
    Workout("x2yoga", "X2 Yoga", "X2 Yoga"),
    Workout("x2bp", "X2 Balance + Power", "B+P", x2BalancePower),
    Workout("x2cbb", "X2 Chest + Back + Balance", "CBB", x2ChestBackBalance),
    Workout("x2sa", "X2 Shoulders + Arms", "X2 S+A", x2ShouldersArms),
    Workout("x2base", "X2 Base + Back", "Base", x2BaseBack),
    Workout("x2cst", "X2 Chest + Shoulders + Tris", "X2 CST", x2ChestShouldersTris),
    Workout("x2vs", "X2 V Sculpt", "V Sculpt", x2VSculpt),
    Workout("x2pl", "X2 P.A.P. Lower", "PAP L", x2PapLower),
    Workout("x2pu", "X2 P.A.P. Upper", "PAP U", x2PapUpper),
    Workout("x2ar", "X2 Ab Ripper", "X2 ARX", x2AbRipper),
)

// P90X3 lists follow the on-screen order of each video. Pairs and trios that the video repeats are repeated here.
private fun timedSided(name: String) = Exercise(name, seconds = true, sides = true)

private val x3TotalSynergistics = listOf(
    r("Push-Up / Side Arm Balance"), r("Crescent Chair"), r("Pull Knee Pull"), r("Flip Flop Crunch"),
    r("Crawly Plyo Push-Ups"), weighted("Relevé-Plié, Weighted"), r("Chin-Up Circle Crunch"), r("Boat Plow"),
    sided("Balance Arch Press"), r("3 Hop Press"), sided("Glamour Hammer"), r("Brannon Boat"),
    sided("Flying Warrior"), r("Squat Rockers"), sided("Side Rise Punch"), sided("Warrior Squat Moon"),
)

private val x3AgilityX = listOf(
    r("Explode and Hold"), r("Y Lunges"), sided("Joel Jump Squats"), sided("Toe Tap Skater"),
    r("Near and Farrs"), r("Ring Around the Posey"), r("Scissor Kick Jumps"), r("8 Sprint 3"),
    r("Plyo V Lunge"), r("High Step Shuffle"), r("Gump Jump Push-Ups"), r("Tap That Line"),
    r("Jump Knee Jump"), r("Triangle Lunges"), r("Squat Jump Lunge"), r("3.4 Run"),
    r("Long Jump Sprint"), r("Plyo Line Push-Ups"),
)

// Each pull-up goes with a push-up, three rounds of every pair, and a last set to failure.
private val x3Challenge = listOf(
    "Wide Pull-Up" to "Standard Push-Up", "Chin-Up" to "Military Push-Up",
    "Close Grip Pull-Up" to "Wide Push-Up", "Vaulter Pull-Up" to "Staggered Push-Up",
).flatMap { (pull, push) -> List(3) { listOf(r(pull), r(push)) }.flatten() } + r("Burnout")

// Three moves, done twice over; the last trio once.
private val x3Cvx = run {
    val trios = listOf(
        listOf(weighted("Press Jacks"), weighted("Atlas Twists"), weighted("March and Reach")),
        listOf(weighted("Traveling Tire Twist"), weighted("Frog Squat Reach"), weighted("Arc Press Lunge")),
        listOf(r("Hop Overs"), sidedWeighted("Balance Pull"), weighted("Twist and Pivot")),
    )
    trios.flatMap { it + it } + listOf(r("Side Reach Jumps"), weighted("Crescent Chair"), weighted("Globe Squatters"), r("Burnout"))
}

private val x3Warrior = listOf(
    r("Plank Sphinx Push-Ups"), r("Speed Skater"), r("Down Dog Crunches"), r("Side Lunge Jump Shot"),
    r("Elevator Push-Ups"), sided("Double Uppercut, Sprawls"), r("Roller Boat"), sided("One Leg Jump Squats"),
    r("Thumbs-Up Push-Up"), sided("Elbow, Over the Top Elbow, Sprawl"), r("Fifer Scissor Twist"),
    sided("Warrior Squat Lunges"), r("Super Burpee"), r("Think Drills"), r("Abrinome"), r("Spiderman Squats"),
    r("Burnout"),
)

private val x3Isometrix = listOf(
    timedSided("Plank, Arm Reach"), timedSided("Standing Leg Extension"), timedSided("Plank Arm, Leg Lift"),
    timedSided("Chair Leg Lift"), timedSided("Forearm Side Balance"), timedSided("Royal Dancer"),
    timedSided("One Arm Sphinx"), timedSided("Tree Pose"), timedSided("Side Arm Balance"), timedSided("Warrior 3"),
    timedSided("Bound Dog"), timedSided("Inner Balance"), timedSided("Bound Dog Leg Lift"), timedSided("Moon Dog"),
    timed("Burnout"),
)

private val x3Dynamix = listOf(
    timedSided("Leg Lift"), timedSided("Adductor Lift"), timedSided("Horse Step"), timedSided("Forearm Plank"),
    timedSided("Glute Lift"), timedSided("Scorpion"), timed("Shoulder Stretch"), timedSided("Ham / Hip Rocker"),
    timedSided("Groiners"), timedSided("Pigeon"), timedSided("Lunge Push-Ups"), timed("Polka Stretch"),
    timed("Hip Circles"), timedSided("Polka Plus"), timed("Double Knee Pulls"), timedSided("Front to Back Lunges"),
    timed("Double Quad Stretch"), timed("Glide Lunge"), timed("Tin Man Zombie"), timedSided("Glute Rocker"),
    timed("Double Knee Pull"), timed("Double Pigeon Pull"), timed("Spinal Twist"), timed("Fifer Scissor Stretch"),
    timed("Marching Bridge"), timed("Farrthing Stretch"), timedSided("Side Banana"), timed("Superman"),
)

private val x3Accelerator = reps(
    "Speed Salutation", "Twist and Pivot", "Foot Pursuit", "Get Up / Get Down", "X Jacks", "Balance Burpees",
    "Slalom Hops", "Mountain Climbers", "Spin Stops", "Plank Walkers",
) + sided("Joel Jumps") + reps(
    "Plank Circles", "Roadrunner", "Double Trouble Climbers", "Diamond Hops", "Swimmer's Planks", "Speed Skater",
    "Plank / Sphinx Combo", "3 Squat Hops", "Donkey Kicks",
)

private val x3Pilates = listOf(
    r("Hundreds"), r("Single Leg Stretch"), r("Double Leg Stretch"), r("Peter's Bridge"), r("Teaser"), r("V Rocker"),
    sided("Bridge Lifts"), r("Scissor Ball"), r("Bicycle"), sided("Hip Circles"), r("Floating Cobra"),
    r("The Swimmer"), r("The Flutter"), r("The Bad Attitude"), r("Saw"), r("Alphabet Soup"),
    sided("Scissor Side Plank"), sided("Sphinx Flag"), sided("Clam Killer"), sided("T's T"),
    r("Scissor Roller"), sided("The Pretzel"),
)

private val x3EccentricUpper = listOf(
    r("Standard Push-Ups"), r("Standard Pull-Ups"), weighted("Military Press"), r("Military Push-Ups"),
    r("Chin-Ups"), weighted("Deep Swimmer's Press"), r("Fly Push-Ups"), r("V Pull-Ups"),
    weighted("Upright Hammer Pull"), sided("Staggered Push-Ups"), weighted("Rocket Launcher Row"),
    weighted("Lateral / Anterior Raise"), r("Plyo Push-Ups"), sided("Vaulter Pull-Ups"),
    weighted("Pterodactyl Flys"), weighted("Rocket Launcher Kickbacks"), weighted("Flip Flop Combo"),
    weighted("Tricep Skyfers"), weighted("Kneeling Preacher Curl"), r("Burnout"),
)

private val x3Triometrics = listOf(
    r("Calf Raise Squats"), sided("The Duper Skater"), r("Frog Jumps"), sided("Warrior 3 Squats"),
    r("Speed Skater"), r("Superman Lunge"), r("Sumo Kick"), r("Run Stance Squats"), timedSided("Iso Squat"),
    r("Slater Squats"), sided("Duper 2"), r("Jack Squats"), r("Hell's Chair"), r("Kablam"), r("Burnout"),
)

private val x3EccentricLower = listOf(
    weighted("Squats"), sidedWeighted("Lunge"), weighted("Sumo"), sidedWeighted("Weighted Pistol"),
    sided("Side Kick"), sided("Front Kick"), sidedWeighted("Albanian Squat"), sided("Adductor Lunge"),
    sided("Cross Reach"), sided("TT Plus"), sided("Bridge Kicks"), r("Hip Flexor Splits"), timedSided("Calf Dog"),
)

private val x3Incinerator = listOf(
    weighted("Renegade Row"), r("Pull-Ups"), weighted("Floor Flys"), r("Push-Ups"), weighted("Rocket Launcher Row"),
    r("Chin-Ups"), weighted("\"A\" Press"), r("Military Push-Ups"), r("Monkey Pump"), r("Pike Press"),
    weighted("Pterodactyl Flys"), r("Flipper"), weighted("Popeye Hammer Curls"), weighted("Kneeler Curls"),
    weighted("Hail to the Chief"), weighted("Skyfers"), weighted("Arm and Hammer"),
    weighted("Rocket Launcher Kickbacks"), r("Burnout"),
)

private val x3Mmx = listOf(
    "High and Low Jab / Cross", "Hook / Uppercut / Front Knee", "Triple Jab / Cross / Back Knee",
    "Hook Elbow / Down Elbow", "Jab / Over Top Elbow / Crescent Kick", "Superman Punch / Scramble / Sprawl",
    "Lead Uppercut / Hook Elbow / Snap Kick", "Sprawl / Power Knees / Hook & Upper Elbow",
    "Upper Back Elbow / Hook Elbow / Back Kick", "Jab / Cross / Sprawl / Hook / Uppercut / Sprawl",
    "Push Kick / Snap Kick", "Hook / Uppercut / Hook / Uppercut / Sprawl",
    "Front Leg Check / Snap Kick / Superman Punch", "Jab / Cross / Sprawl / Scramble",
    "Jab / Cross / Hook Elbow / Over Top Elbow", "Gladiator / Sprawl / Jab / Cross / Hook / Uppercut",
).map { sided(it) } + r("Burnout")

private val x3Decelerator = listOf(
    sided("Bounding Squats"), r("Crane Cracker Push-Ups"), r("Good God Squat"), r("Elevator Pull-Ups"),
    r("2-Pop Hop"), r("Crawly Plyo Push-Up"), timedSided("Holmsen Screamer Hold"), r("Chin Pulls"),
    sided("Joel Jump Freeze"), r("Starfish Push-Up"), sided("Duper 2"), sided("Vaulter Pull-Ups"),
    r("Elevator Tiptoe Squat"), r("Superman / Bow"), r("Spinning Plyo Squat Lunges"), r("Big Brother Burpees"),
)

// P90X3: sixteen sessions of about thirty minutes. Yoga is only ticked, as the other yoga sessions are.
private val X3_WORKOUTS = listOf(
    Workout("x3ts", "X3 Total Synergistics", "Synerg", x3TotalSynergistics),
    Workout("x3agility", "X3 Agility X", "Agility", x3AgilityX),
    Workout("x3yoga", "X3 Yoga", "X3 Yoga"),
    Workout("x3challenge", "X3 The Challenge", "Chall", x3Challenge),
    Workout("x3cvx", "X3 CVX", "CVX", x3Cvx),
    Workout("x3warrior", "X3 The Warrior", "Warrior", x3Warrior),
    Workout("x3iso", "X3 Isometrix", "Isom", x3Isometrix),
    Workout("x3dynamix", "X3 Dynamix", "Dynamix", x3Dynamix),
    Workout("x3accel", "X3 Accelerator", "Accel", x3Accelerator),
    Workout("x3pilates", "X3 Pilates X", "Pilates", x3Pilates),
    Workout("x3eu", "X3 Eccentric Upper", "Ecc Up", x3EccentricUpper),
    Workout("x3trio", "X3 Triometrics", "Trio", x3Triometrics),
    Workout("x3el", "X3 Eccentric Lower", "Ecc Low", x3EccentricLower),
    Workout("x3inc", "X3 Incinerator", "Incin", x3Incinerator),
    Workout("x3mmx", "X3 MMX", "MMX", x3Mmx),
    Workout("x3decel", "X3 Decelerator", "Decel", x3Decelerator),
)

/** Sessions logged set by set whose exercises are not drawn yet; each leaves the list when it is. */
val UNDRAWN = emptySet<String>()

val WORKOUTS: Map<String, Workout> = (listOf(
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
    Workout("hiit", "Cardio HIIT (20-25 min)", "HIIT", reps("Minutes", "Meters")),
    Workout("liss", "Easy cardio (30 min)", "Easy", reps("Minutes", "Meters")),
) + X2_WORKOUTS + X3_WORKOUTS).associateBy { it.id }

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

// P90X2: Foundation, Strength and Performance, each followed by a recovery week as in the classic plan.
private val x2Foundation = week("x2core", "plyocide", "x2rec", "x2total+x2ar", "x2yoga", "x2bp", "")
private val x2Strength = week("x2cbb+x2ar", "plyocide", "x2rec", "x2sa+x2ar", "x2yoga", "x2base+x2ar", "")
private val x2Performance = week("x2pl", "x2pu", "x2yoga", "x2rec", "x2pl", "x2pu", "")
private val x2Recovery = week("x2rec", "x2yoga", "x2rec", "x2yoga", "x2rec", "x2yoga", "")

// P90X3 Classic: three blocks of four weeks. The fourth week of the first two, and the last one, is the same.
// Day 7 is rest or Dynamix.
private val x3Block1 = week("x3ts", "x3agility", "x3yoga", "x3challenge", "x3cvx", "x3warrior", "")
private val x3Break = week("x3iso", "x3dynamix", "x3accel", "x3pilates", "x3cvx", "x3yoga", "")
private val x3Block2 = week("x3eu", "x3trio", "x3yoga", "x3el", "x3inc", "x3mmx", "")
private val x3Block3a = week("x3decel", "x3agility", "x3challenge", "x3yoga", "x3trio", "x3ts", "")
private val x3Block3b = week("x3decel", "x3mmx", "x3eu", "x3trio", "x3pilates", "x3el", "")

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
    Program(
        "x2", "P90X2 (13 weeks)",
        listOf(x2Foundation, x2Strength, x2Performance, x2Recovery),
        listOf(0, 0, 0, 3, 1, 1, 1, 3, 2, 2, 2, 2, 3),
    ),
    Program(
        "x3", "P90X3 Classic (13 weeks)",
        listOf(x3Block1, x3Break, x3Block2, x3Block3a, x3Block3b),
        listOf(0, 0, 0, 1, 2, 2, 2, 1, 3, 4, 3, 4, 1),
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
