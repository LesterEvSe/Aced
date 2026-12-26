package app.aced.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.aced.R
import app.aced.core.learning.Letter

// Everything about the look is here, see docs/design.md. No screen has its own colour or font.

/** The names of docs/design.md. There is only a dark theme. */
object Colors {
    val ground = Color(0xFF0A1411)
    val bar = Color(0xFF0E1B17)
    val surface = Color(0xFF13231E)
    val line = Color(0xFF213B33)
    val lagoon = Color(0xFF0A3F34)
    val main = Color(0xFF0C5E4C)
    val accent = Color(0xFF4DB592)
    val bright = Color(0xFF62C09B)
    val text = Color(0xFFD3D6C8)
    val strongText = Color(0xFFE8E9DC)
    val quietText = Color(0xFF97A698)
    val quietOnLagoon = Color(0xFFA6C2AF)
    val keyText = Color(0xFFCDE8CB)
    val keyBack = Color(0xFF114C3C)
    val ukrainian = Color(0xFF8FBD9C)
    val wrong = Color(0xFFE39A8E)
    val wrongBack = Color(0xFF33191A)
    val correct = Color(0xFFB4C96F)
    val correctBack = Color(0xFF262E14)
    val attention = Color(0xFFD6BC84)
    val attentionBack = Color(0xFF322A16)

    val quietOutline = Color(0xFF196655)
    val emptyGoalCell = Color(0xFF2C7564)
    val comingDay = Color(0xFF2A4A41)
    val lagoonLine = Color(0xFF155346)
    val switchOn = Color(0xFF1F8E6E)
    val switchOff = Color(0xFF2F4A42)

    // The four levels of solved tasks per day.
    val noTasks = Color(0xFF1A2C26)
    val fewTasks = Color(0xFF114C3C)
    val someTasks = Color(0xFF18785D)
    val manyTasks = Color(0xFF22A880)
    val mostTasks = Color(0xFF3DF2B0)
}

/** The colour of a day by the number of its solved tasks: 0, 1-9, 10-29, 30-59, 60 or more. */
fun solvedColor(solved: Int): Color = when {
    solved == 0 -> Colors.noTasks
    solved < 10 -> Colors.fewTasks
    solved < 30 -> Colors.someTasks
    solved < 60 -> Colors.manyTasks
    else -> Colors.mostTasks
}

data class GradeColors(val text: Color, val back: Color)

fun gradeColors(letter: Letter): GradeColors = when (letter) {
    Letter.A_PLUS -> GradeColors(Color(0xFF0A1411), Color(0xFF7FD48A))
    Letter.A -> GradeColors(Color(0xFF7FD48A), Color(0xFF14361F))
    Letter.B -> GradeColors(Color(0xFFB9CF74), Color(0xFF29321A))
    Letter.C -> GradeColors(Color(0xFFDCC872), Color(0xFF343017))
    Letter.D -> GradeColors(Color(0xFFE0AE70), Color(0xFF382913))
    Letter.E -> GradeColors(Color(0xFFE09A78), Color(0xFF392116))
    Letter.FX -> GradeColors(Color(0xFFE39A8E), Color(0xFF33191A))
    Letter.F -> GradeColors(Color(0xFFF2BDB4), Color(0xFF5C2529))
}

object Sizes {
    val margin = 20.dp
    val cardSpace = 16.dp
    val sectionSpace = 26.dp
    val pageSectionSpace = 36.dp

    val mainButton = 56.dp
    val button = 48.dp
    val touch = 44.dp

    val buttonCorner = 12.dp
    val cardCorner = 14.dp
    val smallCorner = 8.dp
    val highlightCorner = 3.dp
}

/** Both fonts are variable: one file has all weights. */
@OptIn(ExperimentalTextApi::class)
private fun variableFont(resource: Int, weight: FontWeight) =
    Font(resource, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

private fun family(resource: Int) = FontFamily(
    variableFont(resource, FontWeight.Normal),
    variableFont(resource, FontWeight.Medium),
    variableFont(resource, FontWeight.SemiBold),
    variableFont(resource, FontWeight.Bold),
)

private val onest = family(R.font.onest)
private val literata = family(R.font.literata)

private fun sans(size: Int, weight: FontWeight = FontWeight.Normal, lineHeight: Double = 1.45) =
    TextStyle(fontFamily = onest, fontSize = size.sp, fontWeight = weight, lineHeight = lineHeight.em)

private fun serif(size: Int) =
    TextStyle(fontFamily = literata, fontSize = size.sp, lineHeight = 1.5.em)

/** Sans-serif is the interface and explanations, serif is English sentences and word lists. */
object Type {
    val todayNumber = sans(76, FontWeight.Bold, 1.0)
    val todayGoal = sans(30, FontWeight.Medium, 1.1)
    val totalNumber = sans(30, FontWeight.Bold, 1.1)
    val pageTitle = sans(32, FontWeight.Bold, 1.15)
    val screenTitle = sans(26, FontWeight.Bold, 1.15)
    val taskTitle = sans(22, FontWeight.Bold, 1.25)
    val sectionTitle = sans(21, FontWeight.Bold, 1.25)
    val heading = sans(18, FontWeight.Bold, 1.3)
    val cardTitle = sans(17, FontWeight.SemiBold, 1.3)
    val pageText = sans(17, lineHeight = 1.55)
    val button = sans(16, FontWeight.SemiBold, 1.3)
    val mainButton = sans(17, FontWeight.SemiBold, 1.3)
    val text = sans(16)
    val note = sans(15)
    val label = sans(13)
    val axis = sans(12, lineHeight = 1.0)
    val smallMark = sans(13, FontWeight.SemiBold, 1.3)
    val keyWord = sans(16, FontWeight.Bold, 1.3).copy(letterSpacing = 1.sp)

    val exercise = serif(20)
    val example = serif(18)
    val wordList = serif(16)
    val table = serif(15)
}

private val colorScheme = darkColorScheme(
    primary = Colors.accent,
    onPrimary = Colors.strongText,
    primaryContainer = Colors.keyBack,
    onPrimaryContainer = Colors.strongText,
    surfaceContainerHighest = Colors.surface,
    background = Colors.ground,
    onBackground = Colors.text,
    surface = Colors.ground,
    onSurface = Colors.text,
    onSurfaceVariant = Colors.quietText,
    surfaceContainer = Colors.bar,
    outlineVariant = Colors.line,
    error = Colors.wrong,
)

private val typography = Typography(
    bodyLarge = Type.text,
    bodyMedium = Type.note,
    labelLarge = Type.button,
    labelMedium = sans(12, FontWeight.Medium, 1.3),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme, typography = typography, content = content)
}
