package app.noventa

import androidx.compose.ui.graphics.Color

/*
 * X2 V Sculpt in three dimensions: pull-ups, curls and rows. The figure looks towards +z; side +1 is its left.
 */

private val VS_BIG_COLOR = Color(0xFF2F6FD0)
private val VS_MED_COLOR = Color(0xFF3B4252)
private val VS_BAND_COLOR = Color(0xFFE8B923)
private const val VS_BIG = 0.3f
private const val VS_MED = 0.115f

private val VS_BICEPS = setOf(Muscle.BICEPS)
private val VS_BACK = setOf(Muscle.BACK, Muscle.BICEPS)

private fun Parts.vsBall(at: V, radius: Float, color: Color) = add(at, at, radius, radius, color)
private fun Parts.vsBand(a: V, b: V) = add(a, b, 0.012f, 0.012f, VS_BAND_COLOR)

private val VS_HANG = hanging(Grip.DUMBBELL)
private val VS_FIST = hanging(Grip.FIST)
private val VS_HAMMER = arms(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(0f, 0f, 1f), V(0f, 0f, -1f))
private val VS_CURLED = arms(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(1f, 0f, 0f), V(0f, 0f, -1f))
private val VS_CLOSE = arms(V(0.08f, -1f, 0.05f), V(0.06f, 0.85f, 0.5f), V(1f, 0f, 0f), V(0f, 0f, -1f))
private val VS_BAND_CURLED = arms(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(1f, 0f, 0f), V(0f, 0f, -1f), Grip.FIST)
private val VS_BAND_HANG = arms(V(0.14f, -1f, 0.04f), V(0.12f, -1f, 0.06f), V(1f, 0f, 0f), V(0f, 0f, -1f), Grip.FIST)

private fun standing(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.85f, 0f), height = 0.6f, zoom = 3.7f, start = 1.2f, swing = 0.8f, props = props)

// --- Pull-ups ---

/** [count] reps, each from the [low] pose up to the [high] one and back, held for a moment at the top. */
private fun reps(count: Int, low: Body, high: Body): List<Pair<Float, Body>> = (0 until count).flatMap { i ->
    val t = i / count.toFloat()
    val step = 1f / count
    listOf(t to low, t + 0.1f * step to low, t + 0.5f * step to high, t + 0.7f * step to high, t + 0.95f * step to low)
}

/** [base] with its body moved [dx] along the bar; the hands stay where they are. */
private fun shifted(base: Body, dx: Float) = Body(
    base.neck + V(dx, 0f, 0f), base.hip + V(dx, 0f, 0f), base.front, base.head + V(dx, 0f, 0f), base.arms, base.legs,
    hips = base.hips, resting = base.resting,
)

/** [base] with the hand on [overSide] overhand and the other underhand. */
private fun mixedGrip(base: Body, overSide: Float) = Body(
    base.neck, base.hip, base.front, base.head,
    arms = { side, shoulder -> base.arms(side, shoulder).let { Arm(it.hand, it.pole, if (side == overSide) Grip.OVER else Grip.UNDER, it.line) } },
    legs = base.legs, hips = base.hips, resting = base.resting,
)

/** Up to the bar, over to the right hand, back to the middle and over to the left hand, and down. */
private val aroundTheWorldPullUp = run {
    fun at(rise: Float) = onTheBar(0.44f, Grip.OVER, 0.7f, 0.15f, rise)
    val hang = at(0f)
    val top = at(1f)
    pulling(
        10f,
        listOf(
            0f to hang, 0.05f to hang, 0.2f to top, 0.3f to shifted(top, -0.2f), 0.42f to top, 0.56f to shifted(top, 0.2f), 0.68f to top, 0.78f to top, 0.92f to hang,
        ),
    )
}

/** Pulling up with one hand over and one under; the hands change over for the next rep. */
private val switchGripPullUp = run {
    fun at(rise: Float, over: Float) = mixedGrip(onTheBar(0.2f, Grip.OVER, 0.4f, 0.3f, rise), over)
    val keys = (0 until 3).flatMap { i ->
        val over = if (i % 2 == 0) 1f else -1f
        val t = i / 3f
        listOf(t to at(0f, over), t + 0.03f to at(0f, over), t + 0.16f to at(1f, over), t + 0.22f to at(1f, over), t + 0.3f to at(0f, over))
    }
    pulling(11f, keys)
}

private fun wide(rise: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise)

/** The bottom half of the pull-up, seven times. */
private val pullUp7Low = pulling(10f, reps(3, wide(0f), wide(0.5f)))

/** The top half of the pull-up, seven times. */
private val pullUp7High = pulling(10f, reps(3, wide(0.5f), wide(1f)))

/** Seven full pull-ups. */
private val pullUp7Full = pulling(10f, reps(3, wide(0f), wide(1f)))

/** A close underhand chin-up with the legs crossed behind. */
private val entmansChinUp = run {
    fun at(rise: Float) = onTheBar(0.12f, Grip.UNDER, 0.2f, 0.5f, rise, pike = -0.6f)
    pulling(10f, reps(3, at(0f), at(1f)))
}

/** A kipping pull-up: the legs swing behind, then kick forward to throw the body up to the bar. */
private fun kipping(apart: Float, grip: Grip, wideArms: Float, forward: Float): Scene {
    fun at(rise: Float, pike: Float) = onTheBar(apart, grip, wideArms, forward, rise, pike = pike)
    val keys = (0 until 3).flatMap { i ->
        val t = i / 3f
        listOf(
            t to at(0f, 0f), t + 0.04f to at(0f, -1f), t + 0.1f to at(0.45f, 0.6f), t + 0.15f to at(1f, 0.2f),
            t + 0.2f to at(1f, 0f), t + 0.3f to at(0f, 0f),
        )
    }
    return pulling(9f, keys)
}

private val zipKipPullUp = kipping(0.4f, Grip.OVER, 0.6f, 0.1f)
private val zipKipChinUp = kipping(0.2f, Grip.UNDER, 0.25f, 0.5f)

// --- Standing curls ---

/** One dumbbell curled with the palm facing in while the other hangs; then the other, over and over. */
private val altHammerCurl = run {
    fun on(left: (Float, V) -> Arm, right: (Float, V) -> Arm) = upright(V(0f, 0.89f, 0f), arms = each(left, right), legs = feet(0.13f))
    val down = on(VS_HANG, VS_HANG)
    val left = on(VS_HAMMER, VS_HANG)
    val right = on(VS_HANG, VS_HAMMER)
    standing(
        VS_BICEPS, 8f,
        listOf(0f to down, 0.08f to left, 0.17f to left, 0.27f to down, 0.35f to right, 0.44f to right, 0.54f to down, 0.62f to left, 0.71f to left, 0.8f to down, 0.86f to right, 0.93f to right),
    )
}

/** Both dumbbells curled with the elbows held tight against the body. */
private val closeBodyCurl = run {
    val closed = arms(V(0.08f, -1f, 0.02f), V(0.08f, -1f, 0.08f), V(1f, 0f, 0f), V(0f, 0f, -1f))
    val down = upright(V(0f, 0.89f, 0f), arms = closed, legs = feet(0.13f))
    val up = upright(V(0f, 0.89f, 0f), arms = VS_CLOSE, legs = feet(0.13f))
    standing(VS_BICEPS, 6f, listOf(0f to down, 0.08f to down, 0.3f to up, 0.42f to up, 0.7f to down))
}

/** Standing on a band with the feet apart and curling its ends. */
private val bandBicepCurl = run {
    val down = upright(V(0f, 0.89f, 0f), arms = VS_BAND_HANG, legs = feet(0.13f))
    val up = upright(V(0f, 0.89f, 0f), arms = VS_BAND_CURLED, legs = feet(0.13f))
    standing(VS_BICEPS, 6f, listOf(0f to down, 0.08f to down, 0.3f to up, 0.42f to up, 0.7f to down)) { _, body ->
        listOf(1f, -1f).forEach { side ->
            val hand = body.arms(side, body.neck + V(side * 0.2f, -0.03f, 0f)).hand
            vsBand(V(side * 0.13f, 0.03f, 0f), hand)
        }
    }
}

// --- Seated curls ---

/** Seated on a stability ball with one foot lifted off the floor, curling both dumbbells; then the other foot. */
private fun balanceCurl(period: Float, curls: Int): Scene {
    fun on(lifted: Float, arms: (Float, V) -> Arm) = upright(
        V(0f, 0.62f, -0.05f), arms = arms,
        legs = { side, _ ->
            if (side == lifted) Leg(V(side * 0.13f, 0.3f, 0.52f), V(0f, 1f, 0.2f), V(0f, -0.09f, 0.05f))
            else Leg(V(side * 0.13f, 0.08f, 0.45f), V(0f, 1f, 0.2f), V(0f, -0.035f, 0.13f))
        },
    )
    val step = 1f / curls
    val one = (0 until curls).flatMap { i ->
        val t = i * step
        listOf(t to on(1f, VS_HANG), t + 0.35f * step to on(1f, VS_CURLED), t + 0.6f * step to on(1f, VS_CURLED))
    }
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    return keyed(
        setOf(Muscle.BICEPS, Muscle.ABS), period, keys,
        target = V(0f, 0.7f, 0f), height = 0.7f, zoom = 3.4f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> vsBall(V(0f, VS_BIG, -0.05f), VS_BIG, VS_BIG_COLOR) }
}

private val balanceDumbbellCurl = balanceCurl(10f, 2)
private val highRepBalanceCurl = balanceCurl(14f, 4)

/** Sitting on the floor with the legs out and a band under the feet, curling it. */
private val romanBandCurl = run {
    fun seated(amount: Float) = upright(
        V(0f, 0.1f, -0.1f), lean = 0f,
        arms = { side, shoulder ->
            val down = V(side * 0.18f, 0.22f, 0.4f)
            val up = shoulder + V(side * 0.04f, -0.03f, 0.2f)
            Arm(mix(down, up, amount), V(side * 0.2f, -1f, -0.4f), Grip.FIST, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.12f, 0.08f, 0.7f), V(0f, 1f, 0f), V(0f, 0.12f, 0.03f)) },
    )
    val down = seated(0f)
    val up = seated(1f)
    keyed(
        VS_BICEPS, 6f, listOf(0f to down, 0.08f to down, 0.3f to up, 0.42f to up, 0.7f to down),
        target = V(0f, 0.4f, 0.3f), height = 0.7f, zoom = 3.6f, start = 1.4f, swing = 0.7f,
    ) { _, body ->
        listOf(1f, -1f).forEach { side ->
            val hand = body.arms(side, body.neck + V(side * 0.2f, -0.03f, 0f)).hand
            vsBand(V(side * 0.12f, 0.08f, 0.7f), hand)
        }
    }
}

/** Sitting on the floor with the legs wide and a band round the feet: rowing it to the ribs while the trunk twists. */
private val wideLegRowTwist = run {
    fun seated(lean: Float, twist: Float, amount: Float) = upright(
        V(0f, 0.1f, -0.1f), lean = lean, twist = twist,
        arms = { side, shoulder ->
            val reach = shoulder + V(side * 0.0f, -0.3f, 0.5f)
            val pulled = shoulder + V(side * 0.03f, -0.22f, 0.05f)
            Arm(mix(reach, pulled, amount), V(side * 0.5f, -0.2f, -1f), Grip.FIST, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.38f, 0.08f, 0.7f), V(0f, 1f, 0f), V(side * 0.05f, 0.12f, 0.03f)) },
    )
    val out = seated(18f, 0f, 0f)
    val rowLeft = seated(-6f, 28f, 1f)
    val rowRight = seated(-6f, -28f, 1f)
    keyed(
        VS_BACK, 8f,
        listOf(0f to out, 0.1f to out, 0.25f to rowLeft, 0.35f to rowLeft, 0.5f to out, 0.6f to out, 0.75f to rowRight, 0.85f to rowRight, 0.95f to out),
        target = V(0f, 0.4f, 0.2f), height = 0.7f, zoom = 3.4f, start = 1.4f, swing = 0.7f,
    ) { _, body ->
        listOf(1f, -1f).forEach { side ->
            val hand = body.arms(side, body.neck + V(side * 0.2f, -0.03f, 0f)).hand
            vsBand(V(side * 0.38f, 0.08f, 0.7f), hand)
        }
    }
}

// --- Over a ball ---

/** Kneeling behind a stability ball with the upper arms resting on top of it, curling the dumbbells to the shoulders. */
private val ballPreacher = run {
    val ballZ = 0.55f
    fun kneeling(amount: Float) = upright(
        V(0f, 0.46f, -0.2f), lean = 55f,
        arms = { side, _ ->
            val down = V(side * 0.14f, 0.42f, ballZ + 0.2f)
            val up = V(side * 0.14f, 0.78f, ballZ - 0.2f)
            Arm(mix(down, up, amount), V(0f, 1f, 0f), Grip.DUMBBELL, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.1f, 0.1f, -0.6f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    val down = kneeling(0f)
    val up = kneeling(1f)
    keyed(
        VS_BICEPS, 6f, listOf(0f to down, 0.08f to down, 0.32f to up, 0.44f to up, 0.72f to down),
        target = V(0f, 0.45f, 0.15f), height = 0.7f, zoom = 3.4f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> vsBall(V(0f, VS_BIG, ballZ), VS_BIG, VS_BIG_COLOR) }
}

/** Bent forward with one hand on a stability ball, rowing a dumbbell with the other arm, then switching. */
private val stabilityBallLawnmower = run {
    val ballZ = 0.62f
    fun bent(rowSide: Float, amount: Float) = upright(
        V(0f, 0.75f, -0.1f), lean = 60f,
        arms = { side, shoulder ->
            if (side == rowSide) {
                val hand = shoulder + mix(V(0f, -0.55f, 0.12f), V(0.03f, -0.28f, -0.12f), amount)
                Arm(hand, V(side * 0.3f, 0.3f, -1f), Grip.DUMBBELL, V(0f, 0f, 1f))
            } else Arm(V(side * 0.12f, 2f * VS_BIG + PALM, ballZ), V(side * 0.6f, 0.4f, -0.7f), Grip.FLOOR, V(side * 0.1f, 0f, 1f))
        },
        legs = legs(foot(0.12f, 0.3f, 0.05f), tiptoe(-0.12f, -0.45f, 0.1f)),
    )
    val one = listOf(0f to 0f, 0.1f to 0f, 0.25f to 1f, 0.35f to 1f, 0.5f to 0f, 0.62f to 0f, 0.74f to 1f, 0.84f to 1f, 0.96f to 0f)
    val keys = one.map { it.first * 0.5f to bent(1f, it.second) } + one.map { 0.5f + it.first * 0.5f to bent(-1f, it.second) }
    keyed(
        VS_BACK, 9f, keys,
        target = V(0f, 0.65f, 0.15f), height = 0.9f, zoom = 3.2f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> vsBall(V(0f, VS_BIG, ballZ), VS_BIG, VS_BIG_COLOR) }
}

/** Lying across a stability ball with the hips up, a dumbbell held in both hands: straight arms go from over the chest to behind the head, and back. */
private val straightArmPullover = run {
    val hipY = 0.58f
    fun lying(amount: Float) = Body(
        neck = V(0f, hipY + 0.08f, -0.5f), hip = V(0f, hipY, 0f), front = V(0f, 1f, 0f), head = V(0f, hipY + 0.02f, -0.72f),
        arms = { side, shoulder ->
            val over = V(side * 0.05f, hipY + 0.75f, -0.5f)
            val behind = V(side * 0.05f, hipY + 0.2f, -1.05f)
            Arm(mix(over, behind, amount), V(0f, 1f, 0f), Grip.DUMBBELL, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.22f, 0.08f, 0.42f), V(0f, 1f, 0.2f), V(0f, -0.035f, 0.13f)) },
    )
    val over = lying(0f)
    val behind = lying(1f)
    keyed(
        setOf(Muscle.BACK, Muscle.CHEST), 7f,
        listOf(0f to over, 0.08f to over, 0.35f to behind, 0.45f to behind, 0.75f to over),
        target = V(0f, 0.6f, -0.3f), height = 0.7f, zoom = 3.6f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> vsBall(V(0f, VS_BIG, -0.42f), VS_BIG, VS_BIG_COLOR) }
}

// --- Renegade work in a plank ---

/**
 * In a plank with one hand holding the floor, a dumbbell is rowed or curled with the other, then the sides change.
 * The supporting hand is on a medicine ball when [onBall], and on a dumbbell otherwise.
 */
private fun renegade(row: Boolean, onBall: Boolean, curlLine: V, feetApart: Float = 0.09f, period: Float = 9f): Scene {
    val lift = 2f * VS_MED
    fun support(side: Float) = if (onBall) Arm(V(side * 0.2f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
    else Arm(V(side * 0.2f, 0.08f, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.DUMBBELL, V(0f, 0f, 1f))
    val base = plank(0.62f, apart = 0.2f, feetApart = feetApart)
    fun active(side: Float, amount: Float) = Body(
        base.neck, base.hip, base.front, base.head,
        arms = { s, _ ->
            if (s != side) support(s)
            else if (row) Arm(mix(V(s * 0.2f, 0.08f, 0.47f), V(s * 0.2f, 0.4f, 0.08f), amount), V(s * 0.3f, 1f, -1f), Grip.DUMBBELL, V(0f, 0f, 1f))
            else Arm(mix(V(s * 0.2f, 0.08f, 0.47f), V(s * 0.2f, 0.55f, 0.58f), amount), V(s * 0.2f, -0.2f, -1f), Grip.DUMBBELL, curlLine)
        },
        legs = base.legs,
    )
    val one = listOf(0f to 0f, 0.08f to 0f, 0.2f to 1f, 0.3f to 1f, 0.4f to 0f, 0.5f to 0f, 0.6f to 1f, 0.7f to 1f, 0.8f to 0f, 0.9f to 0f)
    val keys = one.map { it.first * 0.46f to active(1f, it.second) } + listOf(0.46f to active(1f, 0f)) +
        listOf(0.54f to active(-1f, 0f)) + one.map { 0.54f + it.first * 0.46f to active(-1f, it.second) }
    return keyed(
        setOf(Muscle.BICEPS, Muscle.BACK, Muscle.ABS), period, keys.sortedBy { it.first }.distinctBy { it.first },
        target = V(0f, 0.4f, 0.05f), height = 0.8f, zoom = 3.8f, start = 1.2f, swing = 0.7f,
    ) { x, _ ->
        if (onBall) {
            val towards = ((x - 0.46f) / 0.08f).coerceIn(0f, 1f)
            vsBall(V(-0.2f + 0.4f * towards, VS_MED, 0.47f), VS_MED, VS_MED_COLOR)
        }
    }
}

private val medBallRenegadeRow = renegade(row = true, onBall = true, curlLine = V(0f, 0f, 1f))
private val medBallRenegadeCurl = renegade(row = false, onBall = true, curlLine = V(1f, 0f, 0f))
private val renegadeRomanCurl = renegade(row = false, onBall = false, curlLine = V(1f, 0f, 0f), feetApart = 0.2f)
private val renegadeHammerCurl = renegade(row = false, onBall = false, curlLine = V(0f, 0f, 1f))

internal val x2VSculptScenes = mapOf(
    "Around the World Pull-Up" to aroundTheWorldPullUp,
    "Alt Hammer Curl" to altHammerCurl,
    "Med Ball Renegade Row" to medBallRenegadeRow,
    "Band Bicep Curl" to bandBicepCurl,
    "Pull-Up X" to x2ChestBackBalanceScenes.getValue("Pull-Up X"),
    "Med Ball Renegade Curl" to medBallRenegadeCurl,
    "Wide Leg Row Twist" to wideLegRowTwist,
    "Balance Dumbbell Curl" to balanceDumbbellCurl,
    "Switch Grip Pull-Up" to switchGripPullUp,
    "Roman Band Curl" to romanBandCurl,
    "21 Pull-Up, 7 Low" to pullUp7Low,
    "21 Pull-Up, 7 High" to pullUp7High,
    "21 Pull-Up, 7 Full-Range" to pullUp7Full,
    "Entman's Chin-Up" to entmansChinUp,
    "Ball Preacher" to ballPreacher,
    "Stability Ball Lawnmower" to stabilityBallLawnmower,
    "Renegade Roman Curl" to renegadeRomanCurl,
    "Zip Kip Pull-Up" to zipKipPullUp,
    "High-Rep Balance Curl" to highRepBalanceCurl,
    "Straight Arm Pullover" to straightArmPullover,
    "Renegade Hammer Curl" to renegadeHammerCurl,
    "Zip Kip Chin-Up" to zipKipChinUp,
    "Close Body Curl" to closeBodyCurl,
    "Cross Fugly Pull-Up" to x2BaseBackScenes.getValue("Kippy Cross Fugly Pull"),
)
