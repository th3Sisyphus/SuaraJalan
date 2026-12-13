package com.suarajalan.wareader.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.suarajalan.wareader.data.AppSettings
import com.suarajalan.wareader.service.PermissionHelper
import com.suarajalan.wareader.ui.MainUiState
import com.suarajalan.wareader.ui.theme.AmberWarning
import com.suarajalan.wareader.ui.theme.EmeraldPrimary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MainUiState,
    onMaxLengthChange: (Int) -> Unit,
    onSummarizeMediaChange: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onAnnounceSenderChange: (Boolean) -> Unit,
    onTestVoice: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Pengaturan Pembacaan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Voice & Length Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Max message length slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Batas Panjang Bacaan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${state.settings.maxMessageLength} karakter",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Pesan yang lebih panjang akan dipotong rapi agar tidak mengganggu konsentrasi di jalan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = state.settings.maxMessageLength.toFloat(),
                            onValueChange = { onMaxLengthChange((it / 20f).roundToInt() * 20) },
                            valueRange = AppSettings.MIN_MESSAGE_LENGTH.toFloat()..AppSettings.MAX_MESSAGE_LENGTH.toFloat(),
                            steps = 16
                        )
                    }

                    HorizontalDivider()

                    // Summarize media toggle
                    SettingSwitchRow(
                        title = "Ringkas Pesan Media & Stiker",
                        subtitle = "Ubah foto, video, stiker, pesan suara, atau dokumen menjadi ringkasan singkat (mis. \"mengirim foto\").",
                        checked = state.settings.summarizeMedia,
                        onCheckedChange = onSummarizeMediaChange
                    )

                    HorizontalDivider()

                    // Announce sender & group
                    SettingSwitchRow(
                        title = "Sebutkan Pengirim & Nama Grup",
                        subtitle = "Contoh: \"Pesan di grup Keluarga, dari Ibu...\".",
                        checked = state.settings.announceSenderAndGroup,
                        onCheckedChange = onAnnounceSenderChange
                    )

                    HorizontalDivider()

                    // Speech rate slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kecepatan Suara (TTS)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", state.settings.speechRate),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = state.settings.speechRate,
                            onValueChange = { onSpeechRateChange((it * 10f).roundToInt() / 10f) },
                            valueRange = 0.7f..1.5f,
                            steps = 7
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onTestVoice,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Tes Suara")
                            }
                            OutlinedButton(
                                onClick = { PermissionHelper.openTtsSettings(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Setelan TTS HP")
                            }
                        }
                    }

                    if (state.ttsState.isEngineReady && !state.ttsState.hasIndonesianVoice) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Suara Bahasa Indonesia belum terpasang di mesin TTS HP ini. Ketuk \"Setelan TTS HP\" lalu unduh data suara Bahasa Indonesia agar pelafalan lebih natural.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Permissions & Background Reliability
        item {
            Text(
                text = "Izin & Keandalan Latar Belakang",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PermissionStatusRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Akses Notifikasi",
                        subtitle = if (state.hasNotificationAccess) {
                            "Aktif • SuaraJalan dapat menerima notifikasi WhatsApp."
                        } else {
                            "Belum aktif • Wajib diaktifkan agar pesan bisa dibacakan."
                        },
                        isGranted = state.hasNotificationAccess,
                        actionLabel = if (state.hasNotificationAccess) "Atur" else "Aktifkan",
                        onAction = { PermissionHelper.openNotificationListenerSettings(context) }
                    )

                    HorizontalDivider()

                    PermissionStatusRow(
                        icon = Icons.Rounded.BatterySaver,
                        title = "Abaikan Optimasi Baterai",
                        subtitle = if (state.isIgnoringBatteryOptimizations) {
                            "Diizinkan • Service tetap berjalan stabil saat layar HP mati di saku."
                        } else {
                            "Disarankan aktif agar HP tidak mematikan pembaca notifikasi saat layar terkunci."
                        },
                        isGranted = state.isIgnoringBatteryOptimizations,
                        actionLabel = if (state.isIgnoringBatteryOptimizations) "Aktif" else "Izinkan",
                        onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Catatan Keamanan Berkendara",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SuaraJalan hanya membaca notifikasi dari WhatsApp biasa (com.whatsapp) saat Mode Berkendara aktif dan headset/Bluetooth terhubung. Tidak ada pesan yang disimpan permanen atau dikirim ke server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (isGranted) EmeraldPrimary else AmberWarning
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(onClick = onAction) {
            Text(actionLabel)
        }
    }
}
