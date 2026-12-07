package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import com.cashu.me.Core.localizedDigits
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cashu.me.Core.AppLockManager
import com.cashu.me.Core.LockedReceiveRequest
import com.cashu.me.Core.NostrService
import com.cashu.me.Core.SettingsManager
import com.cashu.me.ui.components.NavRow
import com.cashu.me.ui.components.SectionHeader
import com.cashu.me.ui.components.SettingsFooterText
import com.cashu.me.ui.components.ToggleRow
import com.cashu.me.ui.components.ToolbarIcon
import com.cashu.me.ui.theme.CashuTheme

/** A QR payload the hub is currently presenting. */
private data class QrPayload(val title: String, val content: String)

/**
 * The "Locked Ecash" settings hub (iOS P2PKSettingsSection): explains P2PK in
 * plain language and surfaces the recoverable seed-derived primary key.
 * Disposable device-only keys live on the pushed Advanced Keys screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun P2PKScreen(
    settingsManager: SettingsManager,
    nostrService: NostrService,
    appLockManager: AppLockManager,
    onOpenAdvancedKeys: () -> Unit,
    onClose: () -> Unit,
) {
    val settings by settingsManager.state.collectAsState()
    // Recompute when the Nostr identity settles (seed key becomes available).
    val nostrState by nostrService.state.collectAsState()
    val primaryKey = remember(nostrState) { settingsManager.primaryP2PKKeyInfo() }

    var showExplainer by remember { mutableStateOf(false) }
    var activeQr by remember { mutableStateOf<QrPayload?>(null) }
    var showPrivateKeyBackup by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_locked_ecash), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        ToolbarIcon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = bahaString(R.string.ui_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showExplainer = true }) {
                        ToolbarIcon(Icons.Outlined.Info, contentDescription = bahaString(R.string.ui_how_locking_works))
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
            Text(
                text = bahaString(R.string.ui_lock_ecash_to_a_key_so_only_its_holder_can_claim_it_even_if_the_t),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = CashuTheme.spacing.comfortable,
                    vertical = CashuTheme.spacing.snug,
                ),
            )
            Spacer(Modifier.height(CashuTheme.spacing.default))

            SectionHeader(stringResource(R.string.ui_your_key_2))
            if (primaryKey != null) {
                KeyCard(
                    title = bahaString(R.string.ui_your_key_2),
                    pubkey = primaryKey.publicKey,
                    status = KeyCardStatus.SeedBacked,
                    actions = listOf(
                        KeyCardAction(bahaString(R.string.ui_show_qr_short), Icons.Outlined.QrCode) {
                            val locked = LockedReceiveRequest.build(nostrService, settingsManager)
                            activeQr = if (locked != null) {
                                QrPayload("Receive Locked Ecash", locked)
                            } else {
                                // No Nostr transport available — fall back to the raw key.
                                QrPayload("Your Key", P2PKKeyDisplay.canonical(primaryKey.publicKey))
                            }
                        },
                        KeyCardAction(bahaString(R.string.ui_reveal_key), Icons.Outlined.Visibility) {
                            showPrivateKeyBackup = true
                        },
                    ),
                    modifier = Modifier.padding(horizontal = CashuTheme.spacing.comfortable),
                )
            } else {
                Text(
                    text = bahaString(R.string.ui_your_key_appears_once_your_wallet_finishes_setting_up),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CashuTheme.spacing.comfortable),
                )
            }
            SettingsFooterText(
                bahaString(R.string.ui_locked_ecash_qr_help),
            )

            SectionHeader(stringResource(R.string.ui_when_sending))
            ToggleRow(
                title = bahaString(R.string.ui_quick_lock_to_my_key),
                subtitle = bahaString(R.string.ui_show_a_u201clock_to_my_key_u201d_shortcut_when_sending_ecash),
                checked = settings.showP2PKButtonInDrawer,
                onCheckedChange = settingsManager::setShowP2PKButtonInDrawer,
            )

            Spacer(Modifier.height(CashuTheme.spacing.default))
            NavRow(
                title = bahaString(R.string.ui_advanced_keys_2),
                subtitle = advancedKeysSubtitle(settings.p2pkKeys.size),
                leadingIcon = Icons.Outlined.MoreHoriz,
                onClick = onOpenAdvancedKeys,
            )
            Spacer(Modifier.height(CashuTheme.spacing.section))
        }
    }

    if (showExplainer) {
        LockedEcashExplainerSheet(onDismiss = { showExplainer = false })
    }
    activeQr?.let { payload ->
        QrDetailSheet(
            title = payload.title,
            content = payload.content,
            onDismiss = { activeQr = null },
        )
    }
    if (showPrivateKeyBackup && primaryKey != null) {
        PrivateKeyRevealSheet(
            title = bahaString(R.string.ui_your_key),
            loadNsec = { P2PKKeyDisplay.nsec(primaryKey.privateKeyHex) },
            appLockManager = appLockManager,
            onDismiss = { showPrivateKeyBackup = false },
        )
    }
}

internal fun advancedKeysSubtitle(count: Int): String = when (count) {
    0 -> bahaString(R.string.ui_add_device_only_key)
    1 -> bahaString(R.string.ui_one_device_key)
    else -> bahaString(R.string.ui_device_key_count, count.toString().localizedDigits())
}
