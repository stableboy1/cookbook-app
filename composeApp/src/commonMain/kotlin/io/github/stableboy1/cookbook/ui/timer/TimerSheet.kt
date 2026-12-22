package io.github.stableboy1.cookbook.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.timer_hint
import io.github.stableboy1.cookbook.resources.timer_hours
import io.github.stableboy1.cookbook.resources.timer_minutes
import io.github.stableboy1.cookbook.resources.timer_name
import io.github.stableboy1.cookbook.resources.timer_new
import io.github.stableboy1.cookbook.resources.timer_start
import io.github.stableboy1.cookbook.timer.StepTimes
import org.jetbrains.compose.resources.stringResource

private val presets = listOf(1, 3, 5, 10, 15, 20, 30, 60)

/** New timer: quick chips, −1 / +1 / +5 minutes, an optional name, Start. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerSheet(defaultName: String, onStart: (label: String, seconds: Long) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var seconds by rememberSaveable { mutableLongStateOf(10 * 60L) }
    var name by rememberSaveable { mutableStateOf("") }
    val start = { onStart(name.trim().ifEmpty { defaultName }, seconds) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.timer_new), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(Res.string.timer_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { minutes ->
                    FilterChip(
                        selected = seconds == minutes * 60L,
                        onClick = { seconds = minutes * 60L },
                        label = {
                            Text(
                                if (minutes >= 60) stringResource(Res.string.timer_hours, minutes / 60) else stringResource(Res.string.timer_minutes, minutes),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        },
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
            Text(
                StepTimes.format(seconds),
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(onClick = { seconds = (seconds - 60).coerceAtLeast(60) }) { Text("−1") }
                FilledTonalButton(onClick = { seconds += 60 }) { Text("+1") }
                FilledTonalButton(onClick = { seconds += 5 * 60 }) { Text("+5 min") }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(Res.string.timer_name)) },
                placeholder = { Text(defaultName) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { start() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = start,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                Text(stringResource(Res.string.timer_start), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
