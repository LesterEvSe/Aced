package app.aced.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.core.learning.TopicGrade

/** A short word on a coloured background, for example a grade or "needs tasks". */
@Composable
fun Mark(text: String, color: Color, back: Color) {
    Box(
        Modifier
            .background(back, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    ) {
        Text(text, color = color, style = Type.smallMark)
    }
}

/** For example "B 84" in the colours of this grade. */
@Composable
fun GradeMark(grade: TopicGrade.Graded) {
    val colors = gradeColors(grade.letter)

    Mark(stringResource(R.string.grade, grade.letter.text, grade.percent), colors.text, colors.back)
}

/** Something that the user should look at. */
@Composable
fun AttentionMark(text: String) {
    Mark(text, Colors.attention, Colors.attentionBack)
}

@Composable
fun FadingMark() {
    AttentionMark(stringResource(R.string.fading))
}

@Composable
fun NewMark() {
    Mark(stringResource(R.string.new_mark), Colors.strongText, Colors.main)
}

/** Marks and short notes side by side. What does not fit goes to the next line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        content()
    }
}
