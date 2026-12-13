package com.suarajalan.wareader.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.suarajalan.wareader.ui.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterScreen(
    state: MainUiState,
    onPickPhoneContact: () -> Unit,
    onAddContact: (String) -> Unit,
    onRemoveContact: (String) -> Unit,
    onAddGroup: (String) -> Unit,
    onRemoveGroup: (String) -> Unit,
    onSetUrgentEnabled: (Boolean) -> Unit,
    onAddUrgentKeyword: (String) -> Unit,
    onRemoveUrgentKeyword: (String) -> Unit,
    onResetUrgentKeywords: () -> Unit
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showAddGroupDialog by remember { mutableStateOf(false) }

    val sections = listOf("Kontak WA", "Grup WA", "Kata Darurat")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            sections.forEachIndexed { index, title ->
                SegmentedButton(
                    selected = selectedSection == index,
                    onClick = { selectedSection = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = sections.size)
                ) {
                    Text(title, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (selectedSection) {
            0 -> ContactsSection(
                contacts = state.settings.allowedContacts.sortedBy { it.lowercase() },
                onPickPhoneContact = onPickPhoneContact,
                onOpenManualDialog = { showAddContactDialog = true },
                onRemoveContact = onRemoveContact
            )

            1 -> GroupsSection(
                groups = state.settings.allowedGroups.sortedBy { it.lowercase() },
                onOpenAddDialog = { showAddGroupDialog = true },
                onRemoveGroup = onRemoveGroup
            )

            2 -> UrgentKeywordsSection(
                enabled = state.settings.urgentKeywordsEnabled,
                keywords = state.settings.urgentKeywords.sortedBy { it.lowercase() },
                onSetEnabled = onSetUrgentEnabled,
                onAddKeyword = onAddUrgentKeyword,
                onRemoveKeyword = onRemoveUrgentKeyword,
                onResetDefaults = onResetUrgentKeywords
            )
        }
    }

    if (showAddContactDialog) {
        AddNameDialog(
            title = "Tambah Kontak WhatsApp",
            label = "Nama kontak atau nomor HP",
            helper = "Gunakan nama persis seperti yang tampil di kontak HP / notifikasi WhatsApp (contoh: Istri, Mama, atau 08123456789).",
            onConfirm = {
                onAddContact(it)
                showAddContactDialog = false
            },
            onDismiss = { showAddContactDialog = false }
        )
    }

    if (showAddGroupDialog) {
        AddNameDialog(
            title = "Tambah Grup WhatsApp",
            label = "Nama grup WhatsApp",
            helper = "Masukkan nama grup persis seperti yang tampil di WhatsApp (contoh: Keluarga Besar, Tim Kantor).",
            onConfirm = {
                onAddGroup(it)
                showAddGroupDialog = false
            },
            onDismiss = { showAddGroupDialog = false }
        )
    }
}

@Composable
private fun ContactsSection(
    contacts: List<String>,
    onPickPhoneContact: () -> Unit,
    onOpenManualDialog: () -> Unit,
    onRemoveContact: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickPhoneContact,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Dari Kontak HP")
                }
                OutlinedButton(
                    onClick = onOpenManualDialog,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Tulis Manual")
                }
            }
        }

        if (contacts.isEmpty()) {
            item {
                EmptyFilterHint(
                    title = "Belum ada kontak terpilih",
                    description = "Pilih kontak penting (misalnya pasangan, orang tua, atau atasan) agar hanya pesan dari mereka yang dibacakan saat berkendara."
                )
            }
        } else {
            items(contacts, key = { it }) { contact ->
                WhitelistRowCard(
                    name = contact,
                    isGroup = false,
                    onRemove = { onRemoveContact(contact) }
                )
            }
        }
    }
}

@Composable
private fun GroupsSection(
    groups: List<String>,
    onOpenAddDialog: () -> Unit,
    onRemoveGroup: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onOpenAddDialog,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Tambah Grup WhatsApp")
            }
        }

        item {
            Text(
                text = "Grup yang tidak masuk daftar di sini akan diabaikan otomatis (kecuali pesan mengandung kata kunci darurat jika aktif).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (groups.isEmpty()) {
            item {
                EmptyFilterHint(
                    title = "Belum ada grup terpilih",
                    description = "Tambahkan nama grup WhatsApp penting yang ingin tetap Anda dengarkan selama di perjalanan."
                )
            }
        } else {
            items(groups, key = { it }) { group ->
                WhitelistRowCard(
                    name = group,
                    isGroup = true,
                    onRemove = { onRemoveGroup(group) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UrgentKeywordsSection(
    enabled: Boolean,
    keywords: List<String>,
    onSetEnabled: (Boolean) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onResetDefaults: () -> Unit
) {
    var newKeyword by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PriorityHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Prioritas Kata Darurat",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tetap bacakan pesan WhatsApp jika mengandung kata berikut, meski pengirim bukan kontak/grup terpilih.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = onSetEnabled
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newKeyword,
                    onValueChange = { newKeyword = it },
                    label = { Text("Tambah kata kunci darurat") },
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        if (newKeyword.isNotBlank()) {
                            onAddKeyword(newKeyword)
                            newKeyword = ""
                        }
                    },
                    enabled = enabled && newKeyword.isNotBlank()
                ) {
                    Text("Tambah")
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                keywords.forEach { keyword ->
                    InputChip(
                        selected = enabled,
                        onClick = { if (enabled) onRemoveKeyword(keyword) },
                        label = { Text(keyword) },
                        enabled = enabled,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus $keyword",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
        }

        item {
            TextButton(
                onClick = onResetDefaults,
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Kembalikan kata kunci default")
            }
        }
    }
}

@Composable
private fun WhitelistRowCard(
    name: String,
    isGroup: Boolean,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isGroup) Icons.Rounded.Group else Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus $name",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterHint(title: String, description: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddNameDialog(
    title: String,
    label: String,
    helper: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(label) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
