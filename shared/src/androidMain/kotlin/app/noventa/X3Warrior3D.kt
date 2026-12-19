package app.noventa

/* P90X3 The Warrior in three dimensions. The figure looks towards +z; side +1 is its left. */

/** A plank near the floor, the legs bent upwards at the knee if they have to. */
internal fun lowPlank() = plank(0.34f).withLegs { side, _ -> Leg(V(side * 0.09f, 0.13f, TOES - 0.2f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f)) }

private val WARRIOR_PUSH = X3_PUSH + X3_CORE

private val FOREARMS: (Float, V) -> Arm = { side, shoulder ->
    Arm(V(side * 0.2f, PALM, shoulder.z + 0.31f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
}

private fun handsAt(z: Float, apart: Float = 0.29f, lift: Float = 0f): (Float, V) -> Arm =
    { side, _ -> Arm(V(side * apart, PALM + lift, z), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) }

/** From the forearms up on to the hands, one arm at a time, and back down. */
private val plankSphinxPushUps = run {
    fun at(height: Float, left: Boolean, right: Boolean): Body = plank(
        height,
        arms = { side, shoulder ->
            val up = if (side > 0) left else right
            if (up) Arm(V(side * 0.2f, PALM, 0.62f), V(side * 0.2f, 0.2f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) else FOREARMS(side, shoulder)
        },
    )
    val down = at(0.37f, false, false)
    x3Floor(WARRIOR_PUSH, 6f, evenly(down, at(0.5f, true, false), at(0.6f, true, true), at(0.5f, false, true), down), start = 1.2f)
}

/** Skating from one foot to the other, low, the free leg crossing behind and the arms swinging across. */
private val speedSkater = run {
    fun on(side: Float, x: Float): Body = upright(
        V(x, 0.7f, 0.02f), lean = 28f,
        arms = if (side > 0) each(arms(V(0.3f, -0.4f, -0.8f), V(0.1f, -0.9f, -0.4f), grip = Grip.FIST), arms(V(0.3f, -0.6f, 0.7f), V(0.2f, -0.7f, 0.65f), grip = Grip.FIST))
        else each(arms(V(0.3f, -0.6f, 0.7f), V(0.2f, -0.7f, 0.65f), grip = Grip.FIST), arms(V(0.3f, -0.4f, -0.8f), V(0.1f, -0.9f, -0.4f), grip = Grip.FIST)),
        legs = { s, _ -> if (s == side) foot(x, 0f, 0.05f) else tiptoe(x - side * 0.4f, -0.3f, 0.04f, 0.1f).let { Leg(it.ankle, V(0f, -0.2f, 1f), it.toe) } },
    )
    x3Stand(X3_LEGS, 2.4f, evenly(on(1f, 0.35f), on(-1f, -0.35f)), start = 0.5f)
}

/** The pike of a down dog on straight arms and legs; the knee can be brought in under the chest. */
internal fun downDog(knee: Float, left: Boolean): Body {
    val hip = V(0f, 0.75f, -0.1f)
    val up = V(0f, -0.6f, 0.8f)
    val neck = hip + up * TORSO
    val front = V(0f, -0.8f, -0.6f)
    return Body(
        neck, hip, front, neck + V(0f, -0.15f, 0.12f),
        arms = handsAt(0.62f, 0.25f),
        legs = { side, _ ->
            val straight = Leg(V(side * 0.1f, 0.13f, -0.55f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f))
            if ((side > 0) == left) Leg(mix(straight.ankle, V(side * 0.1f, 0.18f, -0.25f), knee), V(0f, -0.2f, 1f), V(0f, -0.1f, 0.05f)) else straight
        },
    )
}

private val downDogCrunches = run {
    x3Floor(X3_CORE + X3_PUSH, 5f, listOf(0f to downDog(0f, true), 0.12f to downDog(0f, true), 0.3f to downDog(1f, true), 0.45f to downDog(0f, true), 0.6f to downDog(1f, false), 0.78f to downDog(0f, true)), start = 1.2f)
}

/** A deep side lunge, then up in a jump with the arms thrown up in a shooting motion. */
private val sideLungeJumpShot = run {
    fun lunge(side: Float): Body = upright(
        V(side * 0.35f, 0.55f, 0f), lean = 15f, arms = clasped,
        legs = { s, _ -> if (s == side) foot(side * 0.6f, 0f, 1.5f) else Leg(V(-side * 0.1f, 0.08f, 0f), V(0f, 0f, 1f), V(0f, -0.035f, 0.13f)) },
    )
    val air = upright(V(0f, 1.1f, 0f), arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.1f, 0.35f, 0f) })
    x3Stand(X3_PLYO, 4.5f, listOf(0f to lunge(1f), 0.12f to lunge(1f), 0.3f to air, 0.45f to lunge(-1f), 0.57f to lunge(-1f), 0.75f to air), start = 0.5f)
}

/** A push-up that goes down and up in stages, stopping at each "floor". */
private val elevatorPushUps = run {
    val top = plank(0.62f)
    x3Floor(WARRIOR_PUSH, 6f, listOf(0f to top, 0.08f to top, 0.2f to plank(0.43f), 0.28f to plank(0.43f), 0.4f to plank(0.24f), 0.5f to plank(0.24f), 0.6f to plank(0.43f), 0.68f to plank(0.43f), 0.8f to top), start = 0.5f)
}

/** Two uppercuts, then a sprawl to the floor and back up to the guard. */
private val doubleUppercutSprawls = run {
    val plankHigh = plank(0.6f)
    // Squatting with both hands on the floor in front of the feet, the knees forward and out.
    val crouch = upright(
        V(0f, 0.5f, -0.3f), lean = 55f,
        arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.3f), V(side * 0.6f, 0.2f, -1f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = feet(0.22f, 0f, 0.6f),
    )
    val guard = fighter()
    val leftUp = fighter(Strike.UPPERCUT, Strike.GUARD, -20f)
    val rightUp = fighter(Strike.GUARD, Strike.UPPERCUT, 10f)
    val keys = listOf(
        0f to guard, 0.06f to leftUp, 0.1f to leftUp, 0.15f to guard, 0.2f to rightUp, 0.24f to rightUp, 0.29f to guard,
        0.4f to crouch, 0.5f to plankHigh, 0.56f to plankHigh, 0.66f to crouch, 0.8f to guard,
    )
    fight(6f, x3BothSides(keys), start = 0.9f)
}

/** A hop on one leg down into a squat and up in a jump, the other leg held out behind. */
private val oneLegJumpSquats = run {
    fun squat(depth: Float): Body = upright(
        V(0.09f, mix(0.89f, 0.55f, depth), -0.2f * depth), lean = 40f * depth, arms = if (depth > 0.5f) X3_BACK else X3_FISTS,
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.08f, mix(0.5f, 0.4f, depth), mix(-0.4f, -0.8f, depth)), V(0f, -0.3f, 1f), V(0f, -0.08f, 0.06f))),
    )
    val air = upright(V(0.09f, 1.1f, 0f), arms = X3_OVERHEAD, legs = legs(x3Dangle(0.09f, 0.3f, 0f), Leg(V(-0.08f, 0.5f, -0.45f), V(0f, -0.3f, 1f), V(0f, -0.08f, 0.06f))))
    x3Stand(X3_PLYO, 4f, x3BothSides(listOf(0f to squat(0f), 0.1f to squat(1f), 0.22f to squat(1f), 0.36f to air, 0.5f to squat(1f), 0.7f to squat(0f))), start = 0.9f, swing = 0.8f)
}

/** A push-up with the fists turned so that the thumbs point to the ceiling. */
private val thumbsUpPushUp = run {
    fun at(height: Float) = plank(height, arms = { side, _ -> Arm(V(side * 0.25f, 0.06f, 0.47f), V(side * 0.4f, 0.25f, -0.7f), Grip.FIST, V(0f, 0f, 1f)) })
    x3Floor(WARRIOR_PUSH, 3.2f, listOf(0f to at(0.62f), 0.1f to at(0.62f), 0.45f to at(0.26f), 0.55f to at(0.26f), 0.9f to at(0.62f)), start = 0.5f)
}

/** An elbow strike, an elbow over the top, a sprawl. */
private val elbowOverTheTopSprawl = run {
    val low = lowPlank()
    val crouch = upright(
        V(0f, 0.45f, -0.25f), lean = 60f,
        arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.3f), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> tiptoe(side * 0.12f, -0.1f, 0.06f) },
    )
    val keys = listOf(
        0f to fighter(), 0.12f to fighter(Strike.GUARD, Strike.ELBOW, 5f), 0.22f to fighter(), 0.32f to fighter(Strike.GUARD, Strike.ELBOW_DOWN, 15f),
        0.42f to fighter(), 0.54f to crouch, 0.58f to plank(0.62f), 0.62f to low, 0.68f to plank(0.62f), 0.72f to crouch, 0.86f to fighter(),
    )
    fight(6f, x3BothSides(keys), start = 0.9f)
}

/** The warrior squat: a wide squat with the arms out, dropping into a lunge to the side and back. */
private val warriorSquatLunges = run {
    val warrior = upright(V(0.15f, 0.62f, 0f), arms = X3_OUT, legs = { side, _ -> foot(side * 0.45f, 0f, 1.6f) })
    val lunge = upright(
        V(0.35f, 0.55f, 0f), lean = 10f, arms = X3_OUT,
        legs = { s, _ -> if (s > 0) foot(0.6f, 0f, 1.5f) else Leg(V(-0.1f, 0.08f, 0f), V(0f, 0f, 1f), V(0f, -0.035f, 0.13f)) },
    )
    x3Stand(X3_LEGS, 5f, x3BothSides(listOf(0f to warrior, 0.15f to warrior, 0.4f to lunge, 0.6f to lunge, 0.85f to warrior)), start = 0.5f, swing = 0.9f)
}

/** Down from standing to a push-up, a jump back to the hands and a jump in the air. */
private val superBurpee = run {
    val crouch = upright(
        V(0f, 0.5f, -0.28f), lean = 70f,
        arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.34f), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> tiptoe(side * 0.12f, -0.1f, 0.06f) },
    )
    val jump = upright(V(0f, 1.15f, 0f), arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.1f, 0.3f, 0f) })
    val keys = listOf(
        0f to upright(V(0f, 0.89f, 0f), arms = X3_FISTS, legs = feet(0.12f)), 0.1f to crouch, 0.2f to plank(0.62f), 0.3f to plank(0.24f), 0.4f to plank(0.62f),
        0.5f to crouch, 0.6f to jump, 0.72f to crouch, 0.85f to upright(V(0f, 0.89f, 0f), arms = X3_FISTS, legs = feet(0.12f)),
    )
    keyed(WARRIOR_PUSH + Muscle.LEGS, 8f, keys, target = V(0f, 0.6f, -0.1f), height = 1f, zoom = 3.8f, start = 1.2f)
}

/** Quick feet in a crouch, a drill: the feet tap in and out, then the body turns on a pivot. */
private val thinkDrills = run {
    fun at(spread: Float, turn: Float) = upright(
        V(0f, 0.55f, -0.15f), lean = 30f, twist = turn, arms = X3_FORWARD,
        legs = { side, _ -> tiptoe(side * spread, 0f, 0.04f, 0.25f) },
    )
    x3Stand(X3_PLYO, 2.5f, evenly(at(0.14f, 0f), at(0.3f, 0f), at(0.14f, 25f), at(0.3f, -25f)), start = 0.5f)
}

/** A deep wide squat with one hand on the floor between the feet and the other arm reaching up, like a climbing spider. */
private val spidermanSquats = run {
    fun at(left: Boolean): Body = upright(
        V(0f, 0.42f, -0.12f), lean = 25f, tilt = if (left) 12f else -12f,
        arms = if (left) each(arms(V(0.3f, -0.9f, 0.3f), V(0.1f, -1f, 0.2f), grip = Grip.FIST), arms(V(0.2f, 0.8f, 0.5f), V(0.1f, 1f, 0.3f), grip = Grip.FIST))
        else each(arms(V(0.2f, 0.8f, 0.5f), V(0.1f, 1f, 0.3f), grip = Grip.FIST), arms(V(0.3f, -0.9f, 0.3f), V(0.1f, -1f, 0.2f), grip = Grip.FIST)),
        legs = { side, _ -> foot(side * 0.3f, 0f, 0.9f) },
    )
    x3Stand(X3_LEGS, 4f, evenly(at(true), at(false)), start = 0.6f)
}

internal val x3WarriorScenes: Map<String, Scene> = mapOf(
    "Plank Sphinx Push-Ups" to plankSphinxPushUps,
    "Speed Skater" to speedSkater,
    "Down Dog Crunches" to downDogCrunches,
    "Side Lunge Jump Shot" to sideLungeJumpShot,
    "Elevator Push-Ups" to elevatorPushUps,
    "Double Uppercut, Sprawls" to doubleUppercutSprawls,
    "One Leg Jump Squats" to oneLegJumpSquats,
    "Thumbs-Up Push-Up" to thumbsUpPushUp,
    "Elbow, Over the Top Elbow, Sprawl" to elbowOverTheTopSprawl,
    "Warrior Squat Lunges" to warriorSquatLunges,
    "Super Burpee" to superBurpee,
    "Think Drills" to thinkDrills,
    "Spiderman Squats" to spidermanSquats,
)
