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

/** Frame shape and header greeting. */
@Composable
internal fun PersonalSettings() {
    val context = LocalContext.current
    DockStore.load(context)
    var showShapes by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<String?>(null) }

    SectionHeader("Sancher")
    SettingsAction(
        title = stringResource(R.string.frame_shape_title),
        subtitle = DockStore.frameShape.label,
        onClick = { showShapes = true },
    )
    SettingsAction(
        title = stringResource(R.string.greeting_title),
        subtitle = DockStore.greeting.ifEmpty { stringResource(R.string.greeting_empty) },
        onClick = { draft = DockStore.greeting },
    )

    if (showShapes) {
        AlertDialog(
            onDismissRequest = { showShapes = false },
            title = { Text(stringResource(R.string.frame_shape_title)) },
            text = {
                Column {
                    FrameShape.entries.forEach { option ->
                        val choose = {
                            DockStore.chooseFrameShape(context, option)
                            showShapes = false
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = choose)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option == DockStore.frameShape, onClick = choose)
                            Text(option.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShapes = false }) { Text(stringResource(R.string.action_cancel)) }
            },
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
