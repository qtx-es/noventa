package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The movements in three dimensions, in metres: y is up and the figure looks
 * towards z, lying or standing. Each one gives where the joints are at any
 * moment; the capsules built from them are drawn by Figure3D.kt.
 */

internal class V(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V) = V(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V) = V(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Float) = V(x * k, y * k, z * k)
    operator fun unaryMinus() = this * -1f
    fun dot(o: V) = x * o.x + y * o.y + z * o.z
    fun cross(o: V) = V(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun length() = sqrt(dot(this))
    fun unit() = this * (1f / length().coerceAtLeast(0.0001f))
    /** What is left of this once its share along [axis] is taken out. */
    fun across(axis: V) = (this - axis * dot(axis)).unit()
}

internal fun mix(a: V, b: V, t: Float) = a + (b - a) * t
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

internal const val MAX_PARTS = 52
internal const val MAX_MARKS = 16

/**
 * Capsules that narrow from one end to the other, and marks: regions that are
 * painted on whatever part of their group lies inside them, as muscles are.
 */
internal class Parts {
    val a = FloatArray(MAX_PARTS * 4)
    val b = FloatArray(MAX_PARTS * 4)
    val paint = FloatArray(MAX_PARTS * 4)
    var count = 0
    val markA = FloatArray(MAX_MARKS * 4)
    val markB = FloatArray(MAX_MARKS * 4)
    var marks = 0

    fun add(from: V, to: V, wide: Float, narrow: Float, color: Color, group: Int = 0) {
        put(a, count, from, wide)
        put(b, count, to, narrow)
        paint[count * 4] = color.red
        paint[count * 4 + 1] = color.green
        paint[count * 4 + 2] = color.blue
        paint[count * 4 + 3] = group.toFloat()
        count++
    }

    fun mark(from: V, to: V, wide: Float, narrow: Float, group: Int) {
        put(markA, marks, from, wide)
        put(markB, marks, to, narrow)
        // The second radius goes with the group: whole part the group, decimals the radius.
        markB[marks * 4 + 3] = group + narrow
        marks++
    }

    private fun put(into: FloatArray, at: Int, point: V, w: Float) {
        into[at * 4] = point.x
        into[at * 4 + 1] = point.y
        into[at * 4 + 2] = point.z
        into[at * 4 + 3] = w
    }
}

// One tone for each side, so left and right can be told apart from any angle.
private val ONE = Color(0xFFD6D8DE)
private val OTHER = Color(0xFF3A3D45)
private val BODY = Color(0xFF8E9199)
private val HAIR = Color(0xFF565A66)
internal val STEEL = Color(0xFFB9C0CC)
internal val IRON = Color(0xFF6B7488)

private const val TRUNK = 1
private const val ARM_GROUP = 2 // and 3
/** A part of this group is a flat disc, as thick as it is long, rather than a capsule. */
private const val DISC = 4
/** A box: the middle of it in a, and half of each of its sides in b. */
internal const val SLAB = 7

/** A solid block, drawn as an opaque box: [add]'s two points are its centre and half sizes. */
internal const val SOLID = 8
private const val LEG_GROUP = 5 // and 6

internal const val BONE = 0.31f
internal const val THIGH = 0.42f
internal const val SHIN = 0.40f
internal const val TORSO = 0.5f

internal enum class Grip { FLOOR, OVER, UNDER, DUMBBELL, FIST }

internal class Arm(
    val hand: V,
    /** The way the elbow sticks out. */
    val pole: V,
    val grip: Grip,
    /** Where the fingers point on the floor, or the line of a dumbbell. */
    val line: V = V(0f, 0f, 1f),
)

internal class Leg(val ankle: V, val pole: V, val toe: V)

/** Where a whole body is: the trunk by its two ends and the way the chest looks. */
internal class Body(
    val neck: V,
    val hip: V,
    val front: V,
    val head: V,
    val arms: (side: Float, shoulder: V) -> Arm,
    val legs: (side: Float, joint: V) -> Leg,
    /** The line of the hips, when the trunk is turned away from them. */
    val hips: V? = null,
    /** A side that only rests, and so has no muscle lit. */
    val resting: Float? = null,
)

/** The middle joint and the end of a limb that reaches from [root] towards [target]. */
private fun reach(root: V, target: V, upper: Float, lower: Float, pole: V): Pair<V, V> {
    val way = target - root
    val distance = way.length().coerceIn(0.05f, upper + lower - 0.001f)
    val along = way.unit()
    val first = (upper * upper - lower * lower + distance * distance) / (2 * distance)
    val out = sqrt((upper * upper - first * first).coerceAtLeast(0f))
    return root + along * first + pole.across(along) * out to root + along * distance
}

private fun build(body: Body, muscles: Set<Muscle>): Parts {
    val parts = Parts()
    val up = (body.neck - body.hip).unit()
    val front = body.front.across(up)
    val right = up.cross(front)
    val down = -up

    listOf(-1f, 1f).forEachIndexed { i, side ->
        val skin = if (side < 0) ONE else OTHER
        val out = right * side
        val group = ARM_GROUP + i
        val shoulder = body.neck + out * 0.2f + down * 0.03f
        val arm = body.arms(side, shoulder)
        val (elbow, hand) = reach(shoulder, arm.hand, BONE, BONE, arm.pole)
        parts.add(shoulder, elbow, 0.072f, 0.052f, skin, group)
        parts.add(elbow, hand, 0.052f, 0.038f, skin)
        parts.add(body.neck + out * 0.1f, shoulder, 0.07f, 0.08f, skin, group)
        hand(parts, hand, arm, out, skin)

        val behind = arm.pole.across((elbow - shoulder).unit())
        val lit = lit(body, side, muscles)
        if (Muscle.TRICEPS in lit) {
            parts.mark(mix(shoulder, elbow, 0.3f) + behind * 0.06f, mix(shoulder, elbow, 0.85f) + behind * 0.05f, 0.062f, 0.05f, group)
        }
        if (Muscle.BICEPS in lit) {
            parts.mark(mix(shoulder, elbow, 0.35f) - behind * 0.065f, mix(shoulder, elbow, 0.8f) - behind * 0.055f, 0.062f, 0.052f, group)
        }
        if (Muscle.SHOULDERS in muscles) parts.mark(shoulder + out * 0.02f, shoulder + out * 0.02f, 0.098f, 0.098f, group)
        if (Muscle.CHEST in muscles) {
            parts.mark(
                body.neck + out * 0.04f + down * 0.13f + front * 0.13f,
                body.neck + out * 0.14f + down * 0.1f + front * 0.11f,
                0.082f, 0.075f, TRUNK,
            )
        }
        if (Muscle.BACK in muscles) {
            parts.mark(
                body.neck + out * 0.15f + down * 0.13f - front * 0.11f,
                body.neck + out * 0.05f + down * 0.36f - front * 0.12f,
                0.088f, 0.05f, TRUNK,
            )
        }

        if (Muscle.ABS in muscles) {
            parts.mark(
                body.neck + out * 0.06f + down * 0.22f + front * 0.115f,
                body.neck + out * 0.045f + down * 0.47f + front * 0.095f,
                0.078f, 0.07f, TRUNK,
            )
        }

        val joint = body.hip + (body.hips ?: right) * (side * 0.1f)
        val leg = body.legs(side, joint)
        val (knee, ankle) = reach(joint, leg.ankle, THIGH, SHIN, leg.pole)
        parts.add(joint, knee, 0.092f, 0.062f, skin, LEG_GROUP + i)
        parts.add(knee, ankle, 0.062f, 0.044f, skin, LEG_GROUP + i)
        // The way the knee points: the front of the thigh, with the calf behind the shin.
        val kneeway = leg.pole.across((ankle - joint).unit())
        if (Muscle.LEGS in lit(body, side, muscles)) {
            val thigh = (knee - joint).unit()
            val before = kneeway.across(thigh)
            parts.mark(mix(joint, knee, 0.3f) + before * 0.07f, mix(joint, knee, 0.82f) + before * 0.055f, 0.066f, 0.05f, LEG_GROUP + i)
        }
        if (Muscle.CALVES in muscles) {
            val calf = -kneeway.across((ankle - knee).unit())
            parts.mark(mix(knee, ankle, 0.15f) + calf * 0.055f, mix(knee, ankle, 0.55f) + calf * 0.045f, 0.055f, 0.035f, LEG_GROUP + i)
        }
        parts.add(ankle, ankle + leg.toe, 0.048f, 0.036f, skin)
    }

    // Trunk: two columns side by side make it wider than it is deep.
    listOf(-1f, 1f).forEach {
        parts.add(body.neck + right * (it * 0.075f) + down * 0.09f, body.hip + right * (it * 0.045f), 0.12f, 0.1f, BODY, TRUNK)
    }
    parts.add(body.neck, body.head, 0.05f, 0.05f, BODY)
    val crown = (body.head - body.neck).unit()
    parts.add(body.head, body.head + crown * 0.025f, 0.11f, 0.11f, BODY)
    // Hair at the back, to tell which way it faces.
    val back = (-front).across(crown)
    parts.add(body.head + crown * 0.035f + back * 0.025f, body.head + crown * 0.01f + back * 0.035f, 0.111f, 0.103f, HAIR)
    return parts
}

private fun lit(body: Body, side: Float, muscles: Set<Muscle>) = if (side == body.resting) emptySet() else muscles

private fun hand(parts: Parts, at: V, arm: Arm, out: V, skin: Color) {
    when (arm.grip) {
        // Flat on the floor: the palm, the fingers and the thumb on the inner side.
        Grip.FLOOR -> {
            val along = arm.line.unit()
            val inner = (-out).across(along)
            parts.add(at, at + along * 0.075f, 0.04f, 0.028f, skin)
            parts.add(at, at + along * 0.035f + inner * 0.065f, 0.025f, 0.018f, skin)
        }
        // Round the bar, with the thumb inwards when the palms look away and outwards when they look back.
        Grip.OVER, Grip.UNDER -> {
            val thumb = if (arm.grip == Grip.OVER) -1f else 1f
            val face = V(0f, 0f, if (arm.grip == Grip.OVER) -1f else 1f)
            parts.add(at, at, 0.05f, 0.05f, skin)
            parts.add(at + face * 0.035f, at + out * (thumb * 0.08f) + face * 0.025f + V(0f, -0.012f, 0f), 0.022f, 0.018f, skin)
        }
        Grip.FIST -> parts.add(at, at + arm.line.unit() * 0.035f, 0.045f, 0.035f, skin)
        Grip.DUMBBELL -> {
            val line = arm.line.unit()
            parts.add(at, at, 0.048f, 0.048f, skin)
            parts.add(at - line * 0.11f, at + line * 0.11f, 0.017f, 0.017f, STEEL)
            listOf(-1f, 1f).forEach { parts.add(at + line * (it * 0.075f), at + line * (it * 0.115f), 0.07f, 0.07f, IRON, DISC) }
        }
    }
}

/** A movement and how to look at it. */
internal class Scene(
    val muscles: Set<Muscle>,
    /** How long one repetition takes, in seconds. */
    val period: Float,
    /** What the camera looks at, how much higher than that it is, and how close. */
    val target: V,
    val height: Float,
    val zoom: Float,
    /** The side first seen, in radians: 0 is from in front, a quarter turn from the side. */
    val start: Float,
    /** How far it is seen from, to either side of [start], in radians; all the way round if null. */
    val swing: Float? = null,
    private val pose: (x: Float, parts: (Body) -> Parts) -> Parts,
) {
    /** The capsules [seconds] after starting. */
    fun at(seconds: Float) = pose((seconds / period).mod(1f)) { build(it, muscles) }
}

internal fun ease(v: Float) = v.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** From 0 to 1 and back, [x] of the way through a repetition, with a rest at each end. */
internal fun there(x: Float) = if (x < 0.5f) ease((x - 0.08f) / 0.34f) else 1f - ease((x - 0.56f) / 0.42f)

// --- Pull-ups ---

internal const val BAR = 2.3f
internal val PULL = setOf(Muscle.BACK, Muscle.BICEPS)

/** The hands [apart] from the middle; the elbows go [wide] to the sides and [forward]. */
internal fun pullUp(apart: Float, grip: Grip, wide: Float, forward: Float) = Scene(
    PULL, 3.2f, V(0f, 1.33f, 0f), 0.55f, 2.95f, 2.5f,
) { x, parts ->
    val rise = there(x)
    // Hanging, the arms are all but straight.
    val drop = sqrt((0.605f * 0.605f - (apart - 0.2f) * (apart - 0.2f)).coerceAtLeast(0f))
    val neck = mix(V(0f, BAR - drop + 0.03f, -0.03f), V(0f, 2.2f, -0.16f), rise)
    // The chest leans back as it rises.
    val lean = 0.04f + 0.28f * rise
    val up = V(0f, cos(lean), -sin(lean))
    val body = Body(
        neck, neck - up * TORSO, V(0f, sin(lean), cos(lean)), neck + V(0f, 0.21f, -0.01f),
        arms = { side, _ -> Arm(V(side * apart, BAR, 0f), V(side * wide, -1f, forward), grip) },
        legs = { side, joint ->
            val knee = joint + V(side * 0.01f, -0.96f, 0.28f).unit() * THIGH
            val ankle = knee + V(-side * 0.06f, -0.45f, -0.9f).unit() * SHIN
            Leg(ankle, V(0f, 0f, 1f), V(0f, -0.1f, -0.04f))
        },
    )
    parts(body).apply {
        add(V(-0.85f, BAR, 0f), V(0.85f, BAR, 0f), 0.022f, 0.022f, STEEL)
        listOf(-0.85f, 0.85f).forEach { add(V(it, BAR, 0f), V(it, 0f, 0f), 0.03f, 0.03f, STEEL) }
    }
}

// --- Push-ups ---

private val PUSHING = setOf(Muscle.CHEST, Muscle.TRICEPS)
private const val HAND_HIGH = 0.035f
private const val FEET = -0.75f

/**
 * A push-up, straight from the ankles to the neck. The hands are [apart] from the
 * middle at [along] the floor; the elbows go [wide] to the sides for each step back.
 */
private fun pushUp(
    apart: Float,
    wide: Float,
    back: Float,
    along: Float = 0.47f,
    fingers: (side: Float) -> V = { V(it * 0.15f, 0f, 1f) },
    feetUp: Float = 0f,
) = Scene(PUSHING, 2.6f, V(0f, 0.32f, 0.02f), 1.1f, 5.6f, 1.0f) { x, parts ->
    val low = there(x)
    val ankle = 0.13f + feetUp
    val length = SHIN + THIGH + TORSO
    val neckHigh = mix(if (apart > 0.4f) 0.56f else 0.64f, 0.23f, low)
    val sine = (neckHigh - ankle) / length
    val up = V(0f, sine, sqrt(1f - sine * sine))
    val front = V(0f, -up.z, up.y)
    val heel = V(0f, ankle, FEET)
    val neck = heel + up * length
    val body = Body(
        neck, neck - up * TORSO, front, neck + up * 0.2f - front * 0.05f,
        arms = { side, _ -> Arm(V(side * apart, HAND_HIGH, along), V(side * wide, 0.25f, -back), Grip.FLOOR, fingers(side)) },
        legs = { side, _ -> Leg(heel + V(side * 0.09f, 0f, 0f), front, V(0f, -0.09f, 0.03f)) },
    )
    parts(body).apply {
        if (feetUp > 0f) {
            // A stool under the toes.
            val top = ankle - 0.17f
            val at = FEET + 0.02f
            add(V(-0.25f, top, at), V(0.25f, top, at), 0.04f, 0.04f, IRON)
            listOf(-0.25f, 0.25f).forEach { add(V(it, top, at), V(it * 1.15f, 0f, at), 0.028f, 0.028f, IRON) }
        }
    }
}

/** Where the dive-bomber passes: the hips, and how much the trunk rises from them. */
private class Dive(val y: Float, val z: Float, val degrees: Float)

private fun diveBomber(): Scene {
    val pike = Dive(0.8f, -0.28f, -40f)
    val down = Dive(0.43f, -0.08f, -20f)
    val low = Dive(0.27f, 0.04f, 2f)
    val upward = Dive(0.22f, 0.07f, 52f)
    val way = listOf(pike, down, low, upward, low, down, pike)
    return Scene(PUSHING, 4.8f, V(0f, 0.4f, 0f), 1.1f, 5.3f, 1.2f) { x, parts ->
        // Rests in the pike and at the top, and goes straight through the rest.
        val half = if (x < 0.5f) ease((x - 0.05f) / 0.4f) else ease((x - 0.55f) / 0.4f)
        val step = (if (x < 0.5f) half else 1f + half) * 3f
        val i = step.toInt().coerceAtMost(5)
        val t = step - i
        val from = way[i]
        val to = way[i + 1]
        val angle = mix(from.degrees, to.degrees, t) * PI.toFloat() / 180f
        val hip = V(0f, mix(from.y, to.y, t), mix(from.z, to.z, t))
        val up = V(0f, sin(angle), cos(angle))
        val front = V(0f, -up.z, up.y)
        val neck = hip + up * TORSO
        val body = Body(
            neck, hip, front, neck + up * 0.2f - front * 0.05f,
            arms = { side, _ -> Arm(V(side * 0.3f, HAND_HIGH, 0.5f), V(side * 0.5f, 0.3f, -1f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.24f, 0.13f, FEET), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) },
        )
        parts(body)
    }
}

// --- With dumbbells, bent over ---

/** Bent at the hips, the feet side by side. */
internal fun bentOver(
    muscles: Set<Muscle>,
    period: Float = 2.6f,
    arms: (rise: Float, side: Float, shoulder: V) -> Arm,
) = Scene(muscles, period, V(0f, 0.7f, 0.02f), 0.7f, 4.7f, 0.8f) { x, parts ->
    val rise = there(x)
    val hip = V(0f, 0.82f, -0.2f)
    val up = V(0f, 0.55f, 0.835f)
    val neck = hip + up * TORSO
    val body = Body(
        neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.14f, 0.16f),
        arms = { side, shoulder -> arms(rise, side, shoulder) },
        legs = { side, _ -> Leg(V(side * 0.15f, 0.08f, 0f), V(0f, 0f, 1f), V(side * 0.02f, -0.035f, 0.13f)) },
    )
    parts(body)
}

internal val AHEAD_Z = V(0f, 0f, 1f)

/** A row: from hanging straight down to the hand by the ribs, the elbow past the back. */
private fun row(rise: Float, side: Float, shoulder: V) = Arm(
    mix(shoulder + V(side * 0.05f, -0.6f, 0.02f), V(side * 0.27f, 0.88f, 0.06f), rise),
    V(side * 0.25f, 0.5f, -1f), Grip.DUMBBELL, AHEAD_Z,
)

private val heavyPants = bentOver(PULL) { rise, side, shoulder -> row(rise, side, shoulder) }

/*
 * A lawnmower: a long lunge with the back leg straight and the trunk leaning over
 * the front one. The free hand goes to the front knee, and the other pulls the
 * weight from beside the front shin up to the ribs, the chest opening with it.
 * With the elbow [out], the weight comes to the chest instead.
 */
internal fun lawnmower(out: Boolean) = Scene(PULL, 2.6f, V(0f, 0.56f, -0.05f), 0.8f, 4.6f, 1.15f) { x, parts ->
    val rise = there(x)
    val hip = V(0f, 0.55f, 0.02f)
    val up = V(0f, 0.72f, 0.694f)
    val neck = hip + up * TORSO
    val twist = 0.35f * rise
    val front = V(sin(twist), -up.z * cos(twist), up.y * cos(twist))
    val body = Body(
        neck, hip, front, neck + V(0f, 0.16f, 0.14f),
        arms = { side, shoulder ->
            if (side < 0) Arm(V(-0.13f, 0.5f, 0.52f), V(-1f, 0f, -0.3f), Grip.FLOOR, V(0.3f, -1f, 0.2f))
            else Arm(
                mix(shoulder + V(-0.08f, -0.52f, 0.2f), if (out) V(0.15f, 0.76f, 0.4f) else V(0.24f, 0.74f, 0.2f), rise),
                if (out) V(1f, 0.45f, -0.3f) else V(0.5f, 0.8f, -0.8f),
                Grip.DUMBBELL, if (out) V(1f, 0f, 0f) else AHEAD_Z,
            )
        },
        legs = { side, _ ->
            if (side < 0) Leg(V(-0.15f, 0.08f, 0.45f), V(0f, 0.3f, 1f), V(0f, -0.035f, 0.13f))
            else Leg(V(0.17f, 0.08f, -0.65f), V(0f, 0f, 1f), V(0.08f, -0.035f, 0.1f))
        },
    )
    parts(body)
}

private val chestAndBack: Map<String, Scene> = mapOf(
    "Standard Push-Ups" to pushUp(0.29f, wide = 0.8f, back = 0.7f),
    "Military Push-Ups" to pushUp(0.22f, wide = 0.1f, back = 1f),
    "Wide Fly Push-Ups" to pushUp(0.52f, wide = 1f, back = 0.2f),
    // Thumbs and forefingers meet under the chest.
    "Diamond Push-Ups" to pushUp(0.075f, wide = 1f, back = 0.45f, along = 0.4f, fingers = { V(-it * 0.9f, 0f, 1f) }),
    "Decline Push-Ups" to pushUp(0.29f, wide = 0.8f, back = 0.7f, feetUp = 0.5f),
    "Dive-Bomber Push-Ups" to diveBomber(),
    "Wide Front Pull-Ups" to pullUp(0.44f, Grip.OVER, wide = 0.7f, forward = 0.15f),
    "Reverse Grip Chin-Ups" to pullUp(0.2f, Grip.UNDER, wide = 0.2f, forward = 0.6f),
    "Closed Grip Overhand Pull-Ups" to pullUp(0.09f, Grip.OVER, wide = 0.6f, forward = 0.45f),
    "Heavy Pants" to heavyPants,
    "Lawnmowers" to lawnmower(out = false),
    "Back Flys" to seatedBackFlys(),
)

internal val SCENES: Map<String, Scene> by lazy {
    val base = chestAndBack + abRipper + shouldersAndArms + legsAndBack + chestShouldersTriceps + backAndBiceps + coreSynergisticsScenes + x2CoreScenes + x2TotalBodyScenes + x2ShouldersArmsScenes + x2BaseBackScenes + x2ChestShouldersTrisScenes + x2BalancePowerScenes + x2ChestBackBalanceScenes + x2VSculptScenes + x2AbRipperScenes + x3TotalSynergisticsScenes + x3AgilityScenes + x3ChallengeScenes + x3CvxScenes + x3WarriorScenes + x3IsometrixScenes + x3DynamixScenes + x3AcceleratorScenes + x3PilatesScenes + x3EccentricUpperScenes + x3TriometricsScenes + x3EccentricLowerScenes + x3MmxScenes + x3IncineratorScenes + x3DeceleratorScenes + x2PapScenes
    base + x3Aliased(base)
}
