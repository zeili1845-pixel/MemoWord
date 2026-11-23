package com.momeword.app

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.momeword.app.data.repository.StudyQueueScope
import com.momeword.app.domain.model.StudyItemType
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.notification.ReviewNotificationHelper
import com.momeword.app.ui.MomeWordRoot
import com.momeword.app.ui.MomeWordViewModel
import com.momeword.app.ui.theme.MomeWordTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: MomeWordViewModel by viewModels()

    private val importWordbookLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importWordbook(uri)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }

    private val restoreBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(uri)
        }
    }

    private val pickCustomIconLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomAppIcon(uri)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* UI reads live permission state cleanly */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (settings.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            MomeWordTheme(themePreference = settings.themePreference) {
                MomeWordRoot(
                    viewModel = viewModel,
                    onLaunchImportPicker = {
                        importWordbookLauncher.launch(
                            arrayOf(
                                "text/*",
                                "application/json",
                                "application/zip",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    },
                    onLaunchExportBackup = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportBackupLauncher.launch("MomeWord_Backup_$stamp.json")
                    },
                    onLaunchRestoreBackup = {
                        restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onLaunchPickCustomIcon = {
                        pickCustomIconLauncher.launch("image/*")
                    },
                    onOpenAppSystemSettings = {
                        openAppDetailsSettings()
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (!ReviewNotificationHelper.canPostNotifications(this)) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings()
                            }
                        } else {
                            openNotificationSettings()
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshElapsedCustomSchedules()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val action = intent?.getStringExtra(ReviewNotificationHelper.EXTRA_DEEP_LINK_ACTION) ?: return
        when (action) {
            ReviewNotificationHelper.ACTION_OPEN_CUSTOM_ITEM -> {
                val typeKey = intent.getStringExtra(ReviewNotificationHelper.EXTRA_ITEM_TYPE) ?: return
                val itemId = intent.getLongExtra(ReviewNotificationHelper.EXTRA_ITEM_ID, -1L)
                if (itemId > 0L) {
                    viewModel.startStudySession(focusItem = StudyItemType.fromKey(typeKey) to itemId)
                }
            }
            ReviewNotificationHelper.ACTION_OPEN_CURVE_REVIEW -> {
                viewModel.startStudySession(scope = StudyQueueScope.DUE_ONLY)
            }
        }
    }

    private fun openNotificationSettings() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
            )
        }
    }

    private fun openAppDetailsSettings() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            )
        }
    }
}
