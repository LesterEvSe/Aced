package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.LevelTestStatus
import app.aced.core.learning.LevelTestTopic
import app.aced.core.learning.TestKind
import app.aced.core.learning.TestResult
import app.aced.core.learning.TestSection

/** The grade of a test, what comes next, and the correct answers of each part or topic. Only a topic test is passed or not. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestSummary(result: TestResult, kind: TestKind, next: Int?) {
    val grade = result.grade

    if (grade == null) {
        Text(stringResource(R.string.no_grade))
    } else {
        val colors = gradeColors(grade.letter)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.semantics(mergeDescendants = true) { },
        ) {
            Mark(stringResource(R.string.grade, grade.letter.text, grade.percent), colors.text, colors.back)

            if (kind == TestKind.TOPIC) {
                val passed = if (result.isPassed) R.string.test_passed else R.string.test_not_passed

                Text(stringResource(passed), style = Type.heading)
            }
        }
    }

    Text(stringResource(R.string.score, result.correct, result.all))

    if (next != null) {
        Text(stringResource(next))
    }

    val heading = if (kind == TestKind.TOPIC) R.string.by_part else R.string.by_topic

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(heading))

        for (section in result.sections) {
            SectionRow(section)
            HorizontalDivider(color = Colors.line)
        }
    }
}

/** A section with mistakes stands out, and says so in words. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionRow(section: TestSection) {
    val mistakes = section.all - section.correct
    val score = stringResource(R.string.section_score, section.correct, section.all)

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { },
    ) {
        Text(section.title)

        if (mistakes == 0) {
            Note(score)
        } else {
            val words = pluralStringResource(R.plurals.mistake_count, mistakes, mistakes)

            Mark(stringResource(R.string.two_facts, score, words), Colors.attention, Colors.attentionBack)
        }
    }
}

/** Which topics are known, and which ones the path teaches first. */
@Composable
fun LevelTestSummary(status: LevelTestStatus) {
    val (known, others) = status.topics.partition { it.isKnown }

    Text(stringResource(R.string.level_known_count, known.size, status.topics.size))

    TopicList(R.string.level_first, R.string.level_first_note, others)
    TopicList(R.string.level_known, R.string.level_known_note, known)
}

@Composable
private fun TopicList(title: Int, note: Int, topics: List<LevelTestTopic>) {
    if (topics.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(stringResource(title))
        Note(stringResource(note))

        for (topic in topics) {
            val score = stringResource(R.string.section_score, topic.correct, topic.answered)

            Text(stringResource(R.string.two_facts, topic.topic.name, score))
            HorizontalDivider(color = Colors.line)
        }
    }
}
