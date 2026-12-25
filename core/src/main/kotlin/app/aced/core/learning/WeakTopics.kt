package app.aced.core.learning

import kotlin.random.Random

/**
 * Draws a topic for every place and takes its next task, so weak topics get more places.
 * [tasks] are in the order in which they should be used.
 */
internal fun chooseWeak(
    places: Int,
    tasks: List<TaskInfo>,
    strengths: Map<String, Double>,
    random: Random,
): List<TaskInfo> {
    val left = tasks.groupBy { it.topic }.mapValues { ArrayDeque(it.value) }.toMutableMap()
    val chosen = mutableListOf<TaskInfo>()

    while (chosen.size < places && left.isNotEmpty()) {
        val topic = drawTopic(strengths.filterKeys { it in left }, random)
        val topicTasks = left.getValue(topic)

        chosen += topicTasks.removeFirst()

        if (topicTasks.isEmpty()) {
            left.remove(topic)
        }
    }

    return chosen
}

/** The chance of a topic is proportional to 1 - strength. [strengths] must not be empty. */
internal fun drawTopic(strengths: Map<String, Double>, random: Random): String {
    val weights = strengths.mapValues { (1 - it.value).coerceAtLeast(0.0) }
    val sum = weights.values.sum()

    if (sum == 0.0) return strengths.keys.random(random)

    var point = random.nextDouble() * sum

    for ((topic, weight) in weights) {
        if (point < weight) return topic

        point -= weight
    }

    // Only a rounding error of the computer can lead here.
    return weights.keys.last()
}
