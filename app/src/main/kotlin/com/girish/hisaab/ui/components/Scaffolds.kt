package com.girish.hisaab.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.girish.hisaab.R
import com.girish.hisaab.ui.theme.HisaabTheme

private val BAR_HEIGHT = 56.dp

/** Title bar plus content, with the screen padding every page shares. */
@Composable
fun ScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().statusBarsPadding().padding(horizontal = HisaabTheme.spacing.screen)) {
        Row(Modifier.fillMaxWidth().heightIn(min = BAR_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) AppIconButton(R.drawable.ic_arrow_back, stringResource(R.string.action_back), onBack)
            Text(
                title,
                Modifier.weight(1f).semantics { heading() },
                color = HisaabTheme.colors.textPrimary,
                style = HisaabTheme.type.title,
            )
            actions()
        }
        content()
    }
}

/** The bottom sheet every quick task opens in. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheetScaffold(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = HisaabTheme.shapes.sheet,
        containerColor = HisaabTheme.colors.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HisaabTheme.spacing.screen)
                .padding(bottom = HisaabTheme.spacing.xl)
                .navigationBarsPadding()
                .imePadding(),
            content = content,
        )
    }
}
