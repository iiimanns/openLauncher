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
import io.github.bonfiglioalessio.openlauncher.ui.components.DrawerFrameStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.MAX_DRAWER_ICON_DP
import io.github.bonfiglioalessio.openlauncher.ui.components.MIN_DRAWER_ICON_DP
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
        subtitle = stringResource(DockStore.frameShape.labelRes),
        onClick = { show = true },
    )
    if (show) {
        ChoiceDialog(
            title = stringResource(R.string.frame_shape_title),
            options = FrameShape.entries,
            selected = DockStore.frameShape,
            label = { stringResource(it.labelRes) },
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
    label: @Composable (T) -> String,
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

    val positionLabel: @Composable (Boolean) -> String = { atStart ->
        stringResource(if (atStart) R.string.greeting_at_start else R.string.greeting_at_end)
    }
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
        subtitle = stringResource(DockStore.searchPill.labelRes),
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
            label = { stringResource(it.labelRes) },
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

        var iconDp by remember { mutableFloatStateOf(DockStore.drawerIconDp.toFloat()) }
        SettingsSliderRow(
            title = stringResource(R.string.drawer_icon_size_title),
            valueLabel = "${iconDp.roundToInt()} dp",
            value = iconDp,
            onValueChange = { iconDp = it },
            onValueChangeFinished = { DockStore.updateDrawerIconDp(context, iconDp.roundToInt()) },
            valueRange = MIN_DRAWER_ICON_DP.toFloat()..MAX_DRAWER_ICON_DP.toFloat(),
            steps = (MAX_DRAWER_ICON_DP - MIN_DRAWER_ICON_DP) / 4 - 1,
        )
        SettingsToggle(
            title = stringResource(R.string.drawer_labels_title),
            subtitle = stringResource(R.string.drawer_labels_desc),
            checked = DockStore.drawerLabels,
            onCheckedChange = { DockStore.updateDrawerLabels(context, it) },
        )

        var showFrame by remember { mutableStateOf(false) }
        var showStyle by remember { mutableStateOf(false) }
        SettingsAction(
            title = stringResource(R.string.drawer_frame_title),
            subtitle = stringResource(DockStore.drawerFrame?.labelRes ?: R.string.option_none),
            onClick = { showFrame = true },
        )
        if (DockStore.drawerFrame != null) {
            SettingsAction(
                title = stringResource(R.string.drawer_frame_style_title),
                subtitle = stringResource(DockStore.drawerFrameStyle.labelRes),
                onClick = { showStyle = true },
            )
        }
        if (showFrame) {
            ChoiceDialog<FrameShape?>(
                title = stringResource(R.string.drawer_frame_title),
                options = listOf<FrameShape?>(null) + FrameShape.entries,
                selected = DockStore.drawerFrame,
                label = { stringResource(it?.labelRes ?: R.string.option_none) },
                onSelect = { DockStore.chooseDrawerFrame(context, it) },
                onDismiss = { showFrame = false },
            )
        }
        if (showStyle) {
            ChoiceDialog(
                title = stringResource(R.string.drawer_frame_style_title),
                options = DrawerFrameStyle.entries,
                selected = DockStore.drawerFrameStyle,
                label = { stringResource(it.labelRes) },
                onSelect = { DockStore.chooseDrawerFrameStyle(context, it) },
                onDismiss = { showStyle = false },
            )
        }
    }
}

/** One switch for the blur behind folders and the app drawer. */
@Composable
internal fun BackgroundBlurSetting() {
    val context = LocalContext.current
    DockStore.load(context)
    SettingsToggle(
        title = stringResource(R.string.background_blur_title),
        subtitle = stringResource(R.string.background_blur_desc),
        checked = DockStore.backgroundBlur,
        onCheckedChange = { DockStore.updateBackgroundBlur(context, it) },
    )
}
