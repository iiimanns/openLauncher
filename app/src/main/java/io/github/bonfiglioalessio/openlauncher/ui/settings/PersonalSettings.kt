package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.components.DockStore
import io.github.bonfiglioalessio.openlauncher.ui.components.FrameShape
import io.github.bonfiglioalessio.openlauncher.ui.components.MAX_GREETING_LENGTH
import io.github.bonfiglioalessio.openlauncher.ui.components.SearchPillSize
import kotlin.math.roundToInt

/** Frame shape of the dock and the Quick button. */
@Composable
internal fun FrameShapeSetting() {
    val context = LocalContext.current
    DockStore.load(context)
    var show by remember { mutableStateOf(false) }
    SettingsAction(
        title = stringResource(R.string.frame_shape_title),
        subtitle = DockStore.frameShape.label,
        onClick = { show = true },
    )
    if (show) {
        ChoiceDialog(
            title = stringResource(R.string.frame_shape_title),
            options = FrameShape.entries,
            selected = DockStore.frameShape,
            label = { it.label },
            onSelect = { DockStore.chooseFrameShape(context, it) },
            onDismiss = { show = false },
        )
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    val choose = {
                        onSelect(option)
                        onDismiss()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = choose)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = choose)
                        Text(label(option))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Header greeting and the search pill beside the clock. */
@Composable
internal fun HeaderPersonalSettings() {
    val context = LocalContext.current
    DockStore.load(context)
    var showPosition by remember { mutableStateOf(false) }
    var showPill by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<String?>(null) }

    val positionLabel = { atStart: Boolean -> if (atStart) "Left, before the date" else "After the battery percentage" }
    SettingsAction(
        title = stringResource(R.string.greeting_title),
        subtitle = DockStore.greeting.ifEmpty { stringResource(R.string.greeting_empty) },
        onClick = { draft = DockStore.greeting },
    )
    SettingsAction(
        title = stringResource(R.string.greeting_position_title),
        subtitle = positionLabel(DockStore.greetingAtStart),
        onClick = { showPosition = true },
    )
    SettingsAction(
        title = stringResource(R.string.search_pill_title),
        subtitle = DockStore.searchPill.label,
        onClick = { showPill = true },
    )

    if (showPosition) {
        ChoiceDialog(
            title = stringResource(R.string.greeting_position_title),
            options = listOf(true, false),
            selected = DockStore.greetingAtStart,
            label = positionLabel,
            onSelect = { DockStore.chooseGreetingPosition(context, it) },
            onDismiss = { showPosition = false },
        )
    }
    if (showPill) {
        ChoiceDialog(
            title = stringResource(R.string.search_pill_title),
            options = SearchPillSize.entries,
            selected = DockStore.searchPill,
            label = { it.label },
            onSelect = { DockStore.chooseSearchPill(context, it) },
            onDismiss = { showPill = false },
        )
    }

    val text = draft
    if (text != null) {
        AlertDialog(
            onDismissRequest = { draft = null },
            title = { Text(stringResource(R.string.greeting_title)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { draft = it.take(MAX_GREETING_LENGTH) },
                    singleLine = true,
                    supportingText = { Text("${text.length}/$MAX_GREETING_LENGTH") },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        DockStore.updateGreeting(context, text)
                        draft = null
                    },
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { draft = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/** Grid layout and background blur of the app drawer. */
@Composable
internal fun DrawerPersonalSettings() {
    val context = LocalContext.current
    DockStore.load(context)
    SettingsToggle(
        title = stringResource(R.string.drawer_grid_title),
        subtitle = stringResource(R.string.drawer_grid_desc),
        checked = DockStore.drawerGrid,
        onCheckedChange = { DockStore.updateDrawerGrid(context, it) },
    )
    if (DockStore.drawerGrid) {
        var blur by remember { mutableFloatStateOf(DockStore.drawerBlurPercent.toFloat()) }
        SettingsSliderRow(
            title = stringResource(R.string.drawer_blur_title),
            valueLabel = "${blur.roundToInt()}%",
            value = blur,
            onValueChange = { blur = it },
            onValueChangeFinished = { DockStore.updateDrawerBlur(context, blur.roundToInt()) },
            valueRange = 0f..100f,
            steps = 19,
        )
    }
}
