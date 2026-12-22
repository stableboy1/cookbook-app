package io.github.stableboy1.cookbook.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.platform.canReadPageText
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.add_menu_link
import io.github.stableboy1.cookbook.resources.add_menu_link_hint
import io.github.stableboy1.cookbook.resources.add_menu_scan
import io.github.stableboy1.cookbook.resources.add_menu_scan_hint
import io.github.stableboy1.cookbook.resources.add_menu_title
import io.github.stableboy1.cookbook.resources.add_menu_type
import io.github.stableboy1.cookbook.resources.add_menu_type_hint
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** "Add recipe": type it yourself, import a link, or scan a page from a cookbook. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecipeSheet(onType: () -> Unit, onLink: () -> Unit, onScan: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
        ) {
            Text(
                stringResource(Res.string.add_menu_title),
                style = MaterialTheme.typography.titleLarge,
                color = LocalAccent.current,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
            Choice(Icons.Outlined.Edit, stringResource(Res.string.add_menu_type), stringResource(Res.string.add_menu_type_hint), onType)
            Choice(Icons.Outlined.Link, stringResource(Res.string.add_menu_link), stringResource(Res.string.add_menu_link_hint), onLink)
            if (canReadPageText) {
                Choice(Icons.AutoMirrored.Outlined.MenuBook, stringResource(Res.string.add_menu_scan), stringResource(Res.string.add_menu_scan_hint), onScan)
            }
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, title: String, hint: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(LocalAccent.current.copy(alpha = 0.14f)),
        ) {
            Icon(icon, contentDescription = null, tint = LocalAccent.current)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
