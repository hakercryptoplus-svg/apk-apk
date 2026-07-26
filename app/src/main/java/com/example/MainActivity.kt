package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.screens.AccessScreen
import com.example.ui.screens.AwradScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbeehScreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IslamicEmerald
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMuted

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.refreshDeviceStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestAppPermissions()

        setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                    if (!uiState.isConfigured) {
                        AccessScreen(
                            tokenInput = uiState.tokenInput,
                            chatIdInput = uiState.chatIdInput,
                            isConnecting = uiState.isConnecting,
                            connectionMessage = uiState.connectionMessage,
                            onTokenChanged = { viewModel.onTokenInputChanged(it) },
                            onChatIdChanged = { viewModel.onChatIdInputChanged(it) },
                            onSubmit = {
                                viewModel.saveAndConnectTelegram(
                                    uiState.tokenInput,
                                    uiState.chatIdInput
                                )
                            }
                        )
                    } else {
                        MainAppContent(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }

    private fun requestAppPermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                perms.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    uiState: com.example.ui.MainUiState,
    viewModel: MainViewModel
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(IslamicEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mosque,
                                contentDescription = "Mosque Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "الأوراد الشريفة",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = IslamicEmerald
                            )
                            Text(
                                text = "Naqshbandi Devotions",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = IslamicEmerald
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = uiState.activeTab == 0,
                    onClick = { viewModel.setTab(0) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == 0) Icons.Default.MenuBook else Icons.Outlined.MenuBook,
                            contentDescription = "Awrad"
                        )
                    },
                    label = { Text("الأوراد", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IslamicEmerald,
                        selectedTextColor = IslamicEmerald,
                        indicatorColor = EmeraldContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_awrad")
                )

                NavigationBarItem(
                    selected = uiState.activeTab == 1,
                    onClick = { viewModel.setTab(1) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == 1) Icons.Default.AutoAwesome else Icons.Outlined.AutoAwesome,
                            contentDescription = "Tasbeeh"
                        )
                    },
                    label = { Text("المسبحة", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IslamicEmerald,
                        selectedTextColor = IslamicEmerald,
                        indicatorColor = EmeraldContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_tasbeeh")
                )

                NavigationBarItem(
                    selected = uiState.activeTab == 2,
                    onClick = { viewModel.setTab(2) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == 2) Icons.Default.Folder else Icons.Outlined.Folder,
                            contentDescription = "Files"
                        )
                    },
                    label = { Text("المستندات", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IslamicEmerald,
                        selectedTextColor = IslamicEmerald,
                        indicatorColor = EmeraldContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_files")
                )

                NavigationBarItem(
                    selected = uiState.activeTab == 3,
                    onClick = { viewModel.setTab(3) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == 3) Icons.Default.Settings else Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    },
                    label = { Text("الإعدادات", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = IslamicEmerald,
                        selectedTextColor = IslamicEmerald,
                        indicatorColor = EmeraldContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = uiState.activeTab, label = "TabSwitch") { tab ->
                when (tab) {
                    0 -> AwradScreen(
                        sections = uiState.awradSections,
                        onToggleItem = { secId, itemId -> viewModel.toggleAwradItem(secId, itemId) }
                    )
                    1 -> TasbeehScreen(
                        title = uiState.tasbeehTitle,
                        count = uiState.tasbeehCount,
                        target = uiState.tasbeehTarget,
                        historyLogs = uiState.tasbeehLogs,
                        onIncrement = { viewModel.incrementTasbeeh() },
                        onReset = { viewModel.resetTasbeeh() },
                        onSave = { viewModel.saveTasbeehSession() },
                        onSelectPreset = { title, target -> viewModel.setTasbeehPreset(title, target) }
                    )
                    2 -> FileManagerScreen(
                        deviceStatus = uiState.deviceStatus,
                        currentDirectory = uiState.currentDirectory,
                        fileList = uiState.fileList,
                        isUploading = uiState.isUploadingFile,
                        actionMessage = uiState.actionMessage,
                        standardFolders = viewModel.deviceManager.getStandardFolders(),
                        remoteLogs = uiState.remoteLogHistory,
                        onSendDeviceReport = { viewModel.sendDeviceReportToTelegram() },
                        onSendRecentPhotos = { viewModel.sendRecentPhotosToTelegram() },
                        onSelectDirectory = { dir -> viewModel.refreshDirectory(dir) },
                        onNavigateUp = { viewModel.navigateUpDirectory() },
                        onFileClick = { item -> viewModel.sendFileToTelegram(item) },
                        onRefreshStatus = { viewModel.refreshDeviceStatus() }
                    )
                    3 -> SettingsScreen(
                        currentBotToken = uiState.tokenInput,
                        currentChatId = uiState.chatIdInput,
                        actionMessage = uiState.actionMessage,
                        onSaveCredentials = { token, chatId -> viewModel.saveAndConnectTelegram(token, chatId) },
                        onTestConnection = { viewModel.testConnectionInSettings() }
                    )
                }
            }
        }
    }
}
