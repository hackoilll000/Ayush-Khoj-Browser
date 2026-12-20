package com.example.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BookmarkEntity
import com.example.ui.theme.LocalAetherTokens

/**
 * Long-press Shortcut Action Menu supporting Pin/Unpin, Edit, Remove, Add New,
 * and entering Multi-Select batch management mode.
 */
@Composable
fun ShortcutActionDialog(
    bookmark: BookmarkEntity,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onAddNew: () -> Unit,
    onEnterMultiSelect: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val isPinned = bookmark.sortOrder < 0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(bookmark.title, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(bookmark.url, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary, maxLines = 1)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShortcutActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = if (isPinned) "Unpin Shortcut" else "Pin to Front",
                    tint = tokens.primaryAccent,
                    onClick = { onTogglePin(); onDismiss() }
                )
                ShortcutActionRow(
                    icon = Icons.Outlined.Edit,
                    label = "Edit Title & URL",
                    tint = tokens.textPrimary,
                    onClick = { onDismiss(); onEdit() }
                )
                ShortcutActionRow(
                    icon = Icons.Outlined.Checklist,
                    label = "Select Multiple Shortcuts",
                    tint = tokens.textPrimary,
                    onClick = { onDismiss(); onEnterMultiSelect() }
                )
                ShortcutActionRow(
                    icon = Icons.Outlined.Add,
                    label = "Add New Shortcut",
                    tint = tokens.textPrimary,
                    onClick = { onDismiss(); onAddNew() }
                )
                ShortcutActionRow(
                    icon = Icons.Outlined.Delete,
                    label = "Remove Shortcut",
                    tint = tokens.statusBlocked,
                    onClick = { onRemove(); onDismiss() }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ShortcutActionRow(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = tokens.elevatedSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = tint)
        }
    }
}

@Composable
fun ShortcutEditorDialog(
    dialogTitle: String,
    confirmLabel: String,
    initialTitle: String,
    initialUrl: String,
    onSave: (title: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var url by remember(initialUrl) { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = { Text(dialogTitle, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. GitHub)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (e.g. https://github.com)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (url.isNotBlank()) {
                        onSave(title.trim(), url.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
