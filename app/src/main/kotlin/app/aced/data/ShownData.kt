package app.aced.data

import app.aced.core.content.BookPlace
import app.aced.core.content.TheorySection
import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import app.aced.core.format.Question

/** The theory page of a topic. */
data class TopicTheory(
    val topic: Topic,
    /** Empty if the theory of this topic is not imported yet. */
    val sections: List<TheorySection>,
    /** At least one. [TopicPart.findSections] gives the sections of a part. */
    val parts: List<TopicPart>,
    /** Where the books explain this topic. */
    val places: List<BookPlace>,
)

/** An answer in the list of disputes. The user sees everything that is needed to decide. */
data class OpenDispute(
    val attemptId: Long,
    val question: Question,
    val answer: String,
    val correctAnswers: List<String>,
    val rule: String,
)

data class HiddenTask(val taskId: String, val question: Question)
