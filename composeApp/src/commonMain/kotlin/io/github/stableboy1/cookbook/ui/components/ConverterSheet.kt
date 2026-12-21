package io.github.stableboy1.cookbook.ui.components

import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.QuantityScaler
import io.github.stableboy1.cookbook.data.UnitConverter
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.converter_amount
import io.github.stableboy1.cookbook.resources.converter_butter
import io.github.stableboy1.cookbook.resources.converter_cup_note
import io.github.stableboy1.cookbook.resources.converter_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

/** True while the recipe page shows amounts in metric (the "Metric" chip). */
val LocalMetric = compositionLocalOf { false }

private val choices = listOf("cup", "fl oz", "pint", "quart", "gallon", "oz", "lb", "stick", "°F")

/**
 * A small calculator: an amount in cups, ounces, pounds or °F, shown in metric.
 * Only exact conversions: volume to ml, weight to grams, never cups to grams.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConverterSheet(onDismiss: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf("1") }
    var unit by rememberSaveable { mutableStateOf("cup") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp),
        ) {
            Text(stringResource(Res.string.converter_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.take(12) },
                label = { Text(stringResource(Res.string.converter_amount)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                choices.forEach { c ->
                    FilterChip(
                        selected = unit == c,
                        onClick = { unit = c },
                        label = { Text(if (c == "stick") stringResource(Res.string.converter_butter) else c) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }
            val values = QuantityScaler.values(amount.trim())
            val result = when {
                values == null -> "–"
                unit == "°F" -> values.joinToString("-") { f -> "${((f - 32) * 5 / 9).roundToLong()} °C" }
                else -> UnitConverter.unitOf(unit)?.let { u ->
                    val parts = values.map { v -> UnitConverter.toMetric(v, u, ',' in amount, precise = true) }
                    parts.joinToString("-") { it.first } + " " + parts.first().second
                } ?: "–"
            }
            Text(
                "= $result",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = LocalAccent.current,
            )
            Text(
                stringResource(Res.string.converter_cup_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
