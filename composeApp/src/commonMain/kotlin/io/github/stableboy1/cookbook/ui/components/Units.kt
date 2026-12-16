package io.github.stableboy1.cookbook.ui.components

import androidx.compose.runtime.Composable
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.unit_cup
import io.github.stableboy1.cookbook.resources.unit_piece
import io.github.stableboy1.cookbook.resources.unit_pinch
import io.github.stableboy1.cookbook.resources.unit_tbsp
import io.github.stableboy1.cookbook.resources.unit_tsp
import org.jetbrains.compose.resources.stringResource

/**
 * Units are saved in English ("tbsp"), so recipes and backups don't change with the
 * app language. This shows them in the current language ("el" in Dutch).
 */
@Composable
fun unitLabels(): Map<String, String> = mapOf(
    "tbsp" to stringResource(Res.string.unit_tbsp),
    "tsp" to stringResource(Res.string.unit_tsp),
    "cup" to stringResource(Res.string.unit_cup),
    "pinch" to stringResource(Res.string.unit_pinch),
    "piece" to stringResource(Res.string.unit_piece),
)

@Composable
fun unitLabel(unit: String): String = unitLabels()[unit] ?: unit
