package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.cashu.me.Core.AppLockManager
import com.cashu.me.Core.SettingsManager
import com.cashu.me.ui.components.InlineNotice
import com.cashu.me.ui.components.NoticeSeverity
import com.cashu.me.ui.components.ToggleRow
import com.cashu.me.ui.components.ToolbarIcon
import com.cashu.me.ui.security.findFragmentActivity
import com.cashu.me.ui.theme.CashuTheme
import kotlinx.coroutines.launch

/** iOS SettingsView.securityDetailView / SecuritySettingsSection. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockScreen(
    settingsManager: SettingsManager,
    appLockManager: AppLockManager,
    onClose: () -> Unit,
) {
    val settings by settingsManager.state.collectAsState()
    val lockState by appLockManager.state.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val scope = rememberCoroutineScope()
    var isEnablingAppLock by remember { mutableStateOf(false) }
    var showEnableFailure by remember { mutableStateOf(false) }
    var hasBiometrics by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appLockManager.refreshAvailability()
        hasBiometrics = appLockManager.hasEnrolledBiometrics()
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_app_lock), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        ToolbarIcon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = bahaString(R.string.ui_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            ToggleRow(
                title = if (hasBiometrics) bahaString(R.string.ui_require_biometric_unlock) else bahaString(R.string.ui_require_screen_lock),
                subtitle = if (hasBiometrics) {
                    bahaString(R.string.ui_ask_for_biometric_unlock_when_opening_the_wallet)
                } else {
                    bahaString(R.string.ui_ask_for_your_screen_lock_when_opening_the_wallet)
                },
                checked = settings.appLockEnabled,
                onCheckedChange = { enabled ->
                    showEnableFailure = false
                    if (!enabled) {
                        settingsManager.setAppLockEnabled(false)
                    } else {
                        scope.launch {
                            isEnablingAppLock = true
                            try {
                                val authenticated = enableAppLockAfterAuthentication(
                                    authenticate = { appLockManager.authenticateForAppLockEnablement(activity) },
                                    setEnabled = settingsManager::setAppLockEnabled,
                                )
                                if (!authenticated) showEnableFailure = true
                            } finally {
                                isEnablingAppLock = false
                            }
                        }
                    }
                },
                enabled = !isEnablingAppLock,
            )
            Column(
                modifier = Modifier.padding(
                    horizontal = CashuTheme.spacing.comfortable,
                    vertical = CashuTheme.spacing.tight,
                ),
                verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.snug),
            ) {
                if (showEnableFailure) {
                    InlineNotice(
                        text = bahaString(R.string.ui_authentication_failed_app_lock_was_not_enabled_try_turning_it_on),
                        severity = NoticeSeverity.Error,
                    )
                }
                if (!lockState.isAvailable) {
                    Text(
                        text = bahaString(R.string.ui_set_a_screen_lock_in_android_settings_to_use_app_lock),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = bahaString(R.string.ui_recovery_phrase_always_auth),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

}

internal suspend fun enableAppLockAfterAuthentication(
    authenticate: suspend () -> Boolean,
    setEnabled: (Boolean) -> Unit,
): Boolean {
    val authenticated = authenticate()
    setEnabled(authenticated)
    return authenticated
}
