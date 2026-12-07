package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.ui.res.stringResource
import com.cashu.me.ui.components.openExternal
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.cashu.me.BuildConfig
import com.cashu.me.Core.BahaLocale
import com.cashu.me.Core.PriceService
import com.cashu.me.Core.localizedDigits
import com.cashu.me.Core.SettingsManager
import com.cashu.me.Core.WalletManager
import com.cashu.me.ui.components.ActionConfirmationSheet
import com.cashu.me.ui.components.NavRow
import com.cashu.me.ui.components.SectionHeader
import com.cashu.me.ui.components.ToolbarIcon
import com.cashu.me.ui.theme.CashuTheme
import com.cashu.me.ui.testing.UiTestTags

/**
 * Settings root — section order, rows, and copy mirror iOS SettingsView:
 * Display · Backup & Security · Payments · Integrations · Privacy · About ·
 * Danger, with the version footer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    walletManager: WalletManager,
    settingsManager: SettingsManager,
    priceService: PriceService,
    onClose: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAppLock: () -> Unit,
    onOpenLightning: () -> Unit,
    onOpenLockedEcash: () -> Unit,
    onOpenNostr: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,
    contentPadding: PaddingValues,
    onOpenContactless: () -> Unit = {},
) {
    val context = LocalContext.current
    val settings by settingsManager.state.collectAsState()
    val deletion = walletManager.deletionAction
    val deleting by deletion.running.collectAsState()
    val deletionError by deletion.error.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(deletionError) {
        deletionError?.let { message ->
            snackbar.showSnackbar(message)
            deletion.acknowledgeError(message)
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var currencyPickerOpen by remember { mutableStateOf(false) }
    var languagePickerOpen by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = Modifier
            .testTag(UiTestTags.SettingsScreen)
            .padding(contentPadding)
            // The shell scaffold's padding already carries the status-bar inset;
            // consume it so the nested TopAppBar doesn't apply it a second time.
            .consumeWindowInsets(contentPadding),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.ui_settings), style = CashuTheme.type.sheetTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        ToolbarIcon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = bahaString(R.string.ui_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag(UiTestTags.SettingsList),
            // Generous bottom inset so the footer clears the navigation bar.
            contentPadding = PaddingValues(bottom = CashuTheme.spacing.section + CashuTheme.spacing.snug),
        ) {
            item("display-header") { SectionHeader(stringResource(R.string.ui_display)) }
            item("language") {
                NavRow(
                    title = stringResource(R.string.baha_language),
                    leadingIcon = Icons.Outlined.Public,
                    trailingValue = stringResource(
                        if (BahaLocale.current.language == "fa") R.string.baha_language_fa
                        else R.string.baha_language_en,
                    ),
                    onClick = { languagePickerOpen = true },
                )
            }
            item("currency") {
                NavRow(
                    title = bahaString(R.string.ui_currency),
                    leadingIcon = Icons.Outlined.Payments,
                    trailingValue = if (settings.showFiatBalance) settings.bitcoinPriceCurrency else stringResource(R.string.ui_sats_only),
                    onClick = { currencyPickerOpen = true },
                )
            }

            item("backup-header") { SectionHeader(stringResource(R.string.ui_backup_security)) }
            item("backup-restore") {
                NavRow(
                    title = bahaString(R.string.ui_backup_restore),
                    leadingIcon = Icons.Outlined.VpnKey,
                    onClick = onOpenBackupRestore,
                )
            }
            item("app-lock") {
                NavRow(
                    title = bahaString(R.string.ui_app_lock),
                    leadingIcon = Icons.Outlined.Security,
                    onClick = onOpenAppLock,
                )
            }

            item("payments-header") { SectionHeader(stringResource(R.string.ui_payments)) }
            item("contactless") {
                NavRow(title = bahaString(R.string.ui_contactless), leadingIcon = Icons.Outlined.Payments, onClick = onOpenContactless)
            }
            item("lightning") {
                NavRow(
                    title = bahaString(R.string.ui_lightning),
                    leadingIcon = Icons.Outlined.Bolt,
                    onClick = onOpenLightning,
                )
            }
            item("locked-ecash") {
                NavRow(
                    title = bahaString(R.string.ui_locked_ecash),
                    leadingIcon = Icons.Outlined.Lock,
                    onClick = onOpenLockedEcash,
                )
            }

            item("integrations-header") { SectionHeader(stringResource(R.string.ui_integrations)) }
            item("nostr") {
                NavRow(
                    title = bahaString(R.string.ui_nostr),
                    leadingIcon = Icons.Outlined.AccountCircle,
                    onClick = onOpenNostr,
                )
            }

            item("privacy-header") { SectionHeader(stringResource(R.string.ui_privacy)) }
            item("privacy") {
                NavRow(
                    title = bahaString(R.string.ui_privacy),
                    leadingIcon = Icons.Outlined.VisibilityOff,
                    onClick = onOpenPrivacy,
                )
            }

            item("about-header") { SectionHeader(stringResource(R.string.ui_about)) }
            item("learn") {
                NavRow(
                    title = bahaString(R.string.ui_learn_about_cashu),
                    leadingIcon = Icons.Outlined.Public,
                    trailingIcon = Icons.Outlined.ArrowOutward,
                    onClick = { context.openExternal("https://cashu.space") },
                )
            }
            item("specs") {
                NavRow(
                    title = bahaString(R.string.ui_protocol_specs_nuts),
                    leadingIcon = Icons.Outlined.Description,
                    trailingIcon = Icons.Outlined.ArrowOutward,
                    onClick = { context.openExternal("https://github.com/cashubtc/nuts") },
                )
            }

            item("licenses") {
                NavRow(
                    title = bahaString(R.string.ui_licenses),
                    leadingIcon = Icons.Outlined.Description,
                    onClick = onOpenLicenses,
                )
            }

            item("danger-header") { SectionHeader(stringResource(R.string.ui_danger)) }
            item("delete") {
                NavRow(
                    title = bahaString(R.string.ui_delete_wallet),
                    leadingIcon = Icons.Outlined.DeleteOutline,
                    onClick = { if (!deleting) confirmDelete = true },
                    enabled = !deleting,
                    tint = MaterialTheme.colorScheme.error,
                    showChevron = false,
                )
            }

            item("footer") {
                Spacer(Modifier.height(CashuTheme.spacing.section))
                Text(
                    text = stringResource(R.string.baha_version, BuildConfig.VERSION_NAME.localizedDigits()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (languagePickerOpen) {
        LanguagePicker(onDismiss = { languagePickerOpen = false })
    }

    if (currencyPickerOpen) {
        CurrencyPickerSheet(
            settingsManager = settingsManager,
            priceService = priceService,
            onDismiss = { currencyPickerOpen = false },
        )
    }

    if (confirmDelete) {
        ActionConfirmationSheet(
            title = bahaString(R.string.ui_delete_wallet_2),
            message = bahaString(R.string.ui_this_deletes_the_wallet_from_this_device_make_sure_you_have_backe),
            actionLabel = bahaString(R.string.ui_delete),
            destructive = true,
            onConfirm = {
                confirmDelete = false
                deletion.submit()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
