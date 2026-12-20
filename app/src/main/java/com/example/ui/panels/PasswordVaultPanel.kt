package com.example.ui.panels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.di.ServiceLocator
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAetherTokens
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class VaultCredential(
    val id: String,
    val site: String,
    val username: String,
    val password: String
)

private const val KEY_PASSWORD_VAULT = "saved_password_vault_v1"

private fun loadCredentials(): List<VaultCredential> {
    val raw = ServiceLocator.secureVault.getSecret(KEY_PASSWORD_VAULT) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    VaultCredential(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        site = o.optString("site"),
                        username = o.optString("username"),
                        password = o.optString("password")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveCredentials(list: List<VaultCredential>) {
    val arr = JSONArray()
    list.forEach { c ->
        arr.put(
            JSONObject()
                .put("id", c.id)
                .put("site", c.site)
                .put("username", c.username)
                .put("password", c.password)
        )
    }
    ServiceLocator.secureVault.putSecret(KEY_PASSWORD_VAULT, arr.toString())
}

/**
 * Hardware-backed Password Manager Vault encrypted with AndroidKeyStore AES-256-GCM.
 */
@Composable
fun PasswordVaultPanel(onDismiss: () -> Unit) {
    val tokens = LocalAetherTokens.current
    val context = LocalContext.current

    var credentials by remember { mutableStateOf(loadCredentials()) }
    var search by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }
    var siteInput by remember { mutableStateOf("") }
    var userInput by remember { mutableStateOf("") }
    var passInput by remember { mutableStateOf("") }
    var revealedIds by remember { mutableStateOf(setOf<String>()) }

    val filtered = remember(credentials, search) {
        if (search.isBlank()) credentials
        else credentials.filter { it.site.contains(search, true) || it.username.contains(search, true) }
    }

    fun copy(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    FullPanelScaffold(
        title = "Password Vault",
        onClose = onDismiss,
        trailingAction = {
            IconButton(onClick = { showAddForm = !showAddForm }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Password", tint = tokens.textPrimary)
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (showAddForm) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(0.6.dp, tokens.hairlineBorder),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Save New Login", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        OutlinedTextField(value = siteInput, onValueChange = { siteInput = it }, label = { Text("Website (e.g. github.com)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = userInput, onValueChange = { userInput = it }, label = { Text("Username / Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = passInput,
                            onValueChange = { passInput = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (siteInput.isNotBlank() && passInput.isNotBlank()) {
                                    val updated = listOf(
                                        VaultCredential(UUID.randomUUID().toString(), siteInput.trim(), userInput.trim(), passInput)
                                    ) + credentials
                                    saveCredentials(updated)
                                    credentials = updated
                                    siteInput = ""; userInput = ""; passInput = ""
                                    showAddForm = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) { Text("Encrypt & Save") }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.elevatedSurface,
                border = BorderStroke(0.5.dp, tokens.hairlineBorder),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = tokens.statusSafe, modifier = Modifier.size(16.dp))
                    Text(
                        "Stored locally with hardware-backed AES-256-GCM encryption. Never synced or exposed to MCP.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter saved logins…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp)
            )

            if (filtered.isEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "No saved logins yet. Tap + to store a password securely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textTertiary
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val revealed = item.id in revealedIds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tokens.surface,
                            border = BorderStroke(0.5.dp, tokens.hairlineBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.site, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.username.ifBlank { "No username" }, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { copy("Username", item.username) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy username", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        val updated = credentials.filterNot { it.id == item.id }
                                        saveCredentials(updated)
                                        credentials = updated
                                    }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = tokens.statusBlocked, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (revealed) item.password else "••••••••••••",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = tokens.primaryAccent,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(onClick = {
                                        revealedIds = if (revealed) revealedIds - item.id else revealedIds + item.id
                                    }) {
                                        Icon(
                                            if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Toggle password visibility",
                                            tint = tokens.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { copy("Password", item.password) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy password", tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
