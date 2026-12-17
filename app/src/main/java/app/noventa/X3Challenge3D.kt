package app.noventa

/* P90X3 The Challenge: pull-ups and push-ups in pairs, drawn by the figures they share with older sessions; and the last set. */

/** The burnout that ends most sessions: the hardest move of the session done flat out, shown as a sprint on the spot. */
private val burnout = x3Stand(X3_PLYO + Muscle.ABS, 0.9f, evenly(x3Stride(true, 0.03f, 0.6f, 15f), x3Stride(false, 0.03f, 0.6f, 15f)), start = 0.8f)

internal val x3ChallengeScenes: Map<String, Scene> = mapOf("Burnout" to burnout)
