package app.noventa

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Figures of our own that move through a loop of poses, on a 100 x 100 stage,
 * with the muscles at work lit in the colour of the session. Shoulders, hips,
 * hands and feet are given; knees, and elbows unless stated, follow from the
 * length of the limbs, so these never stretch.
 */

internal const val ARM = 14f
private const val LEG = 18f

private val STAGE_TOP = Color(0xFF232A3D)
private val STAGE_BOTTOM = Color(0xFF10131D)
private val SKIN = Color(0xFFD3D9E6)
private val SHIRT = Color(0xFF8D97AE)
private val SHORTS = Color(0xFF474F66)
private val PROP = Color(0xFF626C85)
private val METAL = Color(0xFFE6E9F2)
/** Small print and guides. */
private val MUTED = Color(0xFF8E97AD)
/** Outlines the limbs in front, so they stand out from the trunk. */
private val EDGE = Color(0xFF151A29)

/** Where a body is at one point of the movement. The second hand and foot are the far or right ones. */
internal data class Pose(
    val shoulder: Offset,
    val hip: Offset,
    val hand: Offset,
    val foot: Offset,
    val hand2: Offset = hand,
    val foot2: Offset = foot,
    /** Joints given rather than worked out, for limbs that point towards or away from us. */
    val elbow: Offset? = null,
    val elbow2: Offset? = elbow,
    val knee: Offset? = null,
    val knee2: Offset? = knee,
    /** Where the head is, if not straight on from the trunk. */
    val head: Offset? = null,
    /** A word shown while moving on from this pose. */
    val label: String? = null,
    /** The weights held fore and aft, as a hammer, instead of across. */
    val hammer: Boolean = false,
    /** The same for the second hand, when it is turned another way. */
    val hammer2: Boolean = hammer,
    /** A turn of the weights in the plane we look at, in degrees. */
    val tilt: Float = 0f,
    /** Set when this pose is seen from another side than the rest. */
    val front: Boolean? = null,
    /** Set when the chest is on the other side of the trunk than in the rest. */
    val face: Int? = null,
    /** Passed through on the way elsewhere: the movement does not stop here. */
    val through: Boolean = false,
    /** Where the toes rest, for a foot that is not flat under its ankle. */
    val ball: Offset? = null,
    /** The way the leg is stepping: 1 forwards, 2 to the side, 3 back. */
    val step: Int = 0,
    /** Holding the bar with the palms towards oneself. */
    val under: Boolean = false,
)

internal enum class Prop { FLOOR, BENCH, STEPS, LEGS_WIDE, FROM_ABOVE, BAR, CHAIR, STOOL, SEAT, WALL, TOWELS, MAT, DUMBBELLS, ONE_DUMBBELL }

internal enum class Muscle { CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, ABS, LEGS, CALVES }

/** A little plan of where the hands go: how far apart, against the shoulders. */
internal data class Hands(val apart: Float, val diamond: Boolean = false, val staggered: Boolean = false, val back: Boolean = false)

internal data class Figure(
    /** The movement, gone through in a loop. */
    val poses: List<Pose>,
    val muscles: Set<Muscle>,
    val props: Set<Prop> = setOf(Prop.FLOOR),
    /** Seen from the front or back, with shoulders and hips apart; otherwise from the side. */
    val front: Boolean = false,
    // Which way each joint bends.
    val bend: Int = 1,
    val bend2: Int = bend,
    val knee: Int = -1,
    val knee2: Int = knee,
    /** Seen from the side, on which side of the trunk the chest is. */
    val face: Int = 1,
    val floor: Float = 90f,
    /** How long each pose takes to reach the next, in milliseconds. */
    val pace: Int = 1300,
    /** What sets this variant apart. */
    val tag: String? = null,
    val hands: Hands? = null,
    /** Seen from the front, where the toes point: out, straight or in. */
    val toes: Int = 1,
    /** Seen from the front, sitting with the legs nearer to us than the trunk. */
    val legsInFront: Boolean = false,
)

fun hasFigure(exercise: String) = exercise in FIGURES

internal fun polar(angle: Float, length: Float) = Offset(cos(angle) * length, sin(angle) * length)

private fun unit(v: Offset) = v / hypot(v.x, v.y).coerceAtLeast(0.001f)

private fun between(a: Offset, b: Offset, t: Float) = a + (b - a) * t

/** The middle joint and the end of a limb of two bones of [bone] that reaches from [root] towards [target]. */
private fun limb(root: Offset, target: Offset, bone: Float, bend: Int): Pair<Offset, Offset> {
    val way = target - root
    val distance = hypot(way.x, way.y).coerceIn(0.1f, bone * 2 - 0.01f)
    val angle = atan2(way.y, way.x)
    val joint = root + polar(angle + bend * acos(distance / (2 * bone)), bone)
    return joint to root + polar(angle, distance)
}

@Composable
fun ExerciseFigure(exercise: String, color: Color, modifier: Modifier = Modifier) {
    val figure = FIGURES[exercise] ?: return
    val count = figure.poses.size
    val time by rememberInfiniteTransition(label = "figure").animateFloat(
        0f, count.toFloat(),
        infiniteRepeatable(tween(figure.pace * count, easing = LinearEasing), RepeatMode.Restart),
        label = "movement",
    )
    val words = rememberTextMeasurer()
    Canvas(modifier) { drawFigure(figure, time, color, words) }
}

/** The whole picture [time] poses into the loop. */
internal fun DrawScope.drawFigure(figure: Figure, time: Float, color: Color, words: TextMeasurer) {
    drawRect(Brush.verticalGradient(listOf(STAGE_TOP, STAGE_BOTTOM)))
    val count = figure.poses.size
    val index = time.toInt() % count
    val from = figure.poses[index]
    val to = figure.poses[(index + 1) % count]
    // A short rest at both ends of each move. Between two views there is nothing to glide through.
    val glide = glide(time % 1f, from.through, to.through)
    val t = if (from.front == to.front) glide else 0f
    val side = minOf(size.width, size.height) * 0.94f
    translate((size.width - side) / 2, (size.height - side) / 2) {
        scale(side / 100f, pivot = Offset.Zero) {
            // Looked down on, the body lies across the stage, head to the left.
            if (Prop.FROM_ABOVE in figure.props) {
                translate(-7f, 0f) { rotate(-90f, Offset(50f, 50f)) { body(figure, from, to, t, color) } }
            } else if (Prop.BAR in figure.props) {
                // The bar comes down a little, to leave the words above it.
                translate(6f, 12f) { scale(0.88f, pivot = Offset.Zero) { body(figure, from, to, t, color) } }
            } else {
                body(figure, from, to, t, color)
            }
        }
    }
    val title = when {
        Prop.BAR in figure.props -> null
        figure.hands != null -> "HANDS"
        Muscle.CALVES in figure.muscles -> "FEET"
        Prop.LEGS_WIDE in figure.props -> "LEGS"
        Prop.STEPS in figure.props -> "STEP"
        else -> null
    }
    if (title != null) {
        scale(side / 100f, pivot = Offset.Zero) {
            drawRoundRect(Color.White.copy(alpha = 0.07f), Offset(3f, 3f), Size(PANEL_WIDE, PANEL_HIGH), CornerRadius(5f))
            when (title) {
                "HANDS" -> handsPanel(figure.hands!!, color)
                "FEET" -> feetPanel(figure.toes, color)
                "LEGS" -> legsPanel(color)
                else -> stepPanel(from.step, color)
            }
        }
        val small = words.measure(title, TextStyle(color = MUTED, fontSize = (side * 0.04f).toSp(), fontWeight = FontWeight.Bold))
        drawText(small, topLeft = Offset(side * 0.05f, side * 0.035f))
    }
    (from.label ?: figure.tag)?.let {
        val text = words.measure(it, TextStyle(color = color, fontSize = (side * 0.062f).toSp(), fontWeight = FontWeight.Black))
        drawText(text, topLeft = Offset(size.width - text.size.width - side * 0.05f, side * 0.04f))
    }
}

/** The joint and the end of a limb in one pose: as given, or worked out from the length of its bones. */
private fun settle(root: Offset, target: Offset, joint: Offset?, bone: Float, bend: Int) =
    if (joint != null) joint to target else limb(root, target, bone, bend)

/**
 * How far along a move is [x] of the way through its time. It eases out of a rest
 * and into the next one, and keeps its speed through a pose that is only passed.
 */
private fun glide(x: Float, moving: Boolean, goingOn: Boolean): Float = when {
    moving && goingOn -> x
    moving -> ((x / 0.92f).coerceAtMost(1f)).let { it + it * it - it * it * it }
    goingOn -> (((x - 0.08f) / 0.92f).coerceAtLeast(0f)).let { it * it * (2 - it) }
    else -> FastOutSlowInEasing.transform(((x - 0.08f) / 0.84f).coerceIn(0f, 1f))
}

private fun angleOf(v: Offset) = atan2(v.y, v.x)
private fun lengthOf(v: Offset) = hypot(v.x, v.y)

/** A bone [t] of the way from [a] to [b], turning the short way round and keeping its length on the way. */
private fun swing(a: Offset, b: Offset, t: Float): Offset {
    var turn = angleOf(b) - angleOf(a)
    if (turn > PI) turn -= 2 * PI.toFloat()
    if (turn < -PI) turn += 2 * PI.toFloat()
    return polar(angleOf(a) + turn * t, lengthOf(a) + (lengthOf(b) - lengthOf(a)) * t)
}

/** Whether [a] and [b] point nearly opposite ways. */
private fun opposite(a: Offset, b: Offset) = a.x * b.x + a.y * b.y < -0.76f * lengthOf(a) * lengthOf(b)

/**
 * The joint and end of a limb between two poses. An end that stays put (a planted
 * hand or foot) stays exactly there; one that moves is swung in arcs about its root.
 */
private fun between(
    fromRoot: Offset, fromTarget: Offset, fromJoint: Offset?, fromBend: Int,
    toRoot: Offset, toTarget: Offset, toJoint: Offset?, toBend: Int,
    bone: Float, t: Float, folds: Boolean = false,
): Pair<Offset, Offset> {
    val root = between(fromRoot, toRoot, t)
    val a = settle(fromRoot, fromTarget, fromJoint, bone, fromBend)
    val b = settle(toRoot, toTarget, toJoint, bone, toBend)
    if (lengthOf(b.second - a.second) < 0.8f) {
        val end = between(a.second, b.second, t)
        return if (fromJoint == null && toJoint == null) limb(root, end, bone, fromBend) else between(a.first, b.first, t) to end
    }
    val joint = root + swing(a.first - fromRoot, b.first - toRoot, t)
    val low = a.second - a.first
    val high = b.second - b.first
    // Seen from the front, a forearm that ends up the other way round came forwards,
    // towards us: it shortens and grows again instead of crossing the body.
    return joint to joint + if (folds && opposite(low, high)) between(low, high, t) else swing(low, high, t)
}

private const val PANEL_WIDE = 46f
private const val PANEL_HIGH = 36f

/** Where the hands go, seen from above, between two lines as wide as the shoulders. */
private fun DrawScope.handsPanel(hands: Hands, color: Color) {
    val middle = 26f
    val half = 9.5f
    // The shoulders' width, to measure the hands against.
    listOf(-1f, 1f).forEach {
        var y = 9f
        while (y < 36f) {
            drawLine(MUTED.copy(alpha = 0.6f), Offset(middle + it * half, y), Offset(middle + it * half, y + 2f), 0.6f)
            y += 3.6f
        }
    }
    val body = SHIRT.copy(alpha = 0.4f)
    drawLine(body, Offset(middle, 18f), Offset(middle, 33f), 9f, StrokeCap.Round)
    drawLine(body, Offset(middle - half, 17f), Offset(middle + half, 17f), 6f, StrokeCap.Round)
    drawCircle(SKIN, 3.8f, Offset(middle, 9.5f))
    if (hands.diamond) {
        // Turned in until thumbs and forefingers meet, leaving a diamond between them.
        listOf(-1f, 1f).forEach {
            val at = Offset(middle + it * 7f, 25f)
            rotate(-it * 48f, at) { openHand(at, -it, color) }
        }
        return
    }
    listOf(-1f, 1f).forEach {
        val down = (if (hands.staggered) it * 6f else 0f) + (if (hands.back) 9f else 0f)
        openHand(Offset(middle + it * hands.apart * half, 21f + down), -it, color)
    }
}

/** A hand flat on the floor, fingers forwards; the thumb is on the [inner] side. */
private fun DrawScope.openHand(at: Offset, inner: Float, color: Color) {
    fun finger(from: Offset, to: Offset) {
        drawLine(EDGE, from, to, 2.3f, StrokeCap.Round)
        drawLine(color, from, to, 1.5f, StrokeCap.Round)
    }
    listOf(-2.1f, -0.7f, 0.7f, 2.1f).forEach { finger(at + Offset(it, 0f), at + Offset(it * 1.25f, -5.2f)) }
    finger(at + Offset(inner * 2f, 1.5f), at + Offset(inner * 5f, -1.2f))
    drawCircle(color, 3f, at + Offset(0f, 0.6f))
}

/** The two feet seen from above, big enough to tell which way the toes point. */
private fun DrawScope.feetPanel(toes: Int, color: Color) {
    listOf(-1f, 1f).forEach {
        // Far enough apart for turned-in toes not to touch.
        val heel = Offset(26f + it * (8f + if (toes < 0) 4f else 0f) - it * toes * 2f, 32f)
        val tip = heel + Offset(it * toes * 6.5f, -17f)
        bone(heel, tip, 3.2f, 4.6f, color)
        listOf(-2.6f, -0.9f, 0.9f, 2.6f).forEach { x -> drawCircle(color, 1.1f, tip + Offset(x + it * toes * 2f, -5.6f)) }
    }
}

/** The legs opened in a V, seen from above: from the side it would not show. */
private fun DrawScope.legsPanel(color: Color) {
    val hip = Offset(26f, 21f)
    bone(Offset(26f, 14f), hip, 4f, 3.4f, SHIRT)
    drawCircle(SKIN, 3.6f, Offset(26f, 9f))
    listOf(-1f, 1f).forEach {
        val foot = Offset(26f + it * 16f, 35f)
        bone(hip, foot, 2.8f, 1.8f, color)
    }
}

/** Arrows for the three ways the leg steps, the one in turn lit. */
private fun DrawScope.stepPanel(step: Int, color: Color) {
    val middle = Offset(30f, 22f)
    listOf(-1f, 1f).forEach { drawCircle(SKIN, 2.4f, middle + Offset(it * 2.8f, 0f)) }
    listOf(1 to Offset(0f, -1f), 2 to Offset(-1f, 0f), 3 to Offset(0f, 1f)).forEach { (way, to) ->
        val paint = if (way == step) color else SHORTS
        val start = middle + to * 6.5f
        val end = middle + to * if (way == 2) 19f else 13.5f
        val across = Offset(-to.y, to.x)
        drawLine(paint, start, end - to * 2f, 3f, StrokeCap.Round)
        shape(paint, listOf(end, end - to * 4f + across * 3.4f, end - to * 4f - across * 3.4f))
    }
}

/** A rounded bar that narrows from [wide] at [a] to [narrow] at [b]. */
private fun DrawScope.edge(a: Offset, b: Offset, wide: Float, narrow: Float) = bone(a, b, wide + 0.8f, narrow + 0.8f, EDGE)

private fun DrawScope.bone(a: Offset, b: Offset, wide: Float, narrow: Float, paint: Color) {
    val across = unit(Offset(-(b - a).y, (b - a).x))
    drawPath(
        Path().apply {
            moveTo(a.x + across.x * wide, a.y + across.y * wide)
            lineTo(b.x + across.x * narrow, b.y + across.y * narrow)
            lineTo(b.x - across.x * narrow, b.y - across.y * narrow)
            lineTo(a.x - across.x * wide, a.y - across.y * wide)
            close()
        },
        paint,
    )
    drawCircle(paint, wide, a)
    drawCircle(paint, narrow, b)
}

private fun DrawScope.shape(paint: Color, points: List<Offset>) {
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, paint)
    drawPath(path, paint, style = Stroke(3f, join = StrokeJoin.Round))
}

/** A shade of [paint] for the limbs on the far side. */
private fun far(paint: Color) = Color(paint.red * 0.6f, paint.green * 0.6f, paint.blue * 0.65f)

private fun DrawScope.body(figure: Figure, from: Pose, to: Pose, t: Float, color: Color) {
    fun mix(a: Offset, b: Offset) = between(a, b, t)
    fun line(a: Offset, b: Offset, paint: Color, width: Float) = drawLine(paint, a, b, width, StrokeCap.Round)
    // Nothing goes through the floor, not even halfway through a turn.
    fun grounded(p: Offset, clear: Float = 1.8f) =
        if (Prop.FLOOR in figure.props) Offset(p.x, minOf(p.y, figure.floor - clear)) else p

    val front = from.front ?: figure.front
    val tilt = (from.tilt + (to.tilt - from.tilt) * t) * PI.toFloat() / 180f
    val shoulder = mix(from.shoulder, to.shoulder)
    val hip = mix(from.hip, to.hip)
    val hands = listOf(mix(from.hand, to.hand), mix(from.hand2, to.hand2))
    val facing = (if (t < 0.5f) from.face else to.face) ?: figure.face
    val up = unit(shoulder - hip)
    // Out of the chest, when seen from the side.
    val chest = Offset(-up.y, up.x) * facing.toFloat()
    val straight = if (from.head == null && to.head == null) {
        shoulder + up * 10.5f
    } else {
        mix(from.head ?: (shoulder + up * 10.5f), to.head ?: (shoulder + up * 10.5f))
    }
    val head = grounded(straight, 4.6f)
    val width = if (front) 8f else 0f

    // A soft shadow where the body meets the floor.
    if (Prop.FLOOR in figure.props) {
        val middle = (shoulder.x + hip.x) / 2
        drawOval(Color.Black.copy(alpha = 0.35f), Offset(middle - 22f, figure.floor - 2f), Size(44f, 6f))
        line(Offset(5f, figure.floor + 1f), Offset(95f, figure.floor + 1f), PROP, 1.2f)
    }
    if (Prop.FROM_ABOVE in figure.props) {
        // The mat, looked down on.
        drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(10f, 11f), Size(80f, 92f), CornerRadius(5f))
        // A print under each hand, to show that they are on it.
        hands.forEach { drawCircle(color.copy(alpha = 0.3f), 4.8f, it) }
    }
    if (Prop.BAR in figure.props) {
        line(Offset(12f, 12.5f), Offset(88f, 12.5f), PROP, 3.4f)
        listOf(14f, 86f).forEach { line(Offset(it, 12.5f), Offset(it, 4f), PROP, 2f) }
    }
    if (Prop.STOOL in figure.props) {
        line(Offset(78f, 63f), Offset(96f, 63f), PROP, 3.6f)
        line(Offset(80f, 63f), Offset(80f, figure.floor), PROP, 2.6f)
        line(Offset(94f, 63f), Offset(94f, figure.floor), PROP, 2.6f)
    }
    if (Prop.BENCH in figure.props) {
        line(Offset(7f, 71.5f), Offset(30f, 71.5f), PROP, 4f)
        listOf(10f, 27f).forEach { line(Offset(it, 71.5f), Offset(it, figure.floor), PROP, 2.8f) }
    }
    if (Prop.SEAT in figure.props) {
        val seat = hip.y + 5f
        line(Offset(28f, seat), Offset(56f, seat), PROP, 3.6f)
        line(Offset(31f, seat), Offset(31f, figure.floor), PROP, 2.6f)
        line(Offset(53f, seat), Offset(53f, figure.floor), PROP, 2.6f)
    }
    if (Prop.WALL in figure.props) line(Offset(27f, 14f), Offset(27f, figure.floor), PROP, 3.6f)
    if (Prop.MAT in figure.props) line(Offset(40f, figure.floor - 1f), Offset(60f, figure.floor - 1f), SHIRT, 3.4f)
    if (Prop.TOWELS in figure.props) {
        listOf(hands[0], hands[1]).forEach { line(Offset(it.x, 13f), it + Offset(0f, 4f), SHIRT, 3f) }
    }
    if (Prop.CHAIR in figure.props) {
        line(Offset(17f, 64f), Offset(37f, 64f), PROP, 3.6f)
        line(Offset(19f, 64f), Offset(18f, figure.floor), PROP, 2.6f)
        line(Offset(35f, 64f), Offset(36f, figure.floor), PROP, 2.6f)
        line(Offset(18f, 64f), Offset(15f, 36f), PROP, 3f)
    }

    fun leg(i: Int, near: Boolean, paint: (Color) -> Color) {
        val sign = if (i == 0) -1f else 1f
        val offset = Offset(sign * width * 0.55f, 0f)
        val joint = hip + offset
        val bending = if (i == 0) figure.knee else figure.knee2
        val (bent, reached) = between(
            from.hip + offset, if (i == 0) from.foot else from.foot2, if (i == 0) from.knee else from.knee2, bending,
            to.hip + offset, if (i == 0) to.foot else to.foot2, if (i == 0) to.knee else to.knee2, bending,
            LEG, t,
        )
        val knee = grounded(bent)
        val foot = grounded(reached)
        if (near) {
            edge(between(joint, knee, 0.3f), knee, 4f, 3f)
            edge(knee, foot, 3f, 1.9f)
        }
        bone(joint, knee, 4.4f, 3f, paint(SKIN))
        bone(knee, foot, 3f, 1.9f, paint(SKIN))
        bone(joint, between(joint, knee, 0.55f), 4.8f, 3.9f, paint(SHORTS))
        if (Muscle.LEGS in figure.muscles) bone(between(joint, knee, 0.2f), between(joint, knee, 0.86f), 3.2f, 2.4f, paint(color))
        if (Muscle.CALVES in figure.muscles) bone(between(knee, foot, 0.1f), between(knee, foot, 0.62f), 2.6f, 1.8f, paint(color))
        val own = { p: Pose -> if (i == 0) p.ball else null }
        val rest = own(from) ?: own(to)
        if (rest != null) {
            val ball = mix(own(from) ?: rest, own(to) ?: rest)
            val heel = foot - unit(ball - foot) * 1.8f
            bone(heel, ball, 2.9f, 2.2f, paint(METAL))
            bone(ball, ball + Offset(3f, 0f), 1.8f, 1.4f, paint(METAL))
            val lift = figure.floor - 3f - heel.y
            if (near && Muscle.CALVES in figure.muscles && lift > 1f) {
                // An arrow behind the heel, as long as it has risen.
                val top = Offset(heel.x - 7f, figure.floor - 2f - lift * 1.6f)
                line(Offset(top.x, figure.floor - 0.5f), top, color, 1.6f)
                shape(color, listOf(top + Offset(0f, -2.6f), top + Offset(2.4f, 0.8f), top + Offset(-2.4f, 0.8f)))
            }
            return
        }
        // The shoe points where the toes would.
        val along = unit(foot - knee)
        val toe = when {
            front -> when (figure.toes) {
                0 -> Offset(0f, 2.4f)
                else -> Offset(sign * figure.toes * 2.6f, 0.8f)
            }
            // Square to the shin, on the side the body faces.
            else -> Offset(along.y, -along.x) * (4.6f * facing)
        }
        bone(foot, grounded(foot + toe, 1f), 2.5f, 1.8f, paint(METAL))
    }

    fun arm(i: Int, near: Boolean, paint: (Color) -> Color) {
        val sign = if (i == 0) -1f else 1f
        val offset = Offset(sign * width, 0f)
        val root = shoulder + offset
        val bending = if (i == 0) figure.bend else figure.bend2
        val (crooked, held) = between(
            from.shoulder + offset, if (i == 0) from.hand else from.hand2, if (i == 0) from.elbow else from.elbow2, bending,
            to.shoulder + offset, if (i == 0) to.hand else to.hand2, if (i == 0) to.elbow else to.elbow2, bending,
            ARM, t, folds = front,
        )
        val elbow = grounded(crooked)
        val hand = grounded(held)
        if (near) {
            edge(between(root, elbow, 0.3f), elbow, 3f, 2.4f)
            edge(elbow, hand, 2.5f, 1.6f)
        }
        bone(root, elbow, 3.4f, 2.4f, paint(SKIN))
        val muscle = paint(color)
        val arms = Muscle.BICEPS in figure.muscles || Muscle.TRICEPS in figure.muscles
        if (arms) bone(between(root, elbow, 0.28f), between(root, elbow, 0.82f), 3f, 2.3f, muscle)
        bone(elbow, hand, 2.5f, 1.6f, paint(SKIN))
        drawCircle(paint(if (Muscle.SHOULDERS in figure.muscles) color else SKIN), 3.8f, root)
        drawCircle(paint(SKIN), 2f, hand)
        if (Prop.BAR in figure.props && hand.y < 17f) {
            val grip = if (t < 0.5f) from else to
            // Palms away, the thumbs point to each other; palms towards you, outwards.
            val thumb = Offset(-sign * if (grip.under) -4.6f else 4.6f, 0.4f)
            drawCircle(EDGE, 3.9f, hand)
            line(hand, hand + thumb, EDGE, 2.8f)
            line(hand, hand + thumb, paint(SKIN), 1.9f)
            drawCircle(paint(SKIN), 3.2f, hand)
            // The fingers closed over the bar.
            listOf(-2.1f, 0f, 2.1f).forEach {
                drawCircle(EDGE, 1.7f, hand + Offset(it, -2.4f))
                drawCircle(paint(SKIN), 1.2f, hand + Offset(it, -2.4f))
            }
        }
        if (Prop.DUMBBELLS in figure.props || (i == 0 && Prop.ONE_DUMBBELL in figure.props)) {
            val turned = if (t < 0.5f) from else to
            val hammer = if (i == 0) turned.hammer else turned.hammer2
            if (front == hammer) {
                // Seen end on: the round of a plate.
                drawCircle(PROP, 3.2f, hand)
                drawCircle(METAL, 1.1f, hand)
            } else {
                // A hammer seen from the side stays square to the forearm.
                val along = unit(hand - elbow)
                val bar = if (hammer) Offset(along.y, -along.x) * 3.6f else polar(tilt, 3.6f)
                val plate = Offset(-bar.y, bar.x) * (2.4f / 3.6f)
                line(hand - bar, hand + bar, METAL, 1.6f)
                listOf(hand - bar, hand + bar).forEach { line(it - plate, it + plate, PROP, 2.8f) }
            }
        }
    }

    fun face() {
        line(shoulder, head, SKIN, 4f)
        // From above it is the back of the head that shows.
        if (Prop.FROM_ABOVE in figure.props) {
            drawCircle(SKIN, 5.6f, head)
            drawCircle(SHORTS, 4.6f, head + Offset(0f, -0.8f))
            return
        }
        val back = if (front) Offset(0f, -1.3f) else (up * 0.7f - chest) * 1.1f
        drawCircle(SHORTS, 5.9f, head + back * 0.6f)
        drawCircle(SKIN, 5.3f, head - back * 0.5f)
    }

    if (front) {
        if (!figure.legsInFront) {
            leg(0, false) { it }
            leg(1, false) { it }
        }
        val left = Offset(width, 0f)
        val waist = Offset(width * 0.62f, 0f)
        // A head given apart is nearer to us than the trunk.
        if (from.head == null) face()
        shape(SHIRT, listOf(shoulder - left, shoulder + left, hip + waist, hip - waist))
        shape(SHORTS, listOf(hip - waist, hip + waist, hip + waist + Offset(0f, 3f), hip - waist + Offset(0f, 3f)))
        if (Muscle.BACK in figure.muscles) {
            listOf(-1f, 1f).forEach {
                val lat = listOf(
                    shoulder + Offset(it * width * 0.85f, 2.5f),
                    shoulder + Offset(it * 1.4f, 2f),
                    between(shoulder, hip, 0.68f) + Offset(it * 1.4f, 0f),
                )
                shape(color, lat)
            }
        }
        if (Muscle.CHEST in figure.muscles) {
            listOf(-1f, 1f).forEach {
                val pectoral = listOf(
                    shoulder + Offset(it * 0.9f, 2.8f), shoulder + Offset(it * 6.2f, 2.8f),
                    shoulder + Offset(it * 4.8f, 7.6f), shoulder + Offset(it * 0.9f, 8.4f),
                )
                shape(color, pectoral)
            }
        }
        if (Muscle.ABS in figure.muscles) line(between(shoulder, hip, 0.45f), between(shoulder, hip, 0.9f), color, 6f)
        if (from.head != null) face()
        if (figure.legsInFront) {
            leg(0, true) { it }
            leg(1, true) { it }
        }
        arm(0, true) { it }
        arm(1, true) { it }
    } else {
        leg(1, false, ::far)
        arm(1, false, ::far)
        bone(hip, shoulder, 4.6f, 5.6f, SHIRT)
        bone(hip, between(hip, shoulder, 0.2f), 5f, 4.8f, SHORTS)
        if (Muscle.BACK in figure.muscles) {
            bone(between(hip, shoulder, 0.42f) - chest * 2.6f, between(hip, shoulder, 0.9f) - chest * 2.8f, 2.4f, 3.2f, color)
        }
        if (Muscle.CHEST in figure.muscles) {
            bone(between(hip, shoulder, 0.62f) + chest * 2.6f, between(hip, shoulder, 0.92f) + chest * 2.4f, 3f, 3.2f, color)
        }
        if (Muscle.ABS in figure.muscles) {
            bone(between(hip, shoulder, 0.16f) + chest * 2.2f, between(hip, shoulder, 0.6f) + chest * 2.6f, 2.6f, 2.8f, color)
        }
        face()
        leg(0, true) { it }
        arm(0, true) { it }
    }
}
