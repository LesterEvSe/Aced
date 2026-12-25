package app.aced.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.aced.R

/** A screen below a tab: a Back button, a title and a list. */
@Composable
fun SubScreen(title: String, navigator: Navigator, hasBack: Boolean = true, content: LazyListScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        TopBar(title, navigator, hasBack)

        LazyColumn(
            contentPadding = PaddingValues(Sizes.margin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

@Composable
fun TopBar(title: String, navigator: Navigator, hasBack: Boolean = true) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .heightIn(min = Sizes.button + 8.dp)
            .padding(start = if (hasBack) 8.dp else Sizes.margin, end = Sizes.margin, top = 8.dp),
    ) {
        if (hasBack) {
            IconAction(R.drawable.ic_back, R.string.back, navigator::back)
        }

        Heading(title, style = Type.sectionTitle)
    }
}
