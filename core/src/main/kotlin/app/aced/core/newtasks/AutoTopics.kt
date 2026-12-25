package app.aced.core.newtasks

import app.aced.core.content.Topic
import app.aced.core.learning.Overview

private const val MOST_TOPICS = 3

/**
 * The topics for the mode "Auto": the weakest open ones that need new tasks.
 * If none needs them, the weakest open topic. Empty only if no topic is open.
 */
fun chooseAutoTopics(overview: Overview): List<Topic> {
    val inNeed = overview.topics.filter { it.isOpen && it.needsNewTasks }

    if (inNeed.isEmpty()) {
        return listOfNotNull(overview.weakestOpen?.topic)
    }

    val weakest = inNeed.sortedBy { it.strength }.take(MOST_TOPICS)

    return weakest.map { it.topic }
}
