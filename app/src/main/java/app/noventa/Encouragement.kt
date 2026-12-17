package app.noventa

/** The figure with its fists crossed over the chest in an X, shown behind the message that opens a session. */
internal val encouragementScene: Scene = run {
    // The left arm goes over the right: its fist ends up at the right of the chest, a little nearer the front.
    val crossed: (Float, V) -> Arm = { side, shoulder ->
        Arm(shoulder + V(-side * 0.3f, -0.1f, if (side > 0) 0.3f else 0.22f), V(side, -0.7f, 0.1f), Grip.FIST, V(0f, 0f, 1f))
    }
    fun at(breath: Float) = upright(V(0f, 0.89f - breath, 0f), arms = crossed, legs = feet(0.13f, 0f, 0.05f))
    val rest = at(0f)
    x3Stand(emptySet(), 4f, listOf(0f to rest, 0.5f to at(0.012f)), start = 0.15f, swing = 0.35f, zoom = 3.4f)
}

internal const val ENCOURAGEMENT = "Do your best"
