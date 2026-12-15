package com.suarajalan.wareader

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suarajalan.wareader.ui.MainViewModel
import com.suarajalan.wareader.ui.screens.DashboardScreen
import com.suarajalan.wareader.ui.screens.FilterScreen
import com.suarajalan.wareader.ui.screens.SettingsScreen
import com.suarajalan.wareader.ui.theme.SuaraJalanTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val requestPostNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Optional status notification; app works even if denied */ }

    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.PickContact()
    ) { contactUri: Uri? ->
        if (contactUri != null) {
            val displayName = resolveContactDisplayName(contactUri)
            if (!displayName.isNullOrBlank()) {
                viewModel.addContact(displayName)
                Toast.makeText(this, "Kontak \"$displayName\" ditambahkan", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Gagal membaca nama kontak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private var pendingBluetoothCallback: ((List<String>) -> Unit)? = null
    private var openPickerAfterContactsGrant = false

    private val requestBluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val callback = pendingBluetoothCallback
        pendingBluetoothCallback = null
        if (callback != null) {
            if (granted) {
                callback(viewModel.getPairedBluetoothDevices())
            } else {
                Toast.makeText(
                    this,
                    "Izin Bluetooth ditolak. Gunakan tombol 'Gunakan Perangkat Terhubung' saat headset tersambung.",
                    Toast.LENGTH_LONG
                ).show()
                callback(emptyList())
            }
        }
    }

    private val requestContactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshSystemStatus()
        val shouldPick = openPickerAfterContactsGrant
        openPickerAfterContactsGrant = false
        if (granted) {
            if (shouldPick) {
                pickContactLauncher.launch(null)
            } else {
                Toast.makeText(this, "Akses kontak diaktifkan untuk panggilan WA", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                this,
                "Izin kontak ditolak. Anda tetap bisa menambah nama kontak secara manual.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SuaraJalanTheme {
                SuaraJalanRoot(
                    viewModel = viewModel,
                    onToggleRidingMode = { enabled ->
                        if (enabled) {
                            maybeRequestPostNotificationsPermission()
                        }
                        viewModel.setRidingMode(enabled)
                    },
                    onPickPhoneContact = { launchPhoneContactPicker() },
                    onRequestContactsPermission = { requestContactsAccessOnly() },
                    onRequestPairedBluetoothDevices = { onResult -> requestPairedBluetooth(onResult) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    private fun maybeRequestPostNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPostNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun launchPhoneContactPicker() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            pickContactLauncher.launch(null)
        } else {
            openPickerAfterContactsGrant = true
            requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun requestContactsAccessOnly() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.refreshSystemStatus()
        } else {
            openPickerAfterContactsGrant = false
            requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun requestPairedBluetooth(onResult: (List<String>) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pendingBluetoothCallback = onResult
            requestBluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            onResult(viewModel.getPairedBluetoothDevices())
        }
    }

    private fun resolveContactDisplayName(contactUri: Uri): String? {
        return try {
            contentResolver.query(
                contactUri,
                arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.trim()
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuaraJalanRoot(
    viewModel: MainViewModel,
    onToggleRidingMode: (Boolean) -> Unit,
    onPickPhoneContact: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestPairedBluetoothDevices: ((List<String>) -> Unit) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val titles = listOf("SuaraJalan", "Filter Pesan", "Pengaturan")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = titles[selectedTab],
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                    label = { Text("Beranda") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.FilterList, contentDescription = null) },
                    label = { Text("Filter") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Pengaturan") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onToggleRidingMode = onToggleRidingMode,
                    onStopSpeaking = viewModel::stopSpeaking,
                    onRepeatLast = viewModel::repeatLastMessage,
                    onClearHistory = viewModel::clearHistory,
                    onNavigateToFilters = { selectedTab = 1 },
                    onSimulateSingle = viewModel::simulateMessage,
                    onSimulateBurst = viewModel::simulateQueueBurst,
                    onSimulateConsecutive = viewModel::simulateConsecutiveBurst,
                    onSimulateCall = viewModel::simulateCallAlert
                )

                1 -> FilterScreen(
                    state = state,
                    onPickPhoneContact = onPickPhoneContact,
                    onAddContact = viewModel::addContact,
                    onRemoveContact = viewModel::removeContact,
                    onAddGroup = viewModel::addGroup,
                    onRemoveGroup = viewModel::removeGroup,
                    onSetUrgentEnabled = viewModel::setUrgentKeywordsEnabled,
                    onAddUrgentKeyword = viewModel::addUrgentKeyword,
                    onRemoveUrgentKeyword = viewModel::removeUrgentKeyword,
                    onResetUrgentKeywords = viewModel::resetUrgentKeywords
                )

                2 -> SettingsScreen(
                    state = state,
                    onMaxLengthChange = viewModel::setMaxMessageLength,
                    onSummarizeMediaChange = viewModel::setSummarizeMedia,
                    onSpeechRateChange = viewModel::setSpeechRate,
                    onAnnounceSenderChange = viewModel::setAnnounceSenderAndGroup,
                    onCompactConsecutiveChange = viewModel::setCompactConsecutiveMessages,
                    onRepeatUrgentChange = viewModel::setRepeatUrgentMessages,
                    onAnnounceWaCallsChange = viewModel::setAnnounceWaCallsEnabled,
                    onAutoRidingBtEnabledChange = viewModel::setAutoRidingByBluetoothEnabled,
                    onAddAutoRidingDevice = viewModel::addAutoRidingDevice,
                    onRemoveAutoRidingDevice = viewModel::removeAutoRidingDevice,
                    onAutoDisableOnDisconnectChange = viewModel::setAutoDisableOnDisconnect,
                    onAnnounceAutoRidingChange = viewModel::setAnnounceAutoRiding,
                    onAutoReplyEnabledChange = viewModel::setAutoReplyEnabled,
                    onAutoReplyMessageChange = viewModel::setAutoReplyMessage,
                    onAutoReplyCooldownChange = viewModel::setAutoReplyCooldownMinutes,
                    onRequestPairedBluetoothDevices = onRequestPairedBluetoothDevices,
                    onRequestContactsPermission = onRequestContactsPermission,
                    onTestVoice = viewModel::speakTestVoice
                )
            }
        }
    }
}
