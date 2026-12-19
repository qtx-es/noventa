package app.noventa

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI

/*
 * The movement of each exercise, on the 100 x 100 stage of Figure.kt. Angles
 * are in degrees: 0 points right, 90 down, 180 left and -90 up. Seen from the
 * side, the body faces right, or has its head to the left when lying.
 */

private fun at(x: Number, y: Number) = Offset(x.toFloat(), y.toFloat())

private fun pose(shoulder: Offset, hip: Offset, hand: Offset, foot: Offset, hand2: Offset = hand, foot2: Offset = foot) =
    Pose(shoulder, hip, hand, foot, hand2, foot2)

private fun direction(degrees: Number) = polar(degrees.toFloat() * PI.toFloat() / 180f, ARM)

/** Sets an arm by the angles of its two bones: 0 the near or left one, 1 the other. */
private fun Pose.arm(i: Int, front: Boolean, upper: Number, fore: Number): Pose {
    val root = shoulder + at(if (!front) 0 else if (i == 0) -8 else 8, 0)
    val joint = root + direction(upper)
    val end = joint + direction(fore)
    return if (i == 0) copy(hand = end, elbow = joint) else copy(hand2 = end, elbow2 = joint)
}

/** Both arms seen from the side; the far one can do something else. */
private fun Pose.side(upper: Number, fore: Number, farUpper: Number = upper, farFore: Number = fore) =
    arm(0, false, upper, fore).arm(1, false, farUpper, farFore)

/** Both arms seen from the front, given for the left one and mirrored. */
private fun Pose.both(upper: Number, fore: Number) =
    arm(0, true, upper, fore).arm(1, true, 180 - upper.toFloat(), 180 - fore.toFloat())

private fun Pose.left(upper: Number, fore: Number) = arm(0, true, upper, fore)
private fun Pose.right(upper: Number, fore: Number) = arm(1, true, 180 - upper.toFloat(), 180 - fore.toFloat())

private fun Pose.say(word: String) = copy(label = word)
// A pose is often made from another. These change both sides of the body, so none is left behind.
private fun Pose.feet(at: Offset) = copy(foot = at, foot2 = at)
private fun Pose.knees(at: Offset) = copy(knee = at, knee2 = at)
private fun Pose.hands(at: Offset) = copy(hand = at, hand2 = at)
private fun Pose.elbows(at: Offset) = copy(elbow = at, elbow2 = at)
private fun Pose.hammer() = copy(hammer = true)

// --- Kinds of figure ---

private val WEIGHTS = setOf(Prop.FLOOR, Prop.DUMBBELLS)

private fun standingFront(
    muscles: Set<Muscle>,
    vararg poses: Pose,
    props: Set<Prop> = WEIGHTS,
    pace: Int = 1100,
    tag: String? = null,
    toes: Int = 1,
) = Figure(
    poses.toList(), muscles, props, front = true, bend = -1, bend2 = 1, knee = 1, knee2 = -1,
    floor = 98f, pace = pace, tag = tag, toes = toes,
)

private fun fromSide(
    muscles: Set<Muscle>,
    vararg poses: Pose,
    props: Set<Prop> = WEIGHTS,
    pace: Int = 1100,
    tag: String? = null,
    floor: Float = 98f,
    face: Int = 1,
    bend: Int = 1,
) = Figure(poses.toList(), muscles, props, floor = floor, face = face, bend = bend, pace = pace, tag = tag)

/** On the floor, lying or sitting. */
private fun onFloor(muscles: Set<Muscle>, vararg poses: Pose, pace: Int = 1100, tag: String? = null, props: Set<Prop> = setOf(Prop.FLOOR)) =
    fromSide(muscles, *poses, props = props, pace = pace, tag = tag, floor = 87f)

// The dive-bomber, hands and feet planted all along.
private val diveStart = pose(at(48.8, 66.8), at(68, 50), at(28, 85), at(76.5, 85))
private val diveDown = pose(at(40, 74), at(59, 57), at(28, 85), at(76.5, 85))
    .elbows(at(40, 78)).knees(at(68, 71)).copy(through = true)
private val diveLow = pose(at(23, 78), at(47, 73), at(28, 85), at(76.5, 85))
    .elbows(at(36, 75)).knees(at(62, 79)).copy(through = true)
private val diveUp = pose(at(29, 57.5), at(41, 80), at(28, 85), at(76.5, 85))

/** Face down on hands and feet, seen from the side. */
private fun prone(
    muscles: Set<Muscle>,
    vararg poses: Pose,
    pace: Int = 1200,
    tag: String? = null,
    hands: Hands? = null,
    props: Set<Prop> = setOf(Prop.FLOOR),
) = Figure(poses.toList(), muscles, props, bend = -1, face = -1, floor = 87f, pace = pace, tag = tag, hands = hands)

private val PUSH = setOf(Muscle.CHEST, Muscle.TRICEPS)

// --- Push-ups ---

private val top = pose(at(31, 57), at(55, 67.5), at(30, 84), at(88, 82))
private val low = pose(at(27, 76), at(52.6, 78.5), at(30, 84), at(88, 82))

private fun pushUp(apart: Float, tag: String? = null, pace: Int = 1200) =
    prone(PUSH, top, low, pace = pace, tag = tag, hands = Hands(apart))

/**
 * A push-up looked down on: the shoulders at [x], [y], the hands on the floor at
 * [left] and [right], and the elbows flaring by [flare] as the chest goes down.
 */
private fun above(x: Number, left: Offset, right: Offset, flare: Float, y: Number = 33): Pose {
    val across = x.toFloat()
    val height = y.toFloat()
    fun elbow(sign: Float, hand: Offset): Offset {
        val root = at(across + sign * 8, height)
        val middle = root + (hand - root) / 2f
        return middle + at(sign * flare * 0.45f, flare)
    }
    return Pose(
        at(across, height), at(across, height + 27), left, at(across - 4.5f, height + 63), right, at(across + 4.5f, height + 63),
        elbow = elbow(-1f, left), elbow2 = elbow(1f, right),
    )
}

private fun fromAbove(vararg poses: Pose, tag: String, pace: Int = 900) = Figure(
    poses.toList(), PUSH, setOf(Prop.FROM_ABOVE), front = true, knee = 1, knee2 = -1, pace = pace, tag = tag, toes = 0,
)

private fun sideLying(shoulder: Offset, elbow: Offset) =
    pose(shoulder, at(57, 82), at(30, 85), at(92, 84), at(51, 80), at(92, 80))
        .copy(elbow = elbow, elbow2 = shoulder + (at(57, 82) - shoulder) * 0.5f, knee = at(74.5, 83), knee2 = at(74.5, 81))

// --- Pull-ups ---

/** Hanging from the bar, [x] from the left edge, with the shoulders at [y]. */
private fun hang(x: Number, y: Number, shift: Number = 0): Pose {
    val height = y.toFloat()
    val across = 50 + shift.toFloat()
    return pose(
        at(across, height), at(across, height + 26), at(x, 14), at(across - 5, height + 61.7),
        at(100 - x.toFloat(), 14), at(across + 5, height + 61.7),
    )
}

private fun pullUps(vararg poses: Pose, tag: String, hands: Float, pace: Int = 1200, towels: Boolean = false) = Figure(
    poses.toList(), setOf(Muscle.BACK, Muscle.BICEPS), if (towels) setOf(Prop.BAR, Prop.TOWELS) else setOf(Prop.BAR),
    front = true, bend = -1, bend2 = 1, knee = 1, knee2 = -1, pace = pace, tag = tag, hands = Hands(hands),
)

private fun pullUp(x: Number, tag: String, hands: Float, rest: Number = 35): Figure {
    val under = tag.startsWith("UNDER")
    return pullUps(hang(x, rest).copy(under = under), hang(x, 23).copy(under = under), tag = tag, hands = hands)
}

// Switching grip: wide and overhand, then close and underhand, moving one hand at a time.
private fun switchGrip(): Array<Pose> {
    val wide = 30
    val close = 41
    fun over(y: Int) = hang(wide, y).say("OVERHAND · WIDE")
    fun under(y: Int) = hang(close, y).copy(under = true).say("UNDERHAND · CLOSE")
    // Hanging from one hand while the other is on its way across.
    fun moving(left: Offset, right: Offset) = hang(wide, 36).hands(left).copy(hand2 = right, under = true, label = "SWITCH GRIP")
    val leftOff = moving(at(38, 25), at(100 - wide, 14))
    val between = moving(at(close, 14), at(100 - wide, 14))
    val rightOff = moving(at(close, 14), at(62, 25))
    return arrayOf(over(35), over(23), over(35), leftOff, between, rightOff, under(35), under(23), under(35), rightOff, between, leftOff)
}

// --- Rows, bent over ---

private val bent = pose(at(61, 46), at(39, 60), at(61, 74), at(44, 94))
private val bentFront = pose(at(50, 48), at(50, 60), at(42, 76), at(43, 95), at(58, 76), at(57, 95))
private val ROW = setOf(Muscle.BACK, Muscle.BICEPS)

private val hanging = bent.side(90, 90)
private val pulled = bent.side(160, 85)

// --- Curls ---

private val stand = pose(at(47, 34), at(47, 60), at(49, 61), at(48, 96))
private val upright = pose(at(50, 34), at(50, 60), at(39, 61), at(44, 96), at(61, 61), at(56, 96))
private val BICEPS = setOf(Muscle.BICEPS)

/** The forearm at [angle] with the elbow by the ribs, seen from the side. */
private fun curled(angle: Number) = stand.side(92, angle)
private val curlDown = curled(78)
private val curlHalf = curled(5)
private val curlUp = curled(-62)

private fun curls(vararg poses: Pose, tag: String? = null, pace: Int = 800) =
    fromSide(BICEPS, *poses, tag = tag, pace = pace)

/** Seen from the front, the hands [apart] from the middle at [height]; the elbows stay put. */
private fun frontCurl(apart: Float, height: Float, word: String, hammer: Boolean = false) = Pose(
    at(50, 34), at(50, 60), at(50 - apart, height), at(44, 96), at(50 + apart, height), at(56, 96),
    elbow = at(40, 48), elbow2 = at(60, 48), label = word, hammer = hammer,
)

/** Standing with the palms facing in; the arm that curls turns its palm up on the way. */
private fun supinated(left: Boolean = false, right: Boolean = false) = Pose(
    at(50, 34), at(50, 60), if (left) at(36, 37) else at(39, 61), at(44, 96), if (right) at(64, 37) else at(61, 61), at(56, 96),
    elbow = at(40, 48), elbow2 = at(60, 48), hammer = !left, hammer2 = !right,
)

private fun inAndOut(hammer: Boolean) = standingFront(
    BICEPS,
    frontCurl(8f, 62f, "IN", hammer), frontCurl(8f, 36f, "IN", hammer), frontCurl(8f, 62f, "OUT", hammer),
    frontCurl(17f, 60f, "OUT", hammer), frontCurl(23f, 40f, "OUT", hammer), frontCurl(17f, 60f, "IN", hammer),
    pace = 850,
)

/** Sitting on the edge of a chair, the working elbow against the thigh. */
private val seated = pose(at(52, 49), at(40, 70), at(60, 80), at(59, 89)).knees(at(57, 72))
private fun concentration(angle: Number) = seated.side(78, angle, 55, 40)

/** Sat low on the heels with the elbows inside the knees. */
private val crouch = pose(at(52, 50), at(40, 75), at(64, 70), at(52, 96))

// --- Shoulders ---

private val SHOULDERS = setOf(Muscle.SHOULDERS)
private val PRESS = setOf(Muscle.SHOULDERS, Muscle.TRICEPS)
private val arms = upright.both(100, 92)

/** Arms raised out to the sides, straight or with the elbow bent. */
private val wide = upright.both(182, 180)
private val wideBent = upright.both(182, -95)

/** A raise to the front, which only shows seen from the side: [upper] and [fore] are the angles of the arm. */
private fun sideRaise(upper: Number, fore: Number, word: String) = stand.side(upper, fore).copy(front = false, label = word)

// The pass, feet apart: the weight goes from the back one to the front one, and the
// free arm points where the ball would go.
private fun passing(across: Number, lean: Number) = pose(
    at(across.toFloat() + lean.toFloat(), 39), at(across, 64), at(50, 60), at(62, 96), foot2 = at(33, 96),
)

private val cocked = passing(44, -3).side(182, -75, -5, -8)
private val leading = passing(47, 0).side(-15, -135, 10, 5).copy(through = true)
private val release = passing(50, 4).side(-28, -8, 70, 30).copy(through = true)
private val followThrough = passing(51, 8).side(45, 105, 130, 60)

// --- Triceps ---

private val TRICEPS = setOf(Muscle.TRICEPS)
private val lying = pose(at(30, 81), at(56, 81), at(56, 83), at(91.5, 82))

// --- Legs ---

private val LEGS = setOf(Muscle.LEGS)
private val squat = pose(at(55, 52), at(40, 73), at(76, 56), at(50, 96))
private val chairPose = pose(at(54, 52), at(40, 73), at(70, 30), at(50, 96)).side(-32, -32)

/** A lunge seen from the side: [first] puts the near leg in front. */
private fun lunge(first: Boolean = true, drop: Float = 0f, word: String? = null): Pose {
    val ahead = at(68, 96)
    val behind = at(26, 93)
    return pose(
        at(47, 47 - drop), at(47, 73 - drop), at(49, 73 - drop), if (first) ahead else behind,
        foot2 = if (first) behind else ahead,
    ).copy(label = word)
}

/** Seen from the front, with the hips moved [across] and [down] over feet at [leftFoot] and [rightFoot]. */
private fun legsFront(across: Number, down: Number, leftFoot: Offset = at(44, 96), rightFoot: Offset = at(56, 96)): Pose {
    val x = 50 + across.toFloat()
    val drop = down.toFloat()
    return pose(at(x, 34 + drop), at(x, 60 + drop), at(x - 11, 61 + drop), leftFoot, at(x + 11, 61 + drop), rightFoot)
}

private fun threeWays(): Figure {
    fun front(pose: Pose) = pose.copy(label = "1 · FORWARD", step = 1)
    fun side(pose: Pose) = pose.copy(front = true, label = "2 · TO THE SIDE", step = 2)
    fun back(pose: Pose) = pose.copy(label = "3 · BACK", step = 3)
    // One knee bends over its foot while the other leg stays long.
    val out = legsFront(-18, 15, at(19, 96), at(59, 96)).copy(knee = at(16, 82), knee2 = at(47, 86))
    return fromSide(
        LEGS,
        front(stand), front(lunge()), front(stand),
        side(legsFront(0, 0)), side(out), side(legsFront(0, 0)),
        back(stand), back(lunge(first = false)), back(stand),
        props = setOf(Prop.FLOOR, Prop.STEPS), pace = 850,
    )
}

private fun legs(vararg poses: Pose, props: Set<Prop> = setOf(Prop.FLOOR), pace: Int = 1100, tag: String? = null) =
    fromSide(LEGS, *poses, props = props, pace = pace, tag = tag)

/** Down on one leg with the other swept behind it and the arms swinging the same way. */
private fun skate(side: Int, drop: Int = 10): Pose {
    val bearing = at(50 + side * 17, 96)
    val swept = at(50 - side * 2 + side * 22, 87)
    val pose = if (side < 0) legsFront(-12, drop, bearing, swept) else legsFront(12, drop, swept, bearing)
    return pose.arm(0, true, if (side < 0) 110 else 30, if (side < 0) 100 else 10)
        .arm(1, true, if (side < 0) 150 else 70, if (side < 0) 170 else 80)
}

// From the side the heels are seen to rise while the toes stay on the floor.
private fun calfRaise(toes: Int, tag: String): Figure {
    val down = stand.copy(shoulder = at(49.5, 34), hip = at(49.5, 60)).feet(at(49.5, 95.5)).side(90, 90).copy(ball = at(56, 96.5))
    val up = stand.copy(shoulder = at(53.5, 28), hip = at(53.5, 54)).feet(at(53.5, 90)).side(90, 90).copy(ball = at(56, 96.5))
    return Figure(
        listOf(down, up), setOf(Muscle.CALVES), WEIGHTS, floor = 98f, pace = 900, tag = tag, toes = toes,
    )
}

// --- Abs ---

private val ABS = setOf(Muscle.ABS)

/** Sitting back on the hands, the legs held out clear of the floor. */
private val vee = pose(at(28, 63), at(44, 81), at(22, 85), at(79, 72))
/** The same with both knees drawn to the chest. */
private val tuck = vee.copy(shoulder = at(33, 59)).feet(at(52, 72))

private val flat = lying.side(0, 0)

// One leg of a bicycle: stretched out, pushing under, drawn in and coming over the top.
private val out = at(79, 73)
private val under = at(66, 79)
private val drawn = at(55, 70)
private val over = at(66, 61)

private fun pedal(near: Offset, far: Offset) = vee.copy(foot = near, foot2 = far)

/** The feet go round as on a bicycle moving the way we face: in, over the top, out and under. */
private val pedals = listOf(pedal(out, drawn), pedal(under, over), pedal(drawn, out), pedal(over, under))

// --- All of them, by the name of the exercise ---

internal val FIGURES: Map<String, Figure> by lazy { chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core + x2Core + x2TotalBody + x2ShouldersArms + x2BaseBack + x2ChestShouldersTris + x2BalancePower + x2ChestBackBalance + x2VSculpt + x2AbRipper + x3 }

private val chest get() = mapOf(
    "Standard Push-Ups" to pushUp(1f),
    "Military Push-Ups" to pushUp(0.75f, "ELBOWS IN"),
    "Wide Fly Push-Ups" to pushUp(1.7f, "WIDE"),
    "Diamond Push-Ups" to prone(PUSH, top, low, tag = "DIAMOND", hands = Hands(0f, diamond = true)),
    "Decline Push-Ups" to prone(
        PUSH,
        pose(at(27, 57), at(52.6, 58.3), at(28, 84), at(86, 60)),
        pose(at(25, 74), at(50.5, 68.5), at(28, 84), at(86, 60)),
        tag = "FEET UP", props = setOf(Prop.FLOOR, Prop.STOOL), hands = Hands(1f),
    ),
    // From hips high, the chest swoops between the hands and up, and back the same way.
    "Dive-Bomber Push-Ups" to prone(
        PUSH,
        diveStart, diveDown, diveLow, diveUp, diveLow, diveDown,
        pace = 650, tag = "DIVE",
    ),
    "Slow-Motion 3-in-1 Push-Ups" to pushUp(1f, "SLOW", pace = 2600),
    "Two-Twitch Speed Push-Ups" to pushUp(1f, "4 FAST · 3 SLOW", pace = 500),
    "Side-to-Side Push-Ups" to fromAbove(
        above(50, at(26, 32), at(74, 32), 2f), above(39, at(26, 32), at(74, 32), 9f),
        above(50, at(26, 32), at(74, 32), 2f), above(61, at(26, 32), at(74, 32), 9f),
        tag = "SIDE TO SIDE",
    ),
    "Plange Push-Ups" to prone(
        PUSH,
        pose(at(34, 60), at(58, 70), at(45, 84), at(89, 82)),
        pose(at(30, 75), at(55.6, 77.5), at(45, 84), at(89, 82)),
        tag = "HANDS BACK", hands = Hands(1f, back = true),
    ),
    // The hands slide apart on the way down and back together on the way up.
    "Floor Flys" to fromAbove(
        above(50, at(36, 34), at(64, 34), 1f), above(50, at(23, 34), at(77, 34), 7f), pace = 1300, tag = "HANDS SLIDE OUT",
    ),
    "Clap or Plyo Push-Ups" to prone(
        PUSH,
        low, top, pose(at(33, 46), at(57, 61), at(34, 66), at(89, 82)), top, pace = 420, tag = "CLAP",
    ),
    "One-Arm Push-Ups" to prone(
        PUSH,
        top.copy(hand2 = at(48, 63)), low.copy(hand2 = at(48, 72)), tag = "ONE ARM",
    ),
    "One-Arm Balance Push-Ups" to prone(
        PUSH,
        top.copy(hand2 = at(48, 63), foot2 = at(88, 66)), low.copy(hand2 = at(48, 72), foot2 = at(88, 68)),
        pace = 1500, tag = "ONE ARM · ONE LEG",
    ),
    "Stacked Foot / Staggered Hands Push-Ups" to prone(
        PUSH,
        top.copy(hand = at(22, 84), hand2 = at(40, 84), foot2 = at(87, 76)),
        low.copy(hand = at(22, 84), hand2 = at(40, 84), foot2 = at(87, 76)),
        tag = "SWITCH EVERY 5", hands = Hands(1f, staggered = true),
    ),
    "Sphinx Push-Ups" to prone(
        TRICEPS,
        pose(at(32, 60), at(56, 69), at(24, 84), at(88, 82)).elbows(at(29, 74)),
        pose(at(36, 71), at(61, 75), at(21, 84), at(89, 82)).elbows(at(35, 84)),
        tag = "FOREARMS",
    ),
    "Prison Cell Push-Ups" to prone(
        PUSH + Muscle.LEGS,
        pose(at(50, 22), at(50, 48), at(52, 49), at(51, 84)),
        pose(at(42, 66), at(62, 72), at(36, 84), at(72, 82)),
        top, low, top.copy(foot = at(54, 81), knee = at(41, 74)), top, low, top.copy(foot2 = at(54, 81), knee2 = at(41, 74)),
        pose(at(42, 66), at(62, 72), at(36, 84), at(72, 82)),
        pace = 650,
    ),
    // One push-up with a hand forward, walk across, one with the other hand forward.
    "Walking Push-Ups" to fromAbove(
        above(44, at(24, 24), at(62, 48), 2f), above(44, at(24, 24), at(62, 48), 9f), above(44, at(24, 24), at(62, 48), 2f),
        above(50, at(34, 36), at(66, 36), 2f),
        above(56, at(38, 48), at(76, 24), 2f), above(56, at(38, 48), at(76, 24), 9f), above(56, at(38, 48), at(76, 24), 2f),
        above(50, at(34, 36), at(66, 36), 2f), tag = "WALK", pace = 600,
    ),
    "Reach High & Under Push-Ups" to prone(
        setOf(Muscle.CHEST, Muscle.ABS),
        top,
        top.copy(hand = at(36, 31), elbow = at(34, 44)),
        top,
        top.copy(hand = at(52, 78), elbow = at(42, 68)),
        tag = "REACH",
    ),
    "Plank to Chaturanga Run" to prone(
        PUSH + Muscle.ABS,
        top, low, low.copy(foot = at(60, 81), knee = at(43, 83)), low, low.copy(foot2 = at(60, 81), knee2 = at(43, 83)), low,
        pace = 500, tag = "RUN",
    ),
    "Plank to Chaturanga Iso" to prone(PUSH + Muscle.ABS, top, low, low, low, pace = 1000, tag = "HOLD"),
    "Dumbbell Cross-Body Blows" to onFloor(
        PUSH,
        lying.side(8, -82, -72, -42), lying.side(-72, -42, 8, -82), pace = 600, tag = "PUNCH ACROSS",
        props = WEIGHTS,
    ),
)

private val back get() = mapOf(
    "Wide Front Pull-Ups" to pullUp(28, "WIDE · OVERHAND", 1.7f),
    "Reverse Grip Chin-Ups" to pullUp(39, "UNDERHAND", 0.9f),
    "Closed Grip Overhand Pull-Ups" to pullUp(45, "CLOSE · OVERHAND", 0.35f),
    "Switch Grip Pull-Ups" to pullUps(*switchGrip(), tag = "SWITCH GRIP", hands = 1f, pace = 650),
    "Corn Cob Pull-Ups" to pullUps(
        hang(33, 35), hang(33, 24), hang(33, 24, -9), hang(33, 24, 9), hang(33, 24),
        tag = "SIDE TO SIDE", hands = 1.2f, pace = 700,
    ),
    "Towel Pull-Ups" to pullUps(hang(38, 35), hang(38, 23), tag = "TOWELS", hands = 1f, towels = true),
    "Chin-Ups" to pullUp(41, "UNDERHAND", 0.7f),
    "Max Rep Pull-Ups" to pullUps(hang(30, 35), hang(30, 23), tag = "MAX REPS", hands = 1.5f, pace = 700),
    "Heavy Pants" to fromSide(ROW, hanging, bent.side(158, 80), tag = "BOTH ARMS"),
    "Lawnmowers" to fromSide(
        ROW,
        bent.side(90, 90, 70, 80), bent.side(165, 80, 70, 80), tag = "ONE ARM", props = setOf(Prop.FLOOR, Prop.ONE_DUMBBELL),
    ),
    "Elbows-Out Lawnmowers" to standingFront(
        ROW,
        bentFront.left(100, 95).right(100, 110), bentFront.left(185, 70).right(100, 110),
        tag = "ELBOW OUT", props = setOf(Prop.FLOOR, Prop.ONE_DUMBBELL),
    ),
    "Reverse Grip Bent-Over Rows" to fromSide(ROW, hanging, pulled, tag = "UNDERHAND"),
    "Back Flys" to standingFront(setOf(Muscle.BACK, Muscle.SHOULDERS), bentFront.both(100, 92), bentFront.both(192, 185), tag = "BENT OVER"),
    "Seated Bent-Over Back Flys" to standingFront(
        setOf(Muscle.BACK, Muscle.SHOULDERS),
        seatedFly(100, 92), seatedFly(192, 185), props = setOf(Prop.FLOOR, Prop.SEAT, Prop.DUMBBELLS), tag = "SEATED",
    ),
    "Congdon Locomotives" to fromSide(
        ROW,
        bent.side(165, 90, 45, 20), bent.side(45, 20, 165, 90), pace = 700, tag = "ALTERNATE",
    ),
    "Superman" to prone(
        setOf(Muscle.BACK),
        pose(at(34, 82), at(60, 83), at(6, 83), at(95.5, 83)),
        pose(at(35, 70), at(60, 83), at(10, 60), at(93.5, 70)),
        pose(at(35, 70), at(60, 83), at(10, 60), at(93.5, 70)),
        pace = 1400, tag = "HOLD 10 s",
    ),
)

private fun seatedFly(upper: Number, fore: Number) =
    pose(at(50, 52), at(50, 66), at(42, 80), at(42, 95), at(58, 80), at(58, 95))
        .copy(knee = at(37, 74), knee2 = at(63, 74))
        .both(upper, fore)

private val shoulders get() = mapOf(
    "Alternating Shoulder Presses" to standingFront(PRESS, upright.left(183, -80).right(120, -95), upright.left(120, -95).right(183, -80)),
    "Deep Swimmer's Presses" to standingFront(
        PRESS,
        upright.copy(hand = at(46, 29), hand2 = at(54, 29), elbow = at(44, 43), elbow2 = at(56, 43)),
        upright.both(182, -92), upright.both(-115, -80), upright.both(182, -92), tag = "OPEN AND PRESS", pace = 900,
    ),
    "Pike Presses" to prone(
        PRESS,
        pose(at(38, 63), at(57, 46), at(28, 84), at(73, 84)),
        pose(at(34, 74), at(54, 56), at(28, 84), at(73, 84)),
        tag = "HIPS HIGH",
    ),
    "Upright Rows" to standingFront(
        SHOULDERS,
        upright.copy(hand = at(46, 61), hand2 = at(54, 61), elbow = at(40, 47), elbow2 = at(60, 47)),
        upright.copy(hand = at(46, 35), hand2 = at(54, 35), elbow = at(29, 30), elbow2 = at(71, 30)),
        tag = "TO THE CHIN",
    ),
    "Two-Angle Shoulder Flys" to standingFront(
        SHOULDERS,
        arms.say("TO THE SIDE"), wide.say("TO THE SIDE"), arms.say("TO THE SIDE"),
        sideRaise(92, 92, "TO THE FRONT"), sideRaise(2, 2, "TO THE FRONT"), sideRaise(92, 92, "TO THE FRONT"), pace = 850,
    ),
    "In & Out Shoulder Flys" to standingFront(
        SHOULDERS,
        upright.both(104, 52).say("OUT"), wideBent.say("OUT"), upright.both(104, 52).say("OUT"),
        sideRaise(90, 0, "IN"), sideRaise(0, -90, "IN"), sideRaise(90, 0, "IN"), pace = 850,
    ),
    "In & Out Straight-Arm Shoulder Flys" to standingFront(
        SHOULDERS,
        arms.say("OUT"), wide.say("OUT"), arms.say("OUT"),
        sideRaise(92, 92, "IN"), sideRaise(2, 2, "IN"), sideRaise(92, 92, "IN"), pace = 850,
    ),
    "Pour Flys" to standingFront(SHOULDERS, arms, wide, wide.copy(tilt = 70f), wide, tag = "POUR", pace = 900),
    "Scarecrows" to standingFront(SHOULDERS, upright.both(185, 90), upright.both(185, -90), tag = "ROTATE"),
    "Y-Presses" to standingFront(PRESS, upright.both(150, -90), upright.both(-122, -122), tag = "Y"),
    "Weighted Circles" to standingFront(
        SHOULDERS,
        upright.both(174, 174), upright.both(182, 190), upright.both(190, 182), upright.both(182, 174),
        pace = 300, tag = "CIRCLES",
    ),
    "Slo-Mo Throws" to fromSide(SHOULDERS, stand.side(185, -80, 90, 90), stand.side(-25, 5, 90, 90), pace = 2200, tag = "SLOW"),
    "Fly-Row Presses" to standingFront(
        setOf(Muscle.SHOULDERS, Muscle.BACK),
        arms.say("FLY"), wide.say("ROW"), upright.both(140, -60).say("PRESS"), upright.both(-112, -82).say("PRESS"),
        upright.both(140, -60).say("PRESS"), pace = 900,
    ),
)

private val triceps get() = mapOf(
    "Two-Arm Tricep Kickbacks" to fromSide(TRICEPS, bent.side(172, 92), bent.side(172, 170), tag = "BOTH ARMS"),
    "Flip-Grip Twist Tricep Kickbacks" to fromSide(
        TRICEPS,
        bent.side(172, 92).hammer(), bent.side(172, 170), tag = "TWIST",
    ),
    "Chair Dips" to Figure(
        listOf(
            pose(at(40, 35), at(43, 60), at(36, 61), at(70, 84)),
            pose(at(40, 49), at(43, 74), at(36, 61), at(70, 84)),
        ),
        TRICEPS, setOf(Prop.FLOOR, Prop.CHAIR), floor = 88f, pace = 1200,
    ),
    // On one side, chest towards us: the top hand pushes, the other arm hugs the waist.
    "Side Tri-Rises" to onFloor(
        TRICEPS,
        sideLying(at(31, 79.5), elbow = at(41, 74)),
        sideLying(at(37, 64), elbow = at(37, 75)),
        tag = "ON YOUR SIDE",
    ),
    "Lying-Down Tricep Extensions" to onFloor(TRICEPS, lying.side(-92, -92), lying.side(-92, 172), props = WEIGHTS),
    "Lying Tricep Extensions" to onFloor(TRICEPS, lying.side(-92, -92), lying.side(-105, 165), props = WEIGHTS),
    "Overhead Tricep Extensions" to fromSide(TRICEPS, stand.side(-88, -88), stand.side(-80, 135)),
    "Side-Leaning Tricep Extensions" to standingFront(
        TRICEPS,
        legsFront(0, 0).copy(shoulder = at(59, 37)).left(100, 95).arm(1, true, -95, -95),
        legsFront(0, 0).copy(shoulder = at(59, 37)).left(100, 95).arm(1, true, -75, 200),
        tag = "LEAN", props = setOf(Prop.FLOOR, Prop.DUMBBELLS),
    ),
    // A football pass with one arm, out and back under control.
    "Throw the Bomb" to fromSide(
        setOf(Muscle.SHOULDERS, Muscle.TRICEPS),
        cocked, leading, release, followThrough, release, leading,
        tag = "ONE ARM · THROW", pace = 750, props = setOf(Prop.FLOOR, Prop.ONE_DUMBBELL),
    ),
    "Front-to-Back Tricep Extensions" to fromSide(
        TRICEPS,
        stand.side(-40, -40).say("FRONT"), stand.side(-88, -88).say("BACK"), stand.side(-82, 135).say("BACK"),
        stand.side(-88, -88).say("FRONT"), pace = 800,
    ),
)

private val biceps get() = mapOf(
    "Standing Bicep Curls" to curls(curlDown, curlHalf, curlUp, curlHalf, pace = 650),
    "In & Out Bicep Curls" to inAndOut(hammer = false),
    "In-Out Hammer Curls" to inAndOut(hammer = true),
    "Full Supination Concentration Curls" to standingFront(
        BICEPS,
        supinated(), supinated(left = true), supinated(), supinated(right = true),
        tag = "ONE ARM, TURN THE PALM UP", pace = 1200,
    ),
    "One-Arm Concentration Curls" to fromSide(
        BICEPS,
        concentration(80), concentration(-55), tag = "ONE ARM", props = setOf(Prop.FLOOR, Prop.SEAT, Prop.ONE_DUMBBELL),
    ).copy(floor = 92f),
    "Static Arm Curls" to curls(
        stand.side(92, 78, 92, 0), stand.side(92, -62, 92, 0), stand.side(92, 78, 92, 0),
        stand.side(92, 0, 92, 78), stand.side(92, 0, 92, -62), stand.side(92, 0, 92, 78), tag = "HOLD ONE",
    ),
    "Crouching Cohen Curls" to fromSide(
        BICEPS,
        crouch.side(55, 65), crouch.side(55, -60), tag = "SQUAT LOW",
    ),
    "One-Arm Cross-Body Curls" to standingFront(
        BICEPS,
        arms, arms.copy(hand = at(55, 38), elbow = at(40, 48)), arms, arms.copy(hand2 = at(45, 38), elbow2 = at(60, 48)),
        tag = "ACROSS",
    ),
    // Seven from the bottom to half way, seven from half way up, seven all the way.
    "Twenty-Ones" to curls(
        curlDown.say("LOW 7"), curlHalf.say("LOW 7"), curlDown.say("LOW 7"), curlHalf.say("HIGH 7"),
        curlUp.say("HIGH 7"), curlHalf.say("FULL 7"), curlDown.say("FULL 7"), curlUp.say("FULL 7"),
    ),
    "Open Arm Curls" to standingFront(
        BICEPS,
        frontCurl(17f, 60f, "OPEN"), frontCurl(24f, 40f, "OPEN"),
    ),
    "One-Arm Corkscrew Curls" to curls(
        stand.side(92, 78, 92, 85).hammer(), stand.side(92, 0, 92, 85), stand.side(55, -80, 92, 85),
        stand.side(92, 0, 92, 85), tag = "TWIST UP",
    ),
    "Curl-Up/Hammer Downs" to curls(
        curlDown.say("CURL UP"), curlHalf.say("CURL UP"), curlUp.say("HAMMER DOWN").hammer(),
        curlHalf.say("HAMMER DOWN").hammer(),
    ),
    "Hammer Curls" to curls(curlDown.hammer(), curlHalf.hammer(), curlUp.hammer(), curlHalf.hammer(), tag = "HAMMER", pace = 650),
    "Strip-Set Curls" to curls(curlDown, curlHalf, curlUp, curlHalf, tag = "LESS WEIGHT EACH SET", pace = 500),
    "Congdon Curls" to curls(curlDown.hammer(), curlUp.hammer(), curlUp, curlDown, tag = "UP HAMMER, DOWN FLAT", pace = 1100),
)

private val legsAndCalves get() = mapOf(
    "Balanced Lunges" to fromSide(
        LEGS,
        pose(at(46, 39), at(46, 65), at(48, 66), at(62, 96), foot2 = at(25, 66.5)),
        pose(at(46, 50), at(46, 76), at(48, 77), at(62, 96), foot2 = at(25, 66.5)),
        props = setOf(Prop.FLOOR, Prop.BENCH), tag = "BACK FOOT UP",
    ),
    "Calf-Raise Squats" to legs(
        stand, squat, stand, stand.copy(shoulder = at(47, 29), hip = at(47, 55)).hands(at(49, 56)).feet(at(48, 92)),
        props = WEIGHTS, pace = 800,
    ),
    "Super Skaters" to standingFront(
        LEGS,
        skate(-1), legsFront(0, 2), skate(1), legsFront(0, 2), props = setOf(Prop.FLOOR), pace = 600, tag = "SKATE",
    ),
    "Wall Squats" to legs(
        pose(at(33, 47), at(34, 73), at(36, 74), at(53, 96)),
        pose(at(33, 48), at(34, 74), at(36, 75), at(53, 96)),
        props = setOf(Prop.FLOOR, Prop.WALL), tag = "HOLD",
    ),
    "Single-Leg Wall Squat" to legs(
        pose(at(33, 47), at(34, 73), at(36, 74), at(51, 96), foot2 = at(69, 77)),
        pose(at(33, 48), at(34, 74), at(36, 75), at(51, 96), foot2 = at(69, 78)),
        props = setOf(Prop.FLOOR, Prop.WALL), tag = "ONE LEG · HOLD",
    ),
    "Step Back Lunges" to legs(stand, lunge(), stand, lunge(first = false), props = WEIGHTS, tag = "STEP BACK"),
    "Alternating Side Lunges" to standingFront(
        LEGS,
        legsFront(0, 0), legsFront(-14, 12, at(24, 96), at(66, 96)), legsFront(0, 0),
        legsFront(14, 12, at(34, 96), at(76, 96)), tag = "SIDE",
    ),
    "Deadlift Squats" to legs(
        stand,
        pose(at(66, 66), at(46, 62), at(64, 93), at(50, 96), foot2 = at(14, 66)),
        tag = "ONE LEG",
    ),
    "Three-Way Lunges" to threeWays(),
    "Sneaky Lunges" to legs(
        lunge().side(-55, -55), lunge(drop = 8f).side(-55, -55), stand.side(-58, -58),
        lunge(first = false).side(-55, -55), lunge(first = false, drop = 8f).side(-55, -55), stand.side(-58, -58),
        tag = "SLOW AND QUIET", pace = 1000,
    ),
    "Chair Salutations" to legs(chairPose, chairPose.copy(hip = at(40, 74)), tag = "HOLD", pace = 1500),
    "Toe-Roll Iso Lunges" to legs(
        lunge(), lunge().copy(shoulder = at(55, 46), hip = at(55, 72), foot2 = at(30, 91)).hands(at(57, 73)),
        props = WEIGHTS, tag = "ROLL ONTO THE TOES",
    ),
    "Groucho Walk" to legs(
        pose(at(52, 52), at(42, 74), at(62, 64), at(60, 96), foot2 = at(30, 96)),
        pose(at(52, 54), at(42, 76), at(62, 66), at(48, 90), foot2 = at(42, 96)),
        pose(at(52, 52), at(42, 74), at(62, 64), at(30, 96), foot2 = at(60, 96)),
        pose(at(52, 54), at(42, 76), at(62, 66), at(42, 96), foot2 = at(48, 90)),
        pace = 450, tag = "STAY LOW",
    ),
    "Calf Raises, Toes Out" to calfRaise(1, "TOES OUT"),
    "Calf Raises, Feet Parallel" to calfRaise(0, "PARALLEL"),
    "Calf Raises, Toes In" to calfRaise(-1, "TOES IN"),
    "80/20 Siebers Speed Squats" to standingFront(
        LEGS,
        legsFront(-8, 0, at(36, 96), at(64, 96)), legsFront(-8, 14, at(36, 96), at(64, 96)),
        props = setOf(Prop.FLOOR), pace = 500, tag = "80/20 · FAST",
    ),
    "Squat Runs" to fromSide(
        LEGS,
        squat.side(45, -10, 135, 90), squat.side(135, 90, 45, -10), props = WEIGHTS, pace = 350, tag = "RUN THE ARMS",
    ),
    "Leaning Crescent Lunges" to fromSide(
        LEGS + Muscle.ABS,
        stand, lunge().copy(shoulder = at(55, 48)).side(-55, -55, 115, 100), stand,
        lunge(first = false).copy(shoulder = at(55, 48)).side(115, 100, -55, -55), props = WEIGHTS, tag = "LEAN AND REACH",
    ),
    "Low Lateral Skaters" to standingFront(
        LEGS,
        skate(-1, 17), legsFront(0, 15, at(36, 96), at(64, 96)), skate(1, 17), legsFront(0, 15, at(36, 96), at(64, 96)),
        props = setOf(Prop.FLOOR), pace = 650, tag = "STAY LOW",
    ),
    "Lunge & Reach" to fromSide(
        LEGS + Muscle.SHOULDERS,
        stand, lunge().side(0, -5), stand, lunge(first = false).side(0, -5), props = WEIGHTS, tag = "REACH",
    ),
    // Each label names the move that starts there.
    "Lunge Kickback Curl Press" to fromSide(
        setOf(Muscle.LEGS, Muscle.BICEPS, Muscle.TRICEPS),
        lunge(word = "KICKBACK").side(170, 100), lunge(word = "KICKBACK").side(170, 170),
        lunge(word = "CURL").side(92, 80), lunge(word = "PRESS").side(92, -60),
        lunge(word = "STAND").side(-80, -85), stand.say("LUNGE"), props = WEIGHTS, pace = 800,
    ),
    "Towel Hoppers" to standingFront(
        LEGS,
        legsFront(-16, 12, at(28, 96), at(40, 96)), legsFront(0, -4, at(44, 82), at(56, 82)),
        legsFront(16, 12, at(60, 96), at(72, 96)), legsFront(0, -4, at(44, 82), at(56, 82)),
        props = setOf(Prop.FLOOR, Prop.MAT), pace = 420, tag = "HOP OVER",
    ),
    "Squat X-Press" to standingFront(
        setOf(Muscle.LEGS, Muscle.SHOULDERS),
        legsFront(0, 14, at(38, 96), at(62, 96)).copy(hand = at(58, 58), hand2 = at(42, 58), elbow = at(44, 60), elbow2 = at(56, 60)),
        legsFront(0, 0, at(38, 96), at(62, 96)).both(-125, -125), tag = "X",
    ),
)

private val abs get() = mapOf(
    // Both legs stretch out and both knees come in to the chest, without touching the floor.
    "In & Outs" to onFloor(ABS, vee, tuck, tag = "BOTH KNEES IN", pace = 1000),
    "Bicycles" to onFloor(ABS, *pedals.toTypedArray(), pace = 420, tag = "FORWARD"),
    "Reverse Bicycles" to onFloor(ABS, *pedals.reversed().toTypedArray(), pace = 420, tag = "BACKWARDS"),
    // Arms open wide as the legs go out, then they hug both knees.
    "Crunchy Frog" to onFloor(
        ABS,
        vee.side(200, 190).say("OPEN"), tuck.side(35, -5).say("HUG"), pace = 1100,
    ),
    "Wide Leg Sit-Ups" to onFloor(
        ABS,
        wideSitUp(at(30, 81.5), at(2, 82)), wideSitUp(at(39.5, 61), at(65, 50)),
        wideSitUp(at(65, 56.5), at(88, 72.5)), wideSitUp(at(39.5, 61), at(65, 50)),
        tag = "SIT UP AND REACH", pace = 850, props = setOf(Prop.FLOOR, Prop.LEGS_WIDE),
    ),
    // Both legs straight, one up and one just off the floor, changing over.
    "Fifer Scissors" to onFloor(
        ABS,
        flat.copy(foot = at(58, 45), foot2 = at(91, 75)), flat.copy(foot = at(91, 75), foot2 = at(58, 45)),
        tag = "SWITCH", pace = 900,
    ),
    // Soles together and knees apart: the far knee shows above the near one.
    "Hip Rock 'n Raise" to onFloor(
        ABS,
        flat.copy(foot = at(71, 72), foot2 = at(71, 72), knee = at(67, 85), knee2 = at(65, 63)),
        flat.copy(shoulder = at(31, 81), hip = at(50, 68), foot = at(52, 36), foot2 = at(52, 36), knee = at(60, 54), knee2 = at(43, 52)),
        tag = "KNEES OUT",
    ),
    // Legs straight up throughout: the hips leave the floor, the heels go to the ceiling.
    "Pulse Ups" to onFloor(
        ABS,
        flat.feet(at(57, 45)), flat.copy(hip = at(53, 71)).feet(at(52, 35.5)), tag = "BOTH HEELS UP", pace = 700,
    ),
    "V-Up / Roll-Up" to onFloor(
        ABS,
        flat.say("V-UP"),
        pose(at(38, 62), at(54, 82), at(62, 55), at(78, 56)).say("V-UP"),
        flat.say("ROLL-UP"),
        pose(at(51, 56), at(56, 82), at(78, 70), at(91.5, 82)).say("ROLL-UP"),
    ),
    // On one side: both legs and the trunk come up together, the top elbow going to meet them.
    "Oblique V-Ups" to onFloor(
        ABS,
        flat.copy(hand = at(24, 76), elbow = at(18, 68), hand2 = at(48, 84), elbow2 = at(36, 85)),
        pose(at(37, 66), at(55, 81), at(32, 56), at(80, 57)).copy(elbow = at(46, 57), hand2 = at(34, 85), elbow2 = at(26, 79)),
        tag = "ON YOUR SIDE",
    ),
    // One leg up; hand over hand towards the foot, and back down.
    "Leg Climbs" to onFloor(
        ABS,
        climb(at(33, 79), at(55, 68), at(56, 75)),
        climb(at(36, 71), at(58, 57), at(56, 68)),
        climb(at(39, 65), at(58, 57), at(58, 48)),
        climb(at(36, 71), at(56, 68), at(58, 48)),
        pace = 550, tag = "CLIMB",
    ),
    // Leaning back with the feet off the floor, the joined hands touch down on each side.
    "Mason Twist" to Figure(
        listOf(twist(-1), twist(0), twist(1), twist(0)), ABS, setOf(Prop.FLOOR),
        front = true, bend = -1, bend2 = 1, floor = 92f, pace = 550, tag = "SIDE TO SIDE", legsInFront = true, toes = 0,
    ),
)

/** Lying with the near leg up and the other just off the floor, hands on the raised one. */
private fun climb(shoulder: Offset, first: Offset, second: Offset) =
    pose(shoulder, at(56, 81), first, at(58, 45), second, at(91.5, 79))

// The legs stay open on the floor, the far one higher up the picture, while the trunk comes up.
private fun wideSitUp(shoulder: Offset, hands: Offset) = pose(shoulder, at(56, 81), hands, at(91, 85), foot2 = at(87, 68))
    .copy(knee = at(73.5, 83), knee2 = at(71.5, 74.5))

private fun twist(side: Int): Pose {
    val lean = 50 + side * 8f
    val hands = at(50 + side * 31f, if (side == 0) 64f else 87f)
    val shoulder = at(lean, if (side == 0) 54 else 58)
    // The feet are held off the floor, nearer to us, with the knees apart.
    return pose(shoulder, at(50, 80), at(hands.x - 1.5f, hands.y), at(43, 83), at(hands.x + 1.5f, hands.y), at(57, 83))
        .copy(knee = at(32, 69), knee2 = at(68, 69), head = at(lean + side * 4f, shoulder.y - 10))
        // With the hands in front of the chest the elbows stick out, clear of each other.
        .let { if (side == 0) it.copy(elbow = at(36, 68), elbow2 = at(64, 68)) else it }
}

// X2 Core, in the order of its worksheet.
private val x2Core get() = mapOf(
    // On the forearms, a knee driven in under the chest and back, a leg at a time.
    "Sphinx Plank Crunch" to prone(
        ABS,
        pose(at(30, 71), at(54, 76), at(21, 85), at(88, 83)).elbows(at(31, 85)),
        pose(at(30, 71), at(54, 76), at(21, 85), at(88, 83)).elbows(at(31, 85)).copy(foot = at(55, 80), knee = at(41, 82)),
        pose(at(30, 71), at(54, 76), at(21, 85), at(88, 83)).elbows(at(31, 85)),
        pose(at(30, 71), at(54, 76), at(21, 85), at(88, 83)).elbows(at(31, 85)).copy(foot2 = at(55, 80), knee2 = at(41, 82)),
        tag = "FOREARMS",
    ),
    // On one leg, level from the fingertips to the free heel, then up with the knee to the elbows.
    "Warrior 3 Cross Crunch" to fromSide(
        setOf(Muscle.ABS, Muscle.LEGS),
        pose(at(68, 56), at(42, 58), at(93, 56), at(42, 96), at(93, 56), at(4, 58)),
        pose(at(49, 37), at(47, 60), at(55, 38), at(48, 96), at(55, 38), at(60, 76))
            .copy(elbow = at(52, 52), elbow2 = at(52, 52), knee2 = at(65, 58)),
        pace = 1500, tag = "ELBOW TO KNEE",
    ),
    // Down with the hands to the floor, walked out to a plank, on to the forearms and back up.
    "Single Leg Walk Out to Sphinx" to fromSide(
        setOf(Muscle.ABS, Muscle.LEGS),
        pose(at(47, 34), at(47, 60), at(49, 61), at(48, 96)),
        pose(at(58, 62), at(38, 70), at(62, 90), at(45, 96)),
        pose(at(72, 60), at(46, 68), at(76, 86), at(14, 86)),
        pose(at(72, 70), at(46, 76), at(82, 86), at(14, 86)).elbows(at(72, 86)),
        pace = 1800, tag = "WALK OUT",
    ),
    // High side plank on one straight arm; the top arm goes overhead as the top leg lifts, like a side jack.
    "Half Angel" to prone(
        ABS,
        pose(at(28, 50), at(56, 68), at(28, 88), at(86, 86)).copy(hand2 = at(52, 76)),
        pose(at(28, 50), at(56, 68), at(28, 88), at(86, 86)).copy(hand2 = at(30, 12)),
        tag = "ARM OVERHEAD",
    ),
    // Rocking from the back, knees in and hands on the shins, up to a V and down again.
    "Roller Boat" to prone(
        ABS,
        pose(at(30, 80), at(52, 80), at(52, 66), at(64, 70)).elbows(at(44, 72)),
        pose(at(42, 62), at(52, 82), at(66, 68), at(76, 80)).elbows(at(56, 66)),
        pose(at(40, 60), at(50, 82), at(72, 52), at(80, 60)).elbows(at(58, 60)),
        tag = "ROCK",
    ),
    // A push-up with one hand up on the ball, the ball rolled across, and again from the other side.
    "3 Speed Med Ball Push-Up" to prone(
        setOf(Muscle.CHEST, Muscle.ABS),
        pose(at(30, 58), at(56, 64), at(24, 84), at(86, 83)),
        pose(at(30, 71), at(56, 73), at(24, 84), at(86, 83)).elbows(at(40, 80)),
        tag = "HAND ON BALL",
    ),
    // A leap from one foot to the other, landing in a squat with the free leg behind.
    "One Leg Lateral Leap Squat" to legs(
        pose(at(46, 38), at(46, 60), at(52, 62), at(48, 96), foot2 = at(36, 84)),
        pose(at(52, 50), at(48, 66), at(60, 80), at(44, 96), foot2 = at(30, 86)),
        pose(at(46, 38), at(46, 58), at(52, 60), at(48, 96), foot2 = at(46, 82)),
        tag = "LEAP",
    ),
    // Forearms on the ball, stirring it round in circles.
    "Core Circle" to prone(
        ABS,
        pose(at(34, 52), at(60, 66), at(26, 66), at(88, 83)).elbows(at(32, 66)),
        pose(at(32, 52), at(58, 66), at(22, 66), at(88, 83)).elbows(at(30, 66)),
        tag = "CIRCLES",
    ),
    // A lunge, a jump with the knee driven up and the arms overhead, and down into the other lunge.
    "Holmsen Screamer Lunge" to legs(
        pose(at(46, 40), at(46, 62), at(58, 40), at(34, 96), foot2 = at(66, 96)),
        pose(at(50, 24), at(50, 50), at(58, 6), at(50, 78), foot2 = at(66, 58)),
        pose(at(46, 40), at(46, 62), at(58, 40), at(66, 96), foot2 = at(34, 96)),
        tag = "SCREAMER", pace = 900,
    ),
    // Ball at the chest: down, back on to the shoulders with the legs over, and forward to a jump.
    "Med Ball Dreya Roll" to legs(
        pose(at(47, 34), at(47, 60), at(50, 46), at(48, 96)),
        pose(at(38, 60), at(24, 78), at(44, 66), at(44, 92)),
        pose(at(28, 82), at(46, 50), at(34, 80), at(46, 26)),
        pose(at(47, 26), at(47, 52), at(50, 38), at(48, 78)),
        tag = "ROLL AND JUMP", pace = 1100,
    ),
    // Hands on the ball in a plank, the feet jumped in, up with the ball overhead and back down.
    "Plank Burpee on Stability Ball" to prone(
        setOf(Muscle.ABS, Muscle.CHEST),
        pose(at(36, 52), at(60, 66), at(32, 68), at(90, 83)),
        pose(at(40, 58), at(60, 70), at(32, 68), at(62, 90)),
        pose(at(47, 30), at(47, 58), at(47, 6), at(48, 96)),
        tag = "BALL OVERHEAD",
    ),
    // In a banana with the ball overhead, up into a V to pass it to the feet, and back down.
    "Banana Ball Switch Crunch" to prone(
        ABS,
        pose(at(30, 78), at(52, 80), at(8, 70), at(88, 70)),
        pose(at(42, 58), at(52, 82), at(76, 56), at(80, 58)),
        pose(at(30, 78), at(52, 80), at(8, 70), at(88, 70)),
        tag = "SWITCH",
    ),
    // The ball at the chest, down into a squat, and up pressing it overhead.
    "3-Point Squat Press with Med Ball" to legs(
        pose(at(47, 34), at(47, 60), at(52, 46), at(48, 96)),
        pose(at(38, 50), at(30, 72), at(50, 56), at(52, 96)).copy(knee = at(60, 76)),
        pose(at(47, 34), at(47, 60), at(50, 6), at(48, 96)),
        tag = "SQUAT AND PRESS",
    ),
    // Forearms on the ball, a knee brought in slowly, then the other.
    "Slo-Mo Balance Climber" to prone(
        ABS,
        pose(at(34, 52), at(60, 66), at(26, 66), at(90, 83)).elbows(at(32, 66)),
        pose(at(34, 52), at(60, 66), at(26, 66), at(90, 83), foot2 = at(46, 66)).elbows(at(32, 66)),
        tag = "SLOW KNEES",
    ),
    // Wide stance, down to the hands, the chest dived through low and up, then a jump.
    "X2 Diver" to prone(
        setOf(Muscle.ABS, Muscle.CHEST),
        pose(at(50, 56), at(46, 32), at(40, 84), at(60, 84)),
        pose(at(28, 78), at(64, 70), at(30, 86), at(86, 83)),
        pose(at(30, 56), at(66, 66), at(26, 84), at(86, 83)),
        tag = "DIVE",
    ),
    // From the plank, an arm to the ceiling, then the elbow in to the knee under the body.
    "Ryan Sphinx Twist Crunch" to prone(
        ABS,
        pose(at(28, 60), at(54, 68), at(28, 84), at(88, 83)),
        pose(at(28, 60), at(54, 68), at(28, 84), at(88, 83)).copy(hand2 = at(28, 30)),
        pose(at(30, 62), at(54, 68), at(28, 84), at(88, 83)).copy(hand2 = at(46, 74)),
        tag = "TWIST AND CRUNCH",
    ),
    // The ball down, the feet back to a plank with one leg up, a push-up, and up with the ball overhead.
    "One Leg Med Ball Burpee" to prone(
        setOf(Muscle.ABS, Muscle.CHEST),
        pose(at(34, 54), at(60, 66), at(30, 82), at(90, 83), foot2 = at(88, 62)),
        pose(at(34, 72), at(60, 74), at(30, 82), at(90, 83), foot2 = at(88, 64)).elbows(at(40, 80)),
        pose(at(47, 34), at(47, 60), at(48, 6), at(48, 96)),
        tag = "ONE LEG",
    ),
)

private val core get() = mapOf(
    // Held on the back, rolled to the side, held on the front and back again.
    "Banana Rolls" to onFloor(
        ABS,
        banana("BACK"), banana("BACK"), onSide("SIDE"), superman("FRONT"), superman("FRONT"), onSide("SIDE"),
    ),
    // Rocking on the front holding the ankles, then over onto the back into a boat.
    "Bow to Boat" to onFloor(
        setOf(Muscle.ABS, Muscle.BACK),
        bow(0f), bow(3f), bow(0f), boat, boat, boat,
        pace = 800,
    ),
    "Side Hip Raise" to onFloor(
        ABS,
        pose(at(32, 68), at(56, 83), at(46, 85), at(90, 83), at(32, 44)).copy(elbow = at(32, 82)),
        pose(at(32, 68), at(56, 70), at(46, 85), at(90, 83), at(32, 44)).copy(elbow = at(32, 82)),
        tag = "ON YOUR SIDE",
    ),
    "Superman Banana" to prone(
        setOf(Muscle.BACK, Muscle.ABS),
        superman("SUPERMAN"), superman("SUPERMAN"), banana("BANANA"), banana("BANANA"),
    ),
    "Steam Engine" to standingFront(
        ABS,
        engine(0), engine(-1), engine(0), engine(1), props = setOf(Prop.FLOOR), pace = 500, tag = "ELBOW TO KNEE",
    ),
    "Dreya Rolls" to onFloor(
        ABS,
        pose(at(40, 60), at(50, 82), at(62, 70), at(66, 83)),
        pose(at(32, 81), at(52, 72), at(56, 80), at(30, 52)),
        tag = "ROLL BACK AND UP",
    ),
    "Halfback" to prone(
        setOf(Muscle.BACK),
        pose(at(34, 81), at(60, 82), at(53, 74), at(92, 82)),
        pose(at(36, 68), at(60, 82), at(53, 66), at(92, 82)),
        tag = "HANDS BEHIND",
    ),
    "Table Dip Leg Raises" to onFloor(
        setOf(Muscle.TRICEPS, Muscle.ABS),
        pose(at(32, 64), at(56, 66), at(28, 85), at(77, 85)),
        pose(at(33, 68), at(50, 82), at(28, 85), at(77, 85)),
        pose(at(32, 64), at(56, 66), at(28, 85), at(77, 85)),
        pose(at(32, 64), at(56, 66), at(28, 85), at(87, 56), foot2 = at(77, 85)),
        pace = 800,
    ),
)

// Hands and feet clear of the floor, on the back, on the side or on the front.
private fun banana(word: String) = pose(at(34, 74), at(55, 83), at(8, 66), at(89, 72)).copy(label = word, face = 1)
private fun onSide(word: String) = pose(at(34, 80), at(56, 82), at(7, 79), at(91, 80)).copy(label = word, face = 1)
private fun superman(word: String) = pose(at(35, 70), at(60, 83), at(10, 60), at(93.5, 70)).copy(label = word, face = -1)

/** Face down, chest and thighs up, both hands holding the ankles, rocked by [rock]. */
private fun bow(rock: Float) = pose(at(38, 68f - rock), at(55, 82), at(58, 62), at(58, 62))
    .knees(at(72.5, 76f + rock)).copy(label = "BOW", face = -1)

private val boat = pose(at(36, 62), at(52, 81), at(61, 64), at(80, 57)).say("BOAT")

/** Standing with the hands behind the head, lifting one knee to the opposite elbow: -1, 0 or 1. */
private fun engine(side: Int): Pose {
    val pose = upright.copy(hand = at(45, 24), hand2 = at(55, 24), elbow = at(31, 30), elbow2 = at(69, 30))
    return when (side) {
        -1 -> pose.copy(shoulder = at(48, 39), knee = at(48, 62), foot = at(46, 78), elbow2 = at(52, 52), hand2 = at(52, 34), hand = at(44, 30))
        1 -> pose.copy(shoulder = at(52, 39), knee2 = at(52, 62), foot2 = at(54, 78), elbow = at(48, 52), hand = at(48, 34), hand2 = at(56, 30))
        else -> pose.copy(knee = at(44, 78), knee2 = at(56, 78))
    }
}

/** X2 Total Body drawn from the nearest figures that already exist, until each has its own. */
private val x2TotalBody get() = mapOf(
    "1-Arm Chest Press" to chest.getValue("Standard Push-Ups"),
    "4-Position Pull-Up" to back.getValue("Wide Front Pull-Ups"),
    "Push-Up Side Arm Balance" to chest.getValue("One-Arm Balance Push-Ups"),
    "Switch Lunge Press" to legsAndCalves.getValue("Lunge Kickback Curl Press"),
    "Warrior 3 Kickback" to triceps.getValue("Two-Arm Tricep Kickbacks"),
    "Warrior 3 Curl" to biceps.getValue("Standing Bicep Curls"),
    "Boing Push-Up" to chest.getValue("Decline Push-Ups"),
    "Crunchy Lever Pull-Up" to back.getValue("Wide Front Pull-Ups"),
    "Mule Kick Burpee" to chest.getValue("Plank to Chaturanga Run"),
    "Swimmer's Curl Press in Half Chair" to shoulders.getValue("Deep Swimmer's Presses"),
    "Balance Kickback on Stability Ball" to triceps.getValue("Two-Arm Tricep Kickbacks"),
    "Rocket Launcher Preacher Curl" to biceps.getValue("Crouching Cohen Curls"),
)

/** X2 Shoulders + Arms drawn from the nearest figures that already exist, until each has its own. */
private val x2ShouldersArms get() = mapOf(
    "Balance Curl" to biceps.getValue("Standing Bicep Curls"),
    "Arnold Press" to shoulders.getValue("Alternating Shoulder Presses"),
    "Overhead Tricep Pull" to triceps.getValue("Overhead Tricep Extensions"),
    "Six Direction Shoulder Fly" to shoulders.getValue("Two-Angle Shoulder Flys"),
    "Crazy Eight" to shoulders.getValue("Weighted Circles"),
    "Y-T Fly" to shoulders.getValue("Y-Presses"),
    "Rocket Launcher Tricep Kickback" to triceps.getValue("Two-Arm Tricep Kickbacks"),
)

/** X2 Base + Back drawn from the nearest figures that already exist, until each has its own. */
private val x2BaseBack get() = mapOf(
    "No Kip Pull-Up" to back.getValue("Wide Front Pull-Ups"),
    "Plyo Frog Squat" to legsAndCalves.getValue("Calf-Raise Squats"),
    "Wide Leg Close Grip Chin-Up" to back.getValue("Chin-Ups"),
    "Chair Jump" to legsAndCalves.getValue("Chair Salutations"),
    "Chin Pull" to back.getValue("Chin-Ups"),
    "Plyo Lunge Press" to legsAndCalves.getValue("Lunge Kickback Curl Press"),
    "V Pull-Up" to back.getValue("Closed Grip Overhand Pull-Ups"),
    "Surfer Spin" to legsAndCalves.getValue("Super Skaters"),
    "Kippy Cross Fugly Pull" to back.getValue("Max Rep Pull-Ups"),
    "Jack-in-the-Box Knee Tuck" to legsAndCalves.getValue("Deadlift Squats"),
)

/** X2 Chest + Shoulders + Tris drawn from the nearest figures that already exist, until each has its own. */
private val x2ChestShouldersTris get() = mapOf(
    "Chattarocker Push-Up" to chest.getValue("Standard Push-Ups"),
    "Strip Press 1" to shoulders.getValue("Alternating Shoulder Presses"),
    "Strip Press 2" to shoulders.getValue("Alternating Shoulder Presses"),
    "Strip Press 3" to shoulders.getValue("Alternating Shoulder Presses"),
    "Tricep Extension on Stability Ball" to triceps.getValue("Lying Tricep Extensions"),
    "3-Ball Extravaganza" to chest.getValue("Decline Push-Ups"),
    "Callahan Press, Left Leg" to shoulders.getValue("Alternating Shoulder Presses"),
    "Callahan Press, Right Leg" to shoulders.getValue("Alternating Shoulder Presses"),
    "Iron Man Kickback" to triceps.getValue("Two-Arm Tricep Kickbacks"),
    "Push-Up Side Arm Balance" to chest.getValue("One-Arm Balance Push-Ups"),
    "X2 Circle Fly" to shoulders.getValue("Two-Angle Shoulder Flys"),
    "3-Ball Dip" to triceps.getValue("Chair Dips"),
)

/** X2 Balance + Power drawn from the nearest figures that already exist, until each has its own. */
private val x2BalancePower get() = (chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core + x2Core + x2TotalBody).let { known ->
    mapOf(
        "Sphinx to Plank Plyo Bounce" to known.getValue("Sphinx Push-Ups"),
        "1-Leg Plyo Squat Reach" to known.getValue("Super Skaters"),
        "Russian Twist" to known.getValue("Mason Twist"),
        "Sphinx to Plank Roll Up" to known.getValue("Sphinx Push-Ups"),
        "4-Direction 1-Leg Squat Hop" to known.getValue("Low Lateral Skaters"),
        "Forearm Alt Side Plank" to known.getValue("Half Angel"),
        "Decline Sphinx Plank Press" to known.getValue("Sphinx Push-Ups"),
        "Weighted Katherine" to known.getValue("Balanced Lunges"),
        "Plank X Crunch" to known.getValue("Sphinx Plank Crunch"),
        "Renegade Row Half Lolasana" to known.getValue("Lawnmowers"),
        "Glute Bridge Roll Out" to known.getValue("Hip Rock 'n Raise"),
        "Over/Under Boat" to known.getValue("Roller Boat"),
        "Warrior Row Press" to known.getValue("Warrior 3 Curl"),
        "Split Lunge" to known.getValue("Step Back Lunges"),
        "Crawly Crab Press" to known.getValue("Lying Tricep Extensions"),
        "Lateral Plyo Push-Up" to known.getValue("Side-to-Side Push-Ups"),
        "Lunge Kneel Knee Raise" to known.getValue("Lunge & Reach"),
        "X Plank Spider Twist" to known.getValue("Slo-Mo Balance Climber"),
        "Dumbbell Row to Side Plank" to known.getValue("Reverse Grip Bent-Over Rows"),
        "Dumbbell Super Burpee" to known.getValue("Mule Kick Burpee"),
        "Plank Ball Crunch" to known.getValue("Leg Climbs"),
    )
}

/** X2 Chest + Back + Balance drawn from the nearest figures that already exist, until each has its own. */
private val x2ChestBackBalance get() = (chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core + x2Core + x2TotalBody).let { known ->
    val wide = known.getValue("Wide Front Pull-Ups")
    val chin = known.getValue("Chin-Ups")
    mapOf(
        "Pull-Up X" to wide,
        "Plyo Stability Ball Push-Up" to known.getValue("Clap or Plyo Push-Ups"),
        "Core Crunch Chin-Up" to chin,
        "Push-Up Side Arm Balance" to known.getValue("One-Arm Balance Push-Ups"),
        "Lever" to chin,
        "4-Ball Push-Up" to known.getValue("Decline Push-Ups"),
        "Chin Pull, Chin-Up" to chin,
        "Chin Pull, Pull-Up" to wide,
        "The Impossible/Possible" to known.getValue("Decline Push-Ups"),
        "\"L\" Pull-Up" to known.getValue("Closed Grip Overhand Pull-Ups"),
        "3-Ball Plyo Push-Up" to known.getValue("Clap or Plyo Push-Ups"),
        "Vaulter Pull-Up" to wide,
        "Elevated Stability Ball Push-Up" to known.getValue("Decline Push-Ups"),
        "In & Out Pull-Up" to wide,
        "Swimmer's Push-Up" to known.getValue("Standard Push-Ups"),
        "4-Grip Pull-Up, Wide Hand Grip" to wide,
        "4-Grip Pull-Up, Palm to Palm Grip" to known.getValue("Closed Grip Overhand Pull-Ups"),
        "4-Grip Pull-Up, Overhand Close Pull-Up" to known.getValue("Closed Grip Overhand Pull-Ups"),
        "4-Grip Pull-Up, Chin-Up" to chin,
        "Double Wide Push-Up" to known.getValue("Wide Fly Push-Ups"),
        "Double Wide Pull-Up" to wide,
        "Chattarocker" to known.getValue("Standard Push-Ups"),
        "Towel Pull-Up" to known.getValue("Towel Pull-Ups"),
        "Med Ball Plyo Push-Up" to known.getValue("Clap or Plyo Push-Ups"),
    )
}

private val x3 get() = (chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core + x2Core + x2TotalBody).let { known ->
    // Only for the exercises some session has: P90X3's own are kept out of the app until 3.0.
    X3_PROXY.filterKeys { it in x3Used }.mapValues { known.getValue(it.value) }
}

/** X2 Ab Ripper drawn from the nearest figures of the first one, until each has its own. */
private val x2AbRipper get() = (abs + back).let { known ->
    mapOf(
        "Scissor Twist" to known.getValue("Fifer Scissors"),
        "Row Your Boat" to known.getValue("In & Outs"),
        "Superman Banana X" to known.getValue("Superman"),
        "Oblique Roll Crunch" to known.getValue("Oblique V-Ups"),
        "Roll V Hold" to known.getValue("V-Up / Roll-Up"),
        "Abrinome" to known.getValue("Fifer Scissors"),
        "Gate Bridge Lift" to known.getValue("Pulse Ups"),
        "Phelon Twist" to known.getValue("Mason Twist"),
        "Scissor Clapper" to known.getValue("Fifer Scissors"),
        "Tornado" to known.getValue("Bicycles"),
        "Balance Bike Crunch" to known.getValue("Bicycles"),
    )
}

/** X2 V Sculpt drawn from the nearest figures that already exist, until each has its own. */
private val x2VSculpt get() = (chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core + x2Core + x2TotalBody).let { known ->
    val wide = known.getValue("Wide Front Pull-Ups")
    val chin = known.getValue("Chin-Ups")
    val curl = known.getValue("Standing Bicep Curls")
    mapOf(
        "Around the World Pull-Up" to wide,
        "Alt Hammer Curl" to known.getValue("Hammer Curls"),
        "Med Ball Renegade Row" to known.getValue("Lawnmowers"),
        "Band Bicep Curl" to curl,
        "Pull-Up X" to wide,
        "Med Ball Renegade Curl" to known.getValue("Lawnmowers"),
        "Wide Leg Row Twist" to known.getValue("Reverse Grip Bent-Over Rows"),
        "Balance Dumbbell Curl" to curl,
        "Switch Grip Pull-Up" to known.getValue("Switch Grip Pull-Ups"),
        "Roman Band Curl" to curl,
        "21 Pull-Up, 7 Low" to wide,
        "21 Pull-Up, 7 High" to wide,
        "21 Pull-Up, 7 Full-Range" to wide,
        "Entman's Chin-Up" to chin,
        "Ball Preacher" to known.getValue("One-Arm Concentration Curls"),
        "Stability Ball Lawnmower" to known.getValue("Lawnmowers"),
        "Renegade Roman Curl" to known.getValue("Lawnmowers"),
        "Zip Kip Pull-Up" to known.getValue("Max Rep Pull-Ups"),
        "High-Rep Balance Curl" to curl,
        "Straight Arm Pullover" to known.getValue("Floor Flys"),
        "Renegade Hammer Curl" to known.getValue("Lawnmowers"),
        "Zip Kip Chin-Up" to chin,
        "Close Body Curl" to curl,
        "Cross Fugly Pull-Up" to known.getValue("Max Rep Pull-Ups"),
    )
}
