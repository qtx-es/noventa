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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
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
    /** A turn of the weights in the plane we look at, in degrees. */
    val tilt: Float = 0f,
    /** Set when this pose is seen from another side than the rest. */
    val front: Boolean? = null,
)

internal enum class Prop { FLOOR, BAR, CHAIR, STOOL, SEAT, WALL, TOWELS, MAT, DUMBBELLS, ONE_DUMBBELL }

internal enum class Muscle { CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, ABS, LEGS, CALVES }

/** A little plan of where the hands go: how far apart, against the shoulders. */
internal data class Hands(val apart: Float, val diamond: Boolean = false, val staggered: Boolean = false)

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
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(STAGE_TOP, STAGE_BOTTOM)))
        val index = time.toInt() % count
        val from = figure.poses[index]
        val to = figure.poses[(index + 1) % count]
        // A short rest at both ends of each move. Between two views there is nothing to glide through.
        val glide = FastOutSlowInEasing.transform(((time % 1f - 0.1f) / 0.8f).coerceIn(0f, 1f))
        val t = if (from.front == to.front) glide else 0f
        val side = minOf(size.width, size.height) * 0.94f
        translate((size.width - side) / 2, (size.height - side) / 2) {
            scale(side / 100f, pivot = Offset.Zero) {
                draw(figure, from, to, t, color)
            }
        }
        scale(side / 100f, pivot = Offset.Zero) {
            translate(12f, 3f) {
                figure.hands?.let { plan(it, color) }
                if (Muscle.CALVES in figure.muscles) feet(figure.toes, color)
            }
        }
        (from.label ?: figure.tag)?.let {
            val text = words.measure(it, TextStyle(color = color, fontSize = (side * 0.062f).toSp(), fontWeight = FontWeight.Black))
            drawText(text, topLeft = Offset(size.width - text.size.width - side * 0.05f, side * 0.04f))
        }
    }
}

/** The two feet seen from above, to tell which way the toes point. */
private fun DrawScope.feet(toes: Int, color: Color) {
    drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(-9f, -1f), Size(36f, 21f), CornerRadius(4f))
    listOf(-1f, 1f).forEach {
        val heel = Offset(9f + it * 6f, 16f)
        drawLine(color, heel, heel + Offset(it * toes * 5f, -12f), 4.4f, StrokeCap.Round)
    }
}

/** The hands on the floor or the bar, seen from above, with the shoulders for scale. */
private fun DrawScope.plan(hands: Hands, color: Color) {
    val middle = Offset(9f, 9f)
    drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(-9f, -1f), Size(36f, 21f), CornerRadius(4f))
    // Shoulders and head.
    drawLine(SHIRT, middle + Offset(-6f, -4f), middle + Offset(6f, -4f), 2.6f, StrokeCap.Round)
    drawCircle(SKIN, 2.4f, middle + Offset(0f, -4f))
    if (hands.diamond) {
        val tip = middle + Offset(0f, 2f)
        listOf(-1f, 1f).forEach {
            drawLine(color, tip, tip + Offset(it * 4f, 4f), 2.4f, StrokeCap.Round)
            drawLine(color, tip + Offset(it * 4f, 4f), tip + Offset(0f, 7f), 2.4f, StrokeCap.Round)
        }
        return
    }
    listOf(-1f, 1f).forEach {
        val down = if (hands.staggered) it * 3f else 0f
        drawCircle(color, 2.6f, middle + Offset(it * hands.apart * 7f, 5f + down))
    }
}

/** A rounded bar that narrows from [wide] at [a] to [narrow] at [b]. */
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

private fun DrawScope.draw(figure: Figure, from: Pose, to: Pose, t: Float, color: Color) {
    fun mix(a: Offset, b: Offset) = between(a, b, t)
    fun line(a: Offset, b: Offset, paint: Color, width: Float) = drawLine(paint, a, b, width, StrokeCap.Round)

    val front = from.front ?: figure.front
    val tilt = (from.tilt + (to.tilt - from.tilt) * t) * PI.toFloat() / 180f
    val shoulder = mix(from.shoulder, to.shoulder)
    val hip = mix(from.hip, to.hip)
    val hands = listOf(mix(from.hand, to.hand), mix(from.hand2, to.hand2))
    val feet = listOf(mix(from.foot, to.foot), mix(from.foot2, to.foot2))
    val up = unit(shoulder - hip)
    // Out of the chest, when seen from the side.
    val chest = Offset(-up.y, up.x) * figure.face.toFloat()
    val head = if (from.head == null && to.head == null) {
        shoulder + up * 10.5f
    } else {
        mix(from.head ?: (shoulder + up * 10.5f), to.head ?: (shoulder + up * 10.5f))
    }
    val width = if (front) 8f else 0f

    // A soft shadow where the body meets the floor.
    if (Prop.FLOOR in figure.props) {
        val middle = (shoulder.x + hip.x) / 2
        drawOval(Color.Black.copy(alpha = 0.35f), Offset(middle - 22f, figure.floor - 2f), Size(44f, 6f))
        line(Offset(5f, figure.floor + 1f), Offset(95f, figure.floor + 1f), PROP, 1.2f)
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
    if (Prop.SEAT in figure.props) {
        line(Offset(28f, 68f), Offset(56f, 68f), PROP, 3.6f)
        line(Offset(31f, 68f), Offset(31f, figure.floor), PROP, 2.6f)
        line(Offset(53f, 68f), Offset(53f, figure.floor), PROP, 2.6f)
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

    fun leg(i: Int, paint: (Color) -> Color) {
        val sign = if (i == 0) -1f else 1f
        val joint = hip + Offset(sign * width * 0.55f, 0f)
        val bending = if (i == 0) figure.knee else figure.knee2
        val worked = limb(joint, feet[i], LEG, bending)
        val start = if (i == 0) from.knee else from.knee2
        val end = if (i == 0) to.knee else to.knee2
        val (knee, foot) = if (start == null && end == null) worked else mix(start ?: worked.first, end ?: worked.first) to feet[i]
        bone(joint, knee, 4.4f, 3f, paint(SKIN))
        bone(knee, foot, 3f, 1.9f, paint(SKIN))
        bone(joint, between(joint, knee, 0.55f), 4.8f, 3.9f, paint(SHORTS))
        if (Muscle.LEGS in figure.muscles) bone(between(joint, knee, 0.2f), between(joint, knee, 0.86f), 3.2f, 2.4f, paint(color))
        if (Muscle.CALVES in figure.muscles) bone(between(knee, foot, 0.1f), between(knee, foot, 0.62f), 2.6f, 1.8f, paint(color))
        // The shoe points where the toes would.
        val along = unit(foot - knee)
        val toe = when {
            front -> when (figure.toes) {
                0 -> Offset(0f, 2.4f)
                else -> Offset(sign * figure.toes * 2.6f, 0.8f)
            }
            // Square to the shin, on the side the body faces.
            else -> Offset(along.y, -along.x) * (4.6f * figure.face)
        }
        bone(foot, foot + toe, 2.5f, 1.8f, paint(METAL))
    }

    fun arm(i: Int, paint: (Color) -> Color) {
        val sign = if (i == 0) -1f else 1f
        val root = shoulder + Offset(sign * width, 0f)
        val worked = limb(root, hands[i], ARM, if (i == 0) figure.bend else figure.bend2)
        val start = if (i == 0) from.elbow else from.elbow2
        val end = if (i == 0) to.elbow else to.elbow2
        val (elbow, hand) =
            if (start == null && end == null) worked else mix(start ?: worked.first, end ?: worked.first) to hands[i]
        bone(root, elbow, 3.4f, 2.4f, paint(SKIN))
        val muscle = paint(color)
        val arms = Muscle.BICEPS in figure.muscles || Muscle.TRICEPS in figure.muscles
        if (arms) bone(between(root, elbow, 0.28f), between(root, elbow, 0.82f), 3f, 2.3f, muscle)
        bone(elbow, hand, 2.5f, 1.6f, paint(SKIN))
        drawCircle(paint(if (Muscle.SHOULDERS in figure.muscles) color else SKIN), 3.8f, root)
        drawCircle(paint(SKIN), 2f, hand)
        if (Prop.DUMBBELLS in figure.props || (i == 0 && Prop.ONE_DUMBBELL in figure.props)) {
            val hammer = if (t < 0.5f) from.hammer else to.hammer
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
        val back = if (front) Offset(0f, -1.3f) else (up * 0.7f - chest) * 1.1f
        drawCircle(SHORTS, 5.9f, head + back * 0.6f)
        drawCircle(SKIN, 5.3f, head - back * 0.5f)
    }

    if (front) {
        leg(0) { it }
        leg(1) { it }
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
            listOf(-1f, 1f).forEach { drawCircle(color, 3.4f, between(shoulder, hip, 0.2f) + Offset(it * 3.8f, 0f)) }
        }
        if (Muscle.ABS in figure.muscles) line(between(shoulder, hip, 0.45f), between(shoulder, hip, 0.9f), color, 6f)
        if (from.head != null) face()
        arm(0) { it }
        arm(1) { it }
    } else {
        leg(1, ::far)
        arm(1, ::far)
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
        leg(0) { it }
        arm(0) { it }
    }
}
