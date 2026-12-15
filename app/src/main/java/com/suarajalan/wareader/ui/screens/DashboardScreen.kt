package com.suarajalan.wareader.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suarajalan.wareader.data.MessageEventLog
import com.suarajalan.wareader.data.MessageOutcome
import com.suarajalan.wareader.domain.WaCallState
import com.suarajalan.wareader.service.PermissionHelper
import com.suarajalan.wareader.ui.MainUiState
import com.suarajalan.wareader.ui.theme.AmberWarning
import com.suarajalan.wareader.ui.theme.EmeraldPrimary
import com.suarajalan.wareader.ui.theme.UrgentCrimson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    onToggleRidingMode: (Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onRepeatLast: () -> Unit,
    onClearHistory: () -> Unit,
    onNavigateToFilters: () -> Unit,
    onSimulateSingle: (sender: String, group: String?, text: String, enforceHeadset: Boolean) -> Unit,
    onSimulateBurst: (enforceHeadset: Boolean) -> Unit,
    onSimulateConsecutive: (enforceHeadset: Boolean) -> Unit,
    onSimulateCall: (caller: String, callState: WaCallState, isVideo: Boolean, enforceHeadset: Boolean) -> Unit
) {
    val context = LocalContext.current
    var showSimulatorSheet by remember { mutableStateOf(false) }
    var showRestrictedGuide by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Permission Warning Card if Notification Access is not granted
        if (!state.hasNotificationAccess) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Akses Notifikasi Belum Aktif",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Izinkan SuaraJalan membaca notifikasi masuk agar pesan WhatsApp dapat dibacakan saat berkendara.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { PermissionHelper.openNotificationListenerSettings(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Aktifkan Izin")
                            }
                            TextButton(onClick = { showRestrictedGuide = true }) {
                                Text(
                                    "Tidak bisa diklik?",
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Hero Riding Mode Toggle Card
        item {
            RidingModeHeroCard(
                state = state,
                onToggleRidingMode = onToggleRidingMode
            )
        }

        // 3. Active Audio Output (Bluetooth / Headset) Card
        item {
            AudioStatusCard(state = state)
        }

        // 4. Live TTS Queue / Now Speaking Card
        item {
            AnimatedVisibility(visible = state.ttsState.isSpeaking || state.ttsState.pendingCount > 0) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(18.dp)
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
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Sedang Membacakan...",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                val label = state.ttsState.currentLabel ?: "Pesan WhatsApp"
                                val queueSuffix = if (state.ttsState.pendingCount > 0) {
                                    " • ${state.ttsState.pendingCount} antrean"
                                } else ""
                                Text(
                                    text = "$label$queueSuffix",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onStopSpeaking,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StopCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Hentikan")
                        }
                    }
                }
            }
        }

        // 5. Filter Summary + Quick Actions
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ringkasan Filter Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = onNavigateToFilters,
                            label = { Text("${state.settings.allowedContacts.size} Kontak") }
                        )
                        AssistChip(
                            onClick = onNavigateToFilters,
                            label = { Text("${state.settings.allowedGroups.size} Grup") }
                        )
                        AssistChip(
                            onClick = onNavigateToFilters,
                            label = {
                                Text(
                                    if (state.settings.urgentKeywordsEnabled) {
                                        "Darurat: ${state.settings.urgentKeywords.size} kata"
                                    } else {
                                        "Darurat: Nonaktif"
                                    }
                                )
                            }
                        )
                    }
                    if (state.settings.allowedContacts.isEmpty() && state.settings.allowedGroups.isEmpty()) {
                        Text(
                            text = "Belum ada kontak atau grup yang dipilih. Tambahkan di tab Filter agar pesan biasa bisa dibacakan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onNavigateToFilters,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Atur Kontak & Grup")
                        }
                        FilledTonalButton(
                            onClick = { showSimulatorSheet = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Simulasi")
                        }
                    }
                    if (state.ttsState.hasLastRepeatableMessage) {
                        FilledTonalButton(
                            onClick = onRepeatLast,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            val lastLabel = state.ttsState.lastRepeatableLabel
                            Text(
                                if (lastLabel != null) "Ulangi Terakhir ($lastLabel)"
                                else "Ulangi Pesan Terakhir"
                            )
                        }
                    }
                }
            }
        }

        // 6. Reading History Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Aktivitas Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.history.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Bersihkan riwayat"
                        )
                    }
                }
            }
        }

        if (state.history.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Belum ada notifikasi WhatsApp diproses",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Aktifkan Mode Berkendara dan coba tombol Simulasi Pesan untuk mengetes suara.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.history, key = { it.id }) { event ->
                HistoryEventCard(event = event)
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showSimulatorSheet) {
        ModalBottomSheet(onDismissRequest = { showSimulatorSheet = false }) {
            SimulatorSheetContent(
                state = state,
                onSimulateSingle = { sender, group, text, enforceHeadset ->
                    onSimulateSingle(sender, group, text, enforceHeadset)
                    showSimulatorSheet = false
                },
                onSimulateBurst = { enforceHeadset ->
                    onSimulateBurst(enforceHeadset)
                    showSimulatorSheet = false
                },
                onSimulateConsecutive = { enforceHeadset ->
                    onSimulateConsecutive(enforceHeadset)
                    showSimulatorSheet = false
                },
                onSimulateCall = { caller, callState, isVideo, enforceHeadset ->
                    onSimulateCall(caller, callState, isVideo, enforceHeadset)
                    showSimulatorSheet = false
                }
            )
        }
    }

    if (showRestrictedGuide) {
        AlertDialog(
            onDismissRequest = { showRestrictedGuide = false },
            title = { Text("Tips Android 13+ (Setelan Dibatasi)") },
            text = {
                Text(
                    "Jika tombol Akses Notifikasi berwarna abu-abu karena instalasi langsung (sideload APK):\n\n" +
                        "1. Buka Info Aplikasi SuaraJalan.\n" +
                        "2. Ketuk ikon titik tiga (⋮) di pojok kanan atas.\n" +
                        "3. Pilih \"Izinkan setelan yang dibatasi\" (Allow restricted settings).\n" +
                        "4. Kembali ke Akses Notifikasi lalu aktifkan SuaraJalan."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRestrictedGuide = false
                    PermissionHelper.openAppDetailsSettings(context)
                }) {
                    Text("Buka Info Aplikasi")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestrictedGuide = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun RidingModeHeroCard(
    state: MainUiState,
    onToggleRidingMode: (Boolean) -> Unit
) {
    val isRiding = state.settings.isRidingModeEnabled
    val containerColor = when {
        !isRiding -> MaterialTheme.colorScheme.surfaceVariant
        !state.hasNotificationAccess -> MaterialTheme.colorScheme.errorContainer
        state.audioStatus.isHeadsetConnected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
    }

    val statusText = when {
        !isRiding -> "NONAKTIF"
        !state.hasNotificationAccess -> "BUTUH IZIN NOTIFIKASI"
        state.audioStatus.isHeadsetConnected -> "SIAP MEMBACA PESAN"
        else -> "MENUNGGU HEADSET / BLUETOOTH"
    }

    val statusSubtext = when {
        !isRiding -> "Aktifkan sebelum mulai berkendara motor."
        !state.hasNotificationAccess -> "Aktifkan Akses Notifikasi agar WhatsApp dapat dibaca."
        state.audioStatus.isHeadsetConnected -> "Pesan WhatsApp dari kontak/grup terpilih dan kata darurat akan dibacakan otomatis."
        else -> "Mode berkendara aktif, namun pesan belum dibacakan sampai headset atau Bluetooth terhubung."
    }

    val badgeColor = when {
        !isRiding -> MaterialTheme.colorScheme.onSurfaceVariant
        !state.hasNotificationAccess -> UrgentCrimson
        state.audioStatus.isHeadsetConnected -> EmeraldPrimary
        else -> AmberWarning
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TwoWheeler,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Mode Berkendara",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                Switch(
                    checked = isRiding,
                    onCheckedChange = onToggleRidingMode
                )
            }
            Text(
                text = statusSubtext,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun AudioStatusCard(state: MainUiState) {
    val connected = state.audioStatus.isHeadsetConnected
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (connected) Icons.Rounded.BluetoothAudio else Icons.Rounded.HeadsetOff,
                contentDescription = null,
                tint = if (connected) EmeraldPrimary else AmberWarning,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (connected) "Headset / Bluetooth Terhubung" else "Belum Ada Headset / Bluetooth",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                val detail = if (connected) {
                    val name = state.audioStatus.deviceName
                    val type = state.audioStatus.deviceTypeLabel ?: "Audio Eksternal"
                    if (name != null) "$name ($type)" else type
                } else {
                    "Demi privasi & keamanan, pesan hanya dibacakan saat TWS, earphone, atau interkom helm terhubung."
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HistoryEventCard(event: MessageEventLog) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val (icon, tint, badgeLabel) = when (event.outcome) {
        MessageOutcome.SPOKEN -> Triple(Icons.Rounded.CheckCircle, EmeraldPrimary, "Dibacakan")
        MessageOutcome.SPOKEN_URGENT -> Triple(Icons.Rounded.PriorityHigh, UrgentCrimson, "Darurat")
        MessageOutcome.CALL_ALERT -> Triple(Icons.Rounded.Call, MaterialTheme.colorScheme.secondary, "Panggilan WA")
        MessageOutcome.SKIPPED -> Triple(Icons.Rounded.WarningAmber, MaterialTheme.colorScheme.onSurfaceVariant, "Dilewati")
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    val title = if (!event.groupName.isNullOrBlank()) {
                        "${event.groupName} • ${event.senderName}"
                    } else {
                        event.senderName
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$badgeLabel • ${timeFormat.format(Date(event.timestampMs))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tint
                )
            }
            Text(
                text = event.previewText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val reasonLine = if (event.autoReplied) {
                "${event.reason} • Dibalas otomatis"
            } else {
                event.reason
            }
            Text(
                text = reasonLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (event.autoReplied) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SimulatorSheetContent(
    state: MainUiState,
    onSimulateSingle: (sender: String, group: String?, text: String, enforceHeadset: Boolean) -> Unit,
    onSimulateBurst: (enforceHeadset: Boolean) -> Unit,
    onSimulateConsecutive: (enforceHeadset: Boolean) -> Unit,
    onSimulateCall: (caller: String, callState: WaCallState, isVideo: Boolean, enforceHeadset: Boolean) -> Unit
) {
    val defaultContact = state.settings.allowedContacts.firstOrNull() ?: "Istri"
    var sender by remember { mutableStateOf(defaultContact) }
    var group by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("Mas tolong belikan obat di apotek sebelum pulang ya") }
    var bypassHeadset by remember { mutableStateOf(!state.audioStatus.isHeadsetConnected) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Simulasi Pesan WhatsApp",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Uji aturan filter kontak/grup, kata darurat, ringkasan media, dan antrean suara tanpa perlu HP kedua.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it },
            label = { Text("Nama Pengirim") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = group,
            onValueChange = { group = it },
            label = { Text("Nama Grup (kosongkan jika chat pribadi)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = it },
            label = { Text("Isi Pesan") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = bypassHeadset,
                onCheckedChange = { bypassHeadset = it }
            )
            Text(
                text = "Izinkan tes lewat speaker HP (khusus simulasi ini)",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
                onSimulateSingle(sender, group.ifBlank { null }, messageText, !bypassHeadset)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Kirim Simulasi 1 Pesan")
        }

        HorizontalDivider()

        OutlinedButton(
            onClick = { onSimulateBurst(!bypassHeadset) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Tes Antrean 3 Pesan (Normal + Foto + Darurat)")
        }

        OutlinedButton(
            onClick = { onSimulateConsecutive(!bypassHeadset) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Tes Chat Beruntun (Pengirim Sama)")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onSimulateCall(sender, WaCallState.INCOMING_OR_ONGOING, false, !bypassHeadset)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Tes Panggilan Masuk")
            }
            OutlinedButton(
                onClick = {
                    onSimulateCall(sender, WaCallState.MISSED, false, !bypassHeadset)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Tes Tak Terjawab")
            }
        }
    }
}
