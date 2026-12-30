package com.powerlock.security

import android.Manifest
import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.powerlock.security.model.FixAction
import com.powerlock.security.security.AuthManager
import com.powerlock.security.security.AuthOutcome
import com.powerlock.security.security.PolicyResult
import com.powerlock.security.ui.components.CyberBackground
import com.powerlock.security.ui.components.DeviceOwnerGuideDialog
import com.powerlock.security.ui.components.DiagnosticsDialog
import com.powerlock.security.ui.components.PasscodeSetupDialog
import com.powerlock.security.ui.screens.EventsScreen
import com.powerlock.security.ui.screens.GuardLockScreen
import com.powerlock.security.ui.screens.HomeScreen
import com.powerlock.security.ui.screens.PermissionsScreen
import com.powerlock.security.ui.screens.SettingsScreen
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.theme.PowerLockTheme
import com.powerlock.security.ui.util.protectionAccentColor
import com.powerlock.security.ui.util.tierLabel
import com.powerlock.security.ui.viewmodel.PowerLockViewModel
import kotlinx.coroutines.launch

private enum class PowerLockTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home),
    EVENTS("events", R.string.nav_events, Icons.Rounded.History),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings),
    PERMISSIONS("permissions", R.string.nav_permissions, Icons.Rounded.VerifiedUser)
}

class MainActivity : AppCompatActivity() {

    private val viewModel: PowerLockViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refresh()
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refresh()
        }

    private val deviceAdminLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PowerLockTheme {
                PowerLockRoot(
                    viewModel = viewModel,
                    onRequestAuth = { subtitleRes, onVerified, onMessage ->
                        runWithDeviceAuth(
                            subtitle = getString(subtitleRes),
                            onVerified = onVerified,
                            onMessage = onMessage
                        )
                    },
                    onRequestNotifications = ::requestNotificationsPermission,
                    onRequestCamera = ::requestCameraPermission,
                    onActivateDeviceAdmin = ::launchDeviceAdminActivation,
                    onOpenSecuritySettings = ::openSecuritySettings,
                    onOpenBiometricSettings = ::openBiometricEnrollment,
                    onRequestBatteryExemption = ::requestIgnoreBatteryOptimization,
                    onAlarmWindowState = ::applyAlarmWindowFlags
                )
            }
        }
    }

    private fun runWithDeviceAuth(
        subtitle: String,
        onVerified: () -> Unit,
        onMessage: (String) -> Unit
    ) {
        AuthManager.authenticate(
            activity = this,
            title = getString(R.string.auth_prompt_title),
            subtitle = subtitle,
            description = getString(R.string.auth_prompt_description)
        ) { outcome ->
            when (outcome) {
                is AuthOutcome.Success -> {
                    viewModel.onAuthSuccess(outcome.method)
                    onVerified()
                }
                is AuthOutcome.Failed -> {
                    val lockedNow = viewModel.onAuthFailure(outcome.reason, outcome.isLockout)
                    val msg = if (lockedNow) {
                        getString(R.string.msg_auto_locked_after_failures)
                    } else if (outcome.isLockout) {
                        getString(R.string.msg_auth_lockout)
                    } else {
                        getString(R.string.msg_auth_failed)
                    }
                    onMessage(msg)
                }
                is AuthOutcome.Cancelled -> {
                    viewModel.onAuthCancelled(outcome.reason)
                    onMessage(getString(R.string.msg_auth_cancelled))
                }
                AuthOutcome.NoDeviceLockConfigured -> {
                    onMessage(getString(R.string.msg_no_device_lock_configured))
                    openSecuritySettings()
                }
            }
        }
    }

    private fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            safeStartActivity(intent)
        }
    }

    private fun requestCameraPermission() {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun applyAlarmWindowFlags(keepVisibleOverLock: Boolean) {
        if (keepVisibleOverLock) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            setShowWhenLocked(false)
            setTurnScreenOn(false)
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun launchDeviceAdminActivation() {
        val intent = viewModel.buildDeviceAdminIntent()
        try {
            deviceAdminLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            openSecuritySettings()
        }
    }

    private fun openSecuritySettings() {
        val intent = Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD)
        if (!safeStartActivity(intent)) {
            safeStartActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        }
    }

    private fun openBiometricEnrollment() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val enrollIntent = Intent(Settings.ACTION_BIOMETRIC_ENROLL)
            if (safeStartActivity(enrollIntent)) return
        }
        safeStartActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimization() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        if (!safeStartActivity(intent)) {
            safeStartActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun safeStartActivity(intent: Intent): Boolean {
        return try {
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

@Composable
private fun PowerLockRoot(
    viewModel: PowerLockViewModel,
    onRequestAuth: (subtitleRes: Int, onVerified: () -> Unit, onMessage: (String) -> Unit) -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onActivateDeviceAdmin: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onAlarmWindowState: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    // Refresh live OS permissions/status whenever returning from system settings or dialogs
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep Guard/Alarm visible over lock screen when active
    LaunchedEffect(state.isAlarmActive, state.isGuardLocked) {
        onAlarmWindowState(state.isAlarmActive || state.isGuardLocked)
    }

    val accentColor = protectionAccentColor(state.settings.isProtectionEnabled, state.score.tier)
    val msgProtectionEnabled = stringResource(R.string.msg_protection_enabled)
    val msgProtectionEnabledNoService = stringResource(R.string.msg_protection_enabled_service_limited)
    val msgProtectionDisabled = stringResource(R.string.msg_protection_disabled)
    val msgAuthTestSuccess = stringResource(R.string.msg_auth_test_success)
    val msgSettingsSaved = stringResource(R.string.msg_settings_saved)
    val msgLogCleared = stringResource(R.string.msg_log_cleared)
    val msgAdminRemoved = stringResource(R.string.msg_admin_removed)
    val msgCommandCopied = stringResource(R.string.msg_command_copied)
    val msgPolicyFailed = stringResource(R.string.msg_policy_failed)
    val msgPasscodeSaved = stringResource(R.string.msg_passcode_saved)
    val msgCounterReset = stringResource(R.string.msg_counter_reset)
    val msgPhotoDeleted = stringResource(R.string.msg_photo_deleted)
    val msgAllPhotosDeleted = stringResource(R.string.msg_all_photos_deleted)

    CyberBackground(accentColor = accentColor) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xD90A1221),
                    border = BorderStroke(1.dp, PowerLockColors.GlassBorderSubtle)
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        PowerLockTab.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(tab.labelRes),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PowerLockColors.ElectricBlue,
                                    selectedTextColor = PowerLockColors.ElectricBlue,
                                    indicatorColor = PowerLockColors.ElectricBlue.copy(alpha = 0.16f),
                                    unselectedIconColor = PowerLockColors.TextMuted,
                                    unselectedTextColor = PowerLockColors.TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = PowerLockTab.HOME.route
                ) {
                    composable(PowerLockTab.HOME.route) {
                        HomeScreen(
                            state = state,
                            onEnableProtection = {
                                if (!state.snapshot.areNotificationsEnabled || !state.snapshot.isNotificationPermissionGranted) {
                                    onRequestNotifications()
                                }
                                val serviceStarted = viewModel.enableProtection()
                                showMessage(
                                    if (serviceStarted) msgProtectionEnabled else msgProtectionEnabledNoService
                                )
                            },
                            onDisableProtection = {
                                onRequestAuth(
                                    R.string.auth_reason_disable_protection,
                                    {
                                        viewModel.disableProtection()
                                        showMessage(msgProtectionDisabled)
                                    },
                                    ::showMessage
                                )
                            },
                            onOpenGuardScreen = {
                                if (state.settings.hasGuardPasscode) {
                                    viewModel.openGuardScreen()
                                } else {
                                    viewModel.openPasscodeSetupDialog()
                                }
                            },
                            onEmergencyLock = {
                                if (state.snapshot.isDeviceAdminActive) {
                                    val result = viewModel.emergencyLockNow()
                                    if (result is PolicyResult.Failure) {
                                        showMessage("$msgPolicyFailed: ${result.reason}")
                                    }
                                } else {
                                    onActivateDeviceAdmin()
                                }
                            },
                            onRunDiagnostics = { viewModel.runDiagnostics() },
                            onOpenPermissions = {
                                navController.navigate(PowerLockTab.PERMISSIONS.route) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(PowerLockTab.EVENTS.route) {
                        EventsScreen(
                            state = state,
                            loadDecryptedBitmap = { photo -> viewModel.loadDecryptedBitmap(photo) },
                            onDeletePhoto = { photoId ->
                                viewModel.deleteIntruderPhoto(photoId)
                                showMessage(msgPhotoDeleted)
                            },
                            onDeleteAllPhotos = {
                                viewModel.deleteAllIntruderPhotos()
                                showMessage(msgAllPhotosDeleted)
                            },
                            onClearLogAuthenticated = {
                                onRequestAuth(
                                    R.string.auth_reason_clear_log,
                                    {
                                        viewModel.clearEventLog()
                                        showMessage(msgLogCleared)
                                    },
                                    ::showMessage
                                )
                            }
                        )
                    }

                    composable(PowerLockTab.SETTINGS.route) {
                        SettingsScreen(
                            state = state,
                            onToggleAutoStart = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setAutoStartOnBoot(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleNotifyOnDisable = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setNotifyOnDisable(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleLockOnFailedAuth = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setLockOnFailedAuth(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onSelectThreshold = { threshold ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setFailedAuthThreshold(threshold)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleIntruderDetection = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setIntruderDetectionEnabled(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleCaptureOnFailed = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        if (enabled && !state.snapshot.isCameraPermissionGranted) {
                                            onRequestCamera()
                                        }
                                        viewModel.setCaptureOnFailedAttempt(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleAlarmOnThree = { enabled ->
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.setAlarmOnThreeAttempts(enabled)
                                        showMessage(msgSettingsSaved)
                                    },
                                    ::showMessage
                                )
                            },
                            onSetupGuardPasscode = {
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    { viewModel.openPasscodeSetupDialog() },
                                    ::showMessage
                                )
                            },
                            onResetFailedCounter = {
                                onRequestAuth(
                                    R.string.auth_reason_change_settings,
                                    {
                                        viewModel.resetFailedAttemptsCounter()
                                        showMessage(msgCounterReset)
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleDisallowSafeBoot = { disallow ->
                                onRequestAuth(
                                    R.string.auth_reason_change_policy,
                                    {
                                        val res = viewModel.setDisallowSafeBoot(disallow)
                                        if (res is PolicyResult.Success) showMessage(msgSettingsSaved)
                                        else if (res is PolicyResult.Failure) showMessage("$msgPolicyFailed: ${res.reason}")
                                    },
                                    ::showMessage
                                )
                            },
                            onToggleDisallowFactoryReset = { disallow ->
                                onRequestAuth(
                                    R.string.auth_reason_change_policy,
                                    {
                                        val res = viewModel.setDisallowFactoryReset(disallow)
                                        if (res is PolicyResult.Success) showMessage(msgSettingsSaved)
                                        else if (res is PolicyResult.Failure) showMessage("$msgPolicyFailed: ${res.reason}")
                                    },
                                    ::showMessage
                                )
                            },
                            onOpenDeviceOwnerGuide = { viewModel.openDeviceOwnerGuide() },
                            onSelectLanguage = { lang -> viewModel.setAppLanguage(lang) },
                            onRunDiagnostics = { viewModel.runDiagnostics() },
                            onTestAuthNow = {
                                onRequestAuth(
                                    R.string.auth_reason_test,
                                    { showMessage(msgAuthTestSuccess) },
                                    ::showMessage
                                )
                            }
                        )
                    }

                    composable(PowerLockTab.PERMISSIONS.route) {
                        PermissionsScreen(
                            state = state,
                            onOpenSecuritySettings = onOpenSecuritySettings,
                            onOpenBiometricSettings = onOpenBiometricSettings,
                            onActivateDeviceAdmin = onActivateDeviceAdmin,
                            onDeactivateDeviceAdmin = {
                                onRequestAuth(
                                    R.string.auth_reason_revoke_admin,
                                    {
                                        val res = viewModel.removeDeviceAdmin()
                                        if (res is PolicyResult.Success) showMessage(msgAdminRemoved)
                                        else if (res is PolicyResult.Failure) showMessage("$msgPolicyFailed: ${res.reason}")
                                    },
                                    ::showMessage
                                )
                            },
                            onOpenDeviceOwnerGuide = { viewModel.openDeviceOwnerGuide() },
                            onRequestNotifications = onRequestNotifications,
                            onRequestCamera = onRequestCamera,
                            onRequestBatteryExemption = onRequestBatteryExemption
                        )
                    }
                }
            }
        }

        if (state.showDiagnosticsDialog) {
            DiagnosticsDialog(
                score = state.score.score,
                tierText = tierLabel(state.score.tier),
                checks = state.diagnostics,
                onFixAction = { fix ->
                    viewModel.dismissDiagnosticsDialog()
                    when (fix) {
                        FixAction.ENABLE_PROTECTION -> {
                            viewModel.enableProtection()
                            showMessage(msgProtectionEnabled)
                        }
                        FixAction.SETUP_SCREEN_LOCK -> onOpenSecuritySettings()
                        FixAction.SETUP_BIOMETRIC -> onOpenBiometricSettings()
                        FixAction.ACTIVATE_DEVICE_ADMIN -> onActivateDeviceAdmin()
                        FixAction.VIEW_DEVICE_OWNER_GUIDE -> viewModel.openDeviceOwnerGuide()
                        FixAction.ENABLE_NOTIFICATIONS -> onRequestNotifications()
                        FixAction.ENABLE_CAMERA -> onRequestCamera()
                        FixAction.SETUP_GUARD_PASSCODE -> viewModel.openPasscodeSetupDialog()
                        FixAction.IGNORE_BATTERY_OPTIMIZATION -> onRequestBatteryExemption()
                        FixAction.TEST_AUTH -> onRequestAuth(
                            R.string.auth_reason_test,
                            { showMessage(msgAuthTestSuccess) },
                            ::showMessage
                        )
                        FixAction.NONE -> Unit
                    }
                },
                onDismiss = { viewModel.dismissDiagnosticsDialog() }
            )
        }

        if (state.showDeviceOwnerGuideDialog) {
            DeviceOwnerGuideDialog(
                adbCommand = state.deviceOwnerAdbCommand,
                isAlreadyOwner = state.snapshot.isDeviceOwnerActive,
                onCopied = { showMessage(msgCommandCopied) },
                onDismiss = { viewModel.dismissDeviceOwnerGuide() }
            )
        }

        if (state.showPasscodeSetupDialog) {
            PasscodeSetupDialog(
                onSave = { pin ->
                    if (viewModel.setGuardPasscode(pin)) {
                        showMessage(msgPasscodeSaved)
                    }
                },
                onDismiss = { viewModel.dismissPasscodeSetupDialog() }
            )
        }

        // Full-Screen Active Guard Protection UI & 5-Second Red Alarm Overlay
        if (state.isGuardLocked) {
            GuardLockScreen(
                state = state,
                onSubmitPasscode = { pin ->
                    viewModel.submitGuardPasscode(lifecycleOwner, pin)
                },
                onUnlockWithBiometric = {
                    onRequestAuth(
                        R.string.auth_reason_unlock_guard,
                        { viewModel.unlockGuardWithDeviceAuth("DEVICE_AUTH") },
                        ::showMessage
                    )
                },
                onSetupPasscode = { viewModel.openPasscodeSetupDialog() }
            )
        }
    }
}
