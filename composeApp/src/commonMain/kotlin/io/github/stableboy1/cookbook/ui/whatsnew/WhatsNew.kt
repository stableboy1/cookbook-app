package io.github.stableboy1.cookbook.ui.whatsnew

import io.github.stableboy1.cookbook.resources.whats_new_3
import io.github.stableboy1.cookbook.resources.whats_new_4
import io.github.stableboy1.cookbook.resources.whats_new_5
import io.github.stableboy1.cookbook.resources.whats_new_6
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.whats_new_1
import io.github.stableboy1.cookbook.resources.whats_new_2
import io.github.stableboy1.cookbook.resources.whats_new_ok
import io.github.stableboy1.cookbook.resources.whats_new_title
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/**
 * "What's new" notes, oldest first. Add one per beta that friends should hear about
 * (a string-array in values/strings.xml and values-nl/strings.xml) with the next number.
 */
private val notes: List<Pair<Int, StringArrayResource>> = listOf(
    1 to Res.array.whats_new_1,
    2 to Res.array.whats_new_2,
    3 to Res.array.whats_new_3,
    4 to Res.array.whats_new_4,
    5 to Res.array.whats_new_5,
    6 to Res.array.whats_new_6,
)

val LATEST_WHATS_NEW: Int get() = notes.last().first

/** The newest note when there is one newer than [seen]: one short note, even after skipping updates. */
fun whatsNewSince(seen: Int): List<StringArrayResource> =
    notes.filter { it.first > seen }.takeLast(1).map { it.second }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(items: List<StringArrayResource>, onDone: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDone, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(Res.string.whats_new_title), style = MaterialTheme.typography.headlineSmall)
                items.forEach { array ->
                    stringArrayResource(array).forEach { line ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("•", color = LocalAccent.current, style = MaterialTheme.typography.titleMedium)
                            Text(line, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            // Always in view, also under a long note.
            Button(onClick = onDone, modifier = Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(Res.string.whats_new_ok))
            }
        }
    }
}
