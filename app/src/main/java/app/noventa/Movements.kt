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

/** A push-up seen from the head end, where what the hands do sideways shows. */
private fun facing(x: Number, y: Number, left: Number, right: Number, word: String? = null): Pose {
    val across = x.toFloat()
    // Stretched away from us, so no more than a stub hidden behind the trunk.
    val feet = Pair(at(across - 3, y.toFloat() - 3), at(across + 3, y.toFloat() - 3))
    return Pose(
        at(x, y), at(x, y.toFloat() - 6), at(left, 88), feet.first, at(right, 88), feet.second,
        knee = feet.first, knee2 = feet.second, head = at(x, y.toFloat() + 3), label = word,
    )
}

private fun fromHead(muscles: Set<Muscle>, vararg poses: Pose, pace: Int = 900, tag: String? = null, hands: Hands? = null) =
    Figure(
        poses.toList(), muscles, setOf(Prop.FLOOR), front = true, bend = 1, bend2 = -1, knee = 1, knee2 = -1,
        floor = 90f, pace = pace, tag = tag, hands = hands,
    )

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

private fun pullUp(x: Number, tag: String, hands: Float, rest: Number = 37) = pullUps(hang(x, rest), hang(x, 23), tag = tag, hands = hands)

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

private fun inAndOut(hammer: Boolean) = standingFront(
    BICEPS,
    frontCurl(8f, 62f, "IN", hammer), frontCurl(8f, 36f, "IN", hammer), frontCurl(8f, 62f, "OUT", hammer),
    frontCurl(17f, 60f, "OUT", hammer), frontCurl(23f, 40f, "OUT", hammer), frontCurl(17f, 60f, "IN", hammer),
    pace = 850,
)

/** Sitting on the edge of a chair, the working elbow against the thigh. */
private val seated = pose(at(53, 45), at(40, 66), at(60, 80), at(62, 96))
private fun concentration(angle: Number) = seated.side(75, angle, 55, 40)

/** Sat low on the heels with the elbows inside the knees. */
private val crouch = pose(at(52, 50), at(40, 75), at(64, 70), at(52, 96))

// --- Shoulders ---

private val SHOULDERS = setOf(Muscle.SHOULDERS)
private val PRESS = setOf(Muscle.SHOULDERS, Muscle.TRICEPS)
private val arms = upright.both(100, 92)

/** Arms raised out to the sides, straight or with the elbow bent. */
private val wide = upright.both(182, 180)
private val wideBent = upright.both(182, -95)

/** Arms raised in front of the body, which from the front looks short. */
private fun ahead(y: Number, word: String? = null) = upright.copy(
    hand = at(43, y), hand2 = at(57, y), elbow = at(40, 39), elbow2 = at(60, 39), label = word,
)

// --- Triceps ---

private val TRICEPS = setOf(Muscle.TRICEPS)
private val lying = pose(at(30, 80), at(56, 80), at(58, 80), at(91, 82))

// --- Legs ---

private val LEGS = setOf(Muscle.LEGS)
private val squat = pose(at(55, 52), at(40, 73), at(76, 56), at(50, 96))
private val chairPose = pose(at(54, 52), at(40, 73), at(70, 30), at(50, 96)).side(-58, -58)

/** A lunge seen from the side: [first] puts the near leg in front. */
private fun lunge(first: Boolean = true, drop: Float = 0f, word: String? = null): Pose {
    val ahead = at(68, 96)
    val behind = at(26, 95)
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

private fun legs(vararg poses: Pose, props: Set<Prop> = setOf(Prop.FLOOR), pace: Int = 1100, tag: String? = null) =
    fromSide(LEGS, *poses, props = props, pace = pace, tag = tag)

/** Down on one leg with the other swept behind it and the arms swinging the same way. */
private fun skate(side: Int): Pose {
    val bearing = at(50 + side * 17, 96)
    val swept = at(50 - side * 2 + side * 22, 87)
    val pose = if (side < 0) legsFront(-12, 10, bearing, swept) else legsFront(12, 10, swept, bearing)
    return pose.arm(0, true, if (side < 0) 110 else 30, if (side < 0) 100 else 10)
        .arm(1, true, if (side < 0) 150 else 70, if (side < 0) 170 else 80)
}

private fun calfRaise(toes: Int, tag: String) = standingFront(
    setOf(Muscle.CALVES),
    upright, upright.copy(shoulder = at(50, 29), hip = at(50, 55), hand = at(39, 56), hand2 = at(61, 56), foot = at(44, 92), foot2 = at(56, 92)),
    pace = 800, tag = tag, toes = toes,
)

// --- Abs ---

private val ABS = setOf(Muscle.ABS)
private val vee = pose(at(28, 58), at(45, 76), at(26, 80), at(79, 68))
private fun pedal(near: Offset, far: Offset) = vee.copy(foot = near, foot2 = far)
private val pedals = listOf(
    pedal(at(79, 68), at(58, 70)), pedal(at(70, 58), at(70, 79)),
    pedal(at(58, 70), at(79, 68)), pedal(at(70, 79), at(70, 58)),
)

private val flat = lying.side(0, 0)

// --- All of them, by the name of the exercise ---

internal val FIGURES: Map<String, Figure> by lazy { chest + back + shoulders + triceps + biceps + legsAndCalves + abs + core }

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
    "Dive-Bomber Push-Ups" to prone(
        PUSH,
        pose(at(40, 70), at(58, 52), at(24, 84), at(77, 84)),
        pose(at(30, 78), at(54, 73), at(27, 84), at(87, 83)),
        pose(at(38, 58), at(54, 78), at(33, 84), at(86, 83)),
        pose(at(30, 78), at(54, 73), at(27, 84), at(87, 83)),
        pace = 900, tag = "DIVE",
    ),
    "Slow-Motion 3-in-1 Push-Ups" to pushUp(1f, "SLOW", pace = 2600),
    "Two-Twitch Speed Push-Ups" to pushUp(1f, "4 FAST · 3 SLOW", pace = 500),
    "Side-to-Side Push-Ups" to fromHead(
        PUSH,
        facing(50, 64, 24, 76), facing(38, 76, 24, 76), facing(50, 64, 24, 76), facing(62, 76, 24, 76),
        tag = "SIDE TO SIDE", hands = Hands(1.5f),
    ),
    "Plange Push-Ups" to prone(
        PUSH,
        pose(at(34, 60), at(58, 70), at(45, 84), at(89, 82)),
        pose(at(30, 75), at(55.6, 77.5), at(45, 84), at(89, 82)),
        tag = "HANDS BACK", hands = Hands(1f),
    ),
    "Floor Flys" to fromHead(
        PUSH,
        facing(50, 66, 38, 62), facing(50, 79, 22, 78), pace = 1300, tag = "SLIDE", hands = Hands(1.7f),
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
        pose(at(32, 60), at(56, 69), at(24, 84), at(88, 82)).copy(elbow = at(29, 74)),
        pose(at(36, 71), at(61, 75), at(21, 84), at(89, 82)).copy(elbow = at(35, 84)),
        tag = "FOREARMS",
    ),
    "Prison Cell Push-Ups" to prone(
        PUSH + Muscle.LEGS,
        pose(at(50, 22), at(50, 48), at(52, 49), at(51, 84)),
        pose(at(42, 66), at(62, 72), at(36, 84), at(72, 82)),
        top, low, top.copy(foot = at(45, 80)), top, low, top.copy(foot2 = at(45, 80)),
        pose(at(42, 66), at(62, 72), at(36, 84), at(72, 82)),
        pace = 650,
    ),
    "Walking Push-Ups" to fromHead(
        PUSH,
        facing(44, 64, 22, 66), facing(44, 77, 22, 66), facing(50, 64, 34, 66), facing(56, 64, 34, 78),
        facing(56, 77, 34, 78), facing(50, 64, 34, 66), tag = "WALK", hands = Hands(1f, staggered = true),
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
        lying.side(115, -60, -70, -40), lying.side(-70, -40, 115, -60), pace = 600, tag = "PUNCH ACROSS",
        props = WEIGHTS,
    ),
)

private val back get() = mapOf(
    "Wide Front Pull-Ups" to pullUp(28, "WIDE · OVERHAND", 1.7f),
    "Reverse Grip Chin-Ups" to pullUp(39, "UNDERHAND", 0.9f),
    "Closed Grip Overhand Pull-Ups" to pullUp(45, "CLOSE · OVERHAND", 0.35f),
    "Switch Grip Pull-Ups" to pullUps(
        hang(35, 37).say("OVERHAND"), hang(35, 23).say("OVERHAND"), hang(35, 37).say("UNDERHAND"),
        hang(35, 23).say("UNDERHAND"), tag = "SWITCH", hands = 1f,
    ),
    "Corn Cob Pull-Ups" to pullUps(
        hang(33, 37), hang(33, 24), hang(33, 24, -9), hang(33, 24, 9), hang(33, 24),
        tag = "SIDE TO SIDE", hands = 1.2f, pace = 700,
    ),
    "Towel Pull-Ups" to pullUps(hang(38, 37), hang(38, 23), tag = "TOWELS", hands = 1f, towels = true),
    "Chin-Ups" to pullUp(41, "UNDERHAND", 0.7f),
    "Max Rep Pull-Ups" to pullUps(hang(30, 37), hang(30, 23), tag = "MAX REPS", hands = 1.5f, pace = 700),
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
        pose(at(34, 81), at(60, 82), at(8, 82), at(92, 82)),
        pose(at(35, 70), at(60, 82), at(10, 60), at(93.5, 70)),
        pose(at(35, 70), at(60, 82), at(10, 60), at(93.5, 70)),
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
        arms.say("SIDE"), wide.say("SIDE"), arms.say("FRONT"), ahead(33, "FRONT"), pace = 900,
    ),
    "In & Out Shoulder Flys" to standingFront(
        SHOULDERS,
        upright.both(100, 0).say("OUT"), wideBent.say("OUT"), upright.both(100, 0).say("IN"), ahead(36, "IN"), pace = 900,
    ),
    "In & Out Straight-Arm Shoulder Flys" to standingFront(
        SHOULDERS,
        arms.say("OUT"), wide.say("OUT"), arms.say("IN"), ahead(31, "IN"), pace = 900, tag = "STRAIGHT ARMS",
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
        arms.say("FLY"), wide.say("ROW"), upright.both(140, -60).say("PRESS"), upright.both(-112, -82).say("FLY"),
        upright.both(140, -60).say("FLY"), pace = 900,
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
    "Side Tri-Rises" to onFloor(
        TRICEPS,
        pose(at(34, 80), at(59, 83), at(36, 85), at(91, 83), at(46, 80)),
        pose(at(34, 66), at(59, 78), at(36, 85), at(91, 83), at(46, 68)),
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
    "Throw the Bomb" to standingFront(
        TRICEPS,
        upright.copy(hand = at(45, 27), hand2 = at(55, 27), elbow = at(36, 22), elbow2 = at(64, 22)),
        upright.copy(shoulder = at(46, 34), hand = at(24, 8), hand2 = at(34, 8), elbow = at(31, 19), elbow2 = at(48, 16)),
        upright.copy(hand = at(45, 27), hand2 = at(55, 27), elbow = at(36, 22), elbow2 = at(64, 22)),
        upright.copy(shoulder = at(54, 34), hand = at(66, 8), hand2 = at(76, 8), elbow = at(52, 16), elbow2 = at(69, 19)),
        tag = "TWIST", pace = 800,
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
    "Full Supination Concentration Curls" to fromSide(
        BICEPS,
        concentration(80).hammer(), concentration(-55), tag = "TURN THE PALM UP",
        props = setOf(Prop.FLOOR, Prop.SEAT, Prop.ONE_DUMBBELL), pace = 1400,
    ),
    "One-Arm Concentration Curls" to fromSide(
        BICEPS,
        concentration(80), concentration(-55), tag = "ONE ARM", props = setOf(Prop.FLOOR, Prop.SEAT, Prop.ONE_DUMBBELL),
    ),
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
    "Twenty-Ones" to curls(
        curlDown.say("LOW 7"), curlHalf.say("LOW 7"), curlDown.say("HIGH 7"), curlHalf.say("HIGH 7"),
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
        pose(at(46, 36), at(46, 62), at(48, 63), at(62, 96), foot2 = at(20, 63)),
        pose(at(46, 49), at(46, 75), at(48, 76), at(62, 96), foot2 = at(20, 63)),
        props = setOf(Prop.FLOOR, Prop.CHAIR), tag = "BACK FOOT UP",
    ),
    "Calf-Raise Squats" to legs(
        stand, squat, stand, stand.copy(shoulder = at(47, 29), hip = at(47, 55), hand = at(49, 56), foot = at(48, 92)),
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
    "Three-Way Lunges" to fromSide(
        LEGS,
        stand, lunge(word = "FRONT"), stand,
        legsFront(-14, 12, at(24, 96), at(66, 96)).copy(front = true, label = "SIDE"),
        stand, lunge(first = false, word = "BACK"), props = setOf(Prop.FLOOR),
    ),
    "Sneaky Lunges" to legs(
        lunge().side(-75, -75), lunge(drop = 14f).side(-75, -75), lunge(first = false).side(-75, -75),
        lunge(first = false, drop = 14f).side(-75, -75), tag = "SLOW AND QUIET", pace = 1400,
    ),
    "Chair Salutations" to legs(chairPose, chairPose.copy(hip = at(40, 74)), tag = "HOLD", pace = 1500),
    "Toe-Roll Iso Lunges" to legs(
        lunge(), lunge().copy(shoulder = at(55, 46), hip = at(55, 72), hand = at(57, 73), foot2 = at(30, 91)),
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
        legsFront(-14, 16, at(32, 96), at(30, 92)), legsFront(0, 14, at(40, 96), at(60, 96)),
        legsFront(14, 16, at(70, 92), at(68, 96)), legsFront(0, 14, at(40, 96), at(60, 96)),
        props = setOf(Prop.FLOOR), pace = 650, tag = "LOW",
    ),
    "Lunge & Reach" to fromSide(
        LEGS + Muscle.SHOULDERS,
        stand, lunge().side(0, -5), stand, lunge(first = false).side(0, -5), props = WEIGHTS, tag = "REACH",
    ),
    "Lunge Kickback Curl Press" to fromSide(
        setOf(Muscle.LEGS, Muscle.BICEPS, Muscle.TRICEPS),
        lunge(word = "KICKBACK").side(170, 100), lunge(word = "KICKBACK").side(170, 170),
        lunge(word = "CURL").side(92, 80), lunge(word = "CURL").side(92, -60),
        lunge(word = "PRESS").side(-80, -85), stand.say("LUNGE"), props = WEIGHTS, pace = 800,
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
    "In & Outs" to onFloor(ABS, vee, vee.copy(shoulder = at(32, 53), foot = at(58, 70))),
    "Bicycles" to onFloor(ABS, *pedals.toTypedArray(), pace = 450, tag = "FORWARD"),
    "Reverse Bicycles" to onFloor(ABS, *pedals.reversed().toTypedArray(), pace = 450, tag = "BACKWARDS"),
    "Crunchy Frog" to onFloor(
        ABS,
        vee.side(195, 185), vee.copy(shoulder = at(34, 53), foot = at(58, 70)).side(25, 5), tag = "HUG THE KNEES",
    ),
    "Wide Leg Sit-Ups" to Figure(
        listOf(situp(72), situp(54)), ABS, setOf(Prop.FLOOR), front = true, bend = -1, bend2 = 1, floor = 95f,
        pace = 1100, tag = "LEGS WIDE",
    ),
    "Fifer Scissors" to onFloor(
        ABS,
        flat.copy(foot = at(57, 45), foot2 = at(91, 76)), flat.copy(foot = at(91, 76), foot2 = at(57, 45)),
        tag = "SWITCH", pace = 900,
    ),
    "Hip Rock 'n Raise" to onFloor(
        ABS,
        flat.copy(foot = at(68, 70)), flat.copy(shoulder = at(31, 80), hip = at(52, 70), foot = at(50, 38)),
        tag = "KNEES OUT",
    ),
    "Pulse Ups" to onFloor(
        ABS,
        flat.copy(foot = at(58, 45)), flat.copy(hip = at(54, 71), foot = at(54, 36)), tag = "HEELS UP", pace = 700,
    ),
    "V-Up / Roll-Up" to onFloor(
        ABS,
        flat.say("V-UP"),
        pose(at(40, 61), at(55, 82), at(64, 55), at(80, 57)).say("V-UP"),
        flat.say("ROLL-UP"),
        pose(at(48, 58), at(56, 82), at(74, 70), at(91, 82)).say("ROLL-UP"),
    ),
    "Oblique V-Ups" to onFloor(
        ABS,
        flat.copy(hand = at(21, 78), elbow = at(20, 66)),
        pose(at(35, 65), at(56, 81), at(26, 61), at(84, 58)).copy(elbow = at(25, 51)),
        tag = "ON YOUR SIDE",
    ),
    "Leg Climbs" to onFloor(
        ABS,
        flat.copy(foot = at(58, 45), foot2 = at(91, 82), hand = at(55, 70)),
        pose(at(36, 68), at(56, 80), at(56, 50), at(58, 45), foot2 = at(91, 82)),
        tag = "CLIMB",
    ),
    "Mason Twist" to Figure(
        listOf(twist(24), twist(50), twist(76), twist(50)), ABS, setOf(Prop.FLOOR),
        front = true, bend = -1, bend2 = 1, floor = 92f, pace = 600, tag = "TWIST",
    ),
)

private fun situp(y: Number): Pose {
    val height = y.toFloat()
    return pose(at(50, height), at(50, 83), at(40, height - 27), at(16, 91), at(56, height - 12), at(84, 91))
        .copy(knee = at(33, 86), knee2 = at(67, 86), elbow2 = at(69, height - 6))
}

private fun twist(x: Number) = pose(at(50, 58), at(50, 82), at(x.toFloat() - 4, 74), at(43, 76), at(x.toFloat() + 4, 74), at(57, 76))
    .copy(knee = at(35, 72), knee2 = at(65, 72))

private val core get() = mapOf(
    "Banana Rolls" to onFloor(
        ABS,
        pose(at(34, 75), at(55, 83), at(8, 68), at(89, 72)).say("BACK"),
        pose(at(34, 75), at(55, 83), at(8, 68), at(89, 72)).say("BACK"),
        pose(at(34, 80), at(56, 82), at(7, 79), at(91, 80)).say("SIDE"),
        pose(at(34, 80), at(56, 82), at(7, 79), at(91, 80)).say("SIDE"),
    ),
    "Bow to Boat" to onFloor(
        setOf(Muscle.ABS, Muscle.BACK),
        pose(at(34, 66), at(55, 83), at(58, 58), at(58, 58)).copy(knee = at(72, 79), label = "BOW"),
        pose(at(34, 66), at(55, 83), at(58, 58), at(58, 58)).copy(knee = at(72, 79), label = "BOW"),
        vee.copy(foot = at(76, 56), hand = at(56, 62)).say("BOAT"),
        vee.copy(foot = at(76, 56), hand = at(56, 62)).say("BOAT"),
        pace = 900,
    ),
    "Side Hip Raise" to onFloor(
        ABS,
        pose(at(32, 68), at(56, 83), at(46, 85), at(90, 83), at(32, 44)).copy(elbow = at(32, 82)),
        pose(at(32, 68), at(56, 70), at(46, 85), at(90, 83), at(32, 44)).copy(elbow = at(32, 82)),
        tag = "ON YOUR SIDE",
    ),
    "Superman Banana" to prone(
        setOf(Muscle.BACK, Muscle.ABS),
        pose(at(35, 70), at(60, 83), at(10, 60), at(93.5, 70)).say("SUPERMAN"),
        pose(at(35, 70), at(60, 83), at(10, 60), at(93.5, 70)).say("SUPERMAN"),
        pose(at(34, 74), at(55, 83), at(8, 66), at(89, 72)).say("BANANA"),
        pose(at(34, 74), at(55, 83), at(8, 66), at(89, 72)).say("BANANA"),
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

/** Standing with the hands behind the head, lifting one knee to the opposite elbow: -1, 0 or 1. */
private fun engine(side: Int): Pose {
    val pose = upright.copy(hand = at(45, 24), hand2 = at(55, 24), elbow = at(31, 30), elbow2 = at(69, 30))
    return when (side) {
        -1 -> pose.copy(shoulder = at(48, 39), knee = at(48, 62), foot = at(46, 78), elbow2 = at(52, 52), hand2 = at(52, 34), hand = at(44, 30))
        1 -> pose.copy(shoulder = at(52, 39), knee2 = at(52, 62), foot2 = at(54, 78), elbow = at(48, 52), hand = at(48, 34), hand2 = at(56, 30))
        else -> pose.copy(knee = at(44, 78), knee2 = at(56, 78))
    }
}
