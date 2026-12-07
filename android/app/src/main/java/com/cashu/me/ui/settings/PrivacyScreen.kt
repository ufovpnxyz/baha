package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.ui.res.stringResource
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.cashu.me.Core.SettingsManager
import com.cashu.me.ui.components.ToggleRow
import com.cashu.me.ui.components.ToolbarIcon
import com.cashu.me.ui.theme.CashuTheme

/** iOS PrivacySettingsSection — same toggles, order, copy, and footer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    settingsManager: SettingsManager,
    onClose: () -> Unit,
) {
    val settings by settingsManager.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_privacy), style = MaterialTheme.typography.titleMedium) },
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
                title = bahaString(R.string.ui_check_incoming_invoice),
                checked = settings.checkIncomingInvoices,
                onCheckedChange = settingsManager::setCheckIncomingInvoices,
            )
            ToggleRow(
                title = bahaString(R.string.ui_check_all_invoices),
                checked = settings.periodicallyCheckIncomingInvoices,
                onCheckedChange = settingsManager::setPeriodicallyCheckIncomingInvoices,
                enabled = settings.checkIncomingInvoices,
                modifier = Modifier.alpha(if (settings.checkIncomingInvoices) 1f else 0.5f),
            )
            ToggleRow(
                title = bahaString(R.string.ui_check_sent_ecash),
                checked = settings.checkSentTokens,
                onCheckedChange = settingsManager::setCheckSentTokens,
            )
            ToggleRow(
                title = bahaString(R.string.ui_use_websockets),
                subtitle = bahaString(R.string.ui_required_for_nostr_discovery_and_live_invoice_updates),
                checked = settings.useWebsockets,
                onCheckedChange = settingsManager::setUseWebsockets,
            )
            ToggleRow(
                title = bahaString(R.string.ui_listen_for_payment_requests),
                subtitle = bahaString(R.string.ui_receives_ecash_sent_to_your_nostr_key_while_the_app_is_open),
                checked = settings.enablePaymentRequests,
                onCheckedChange = settingsManager::setEnablePaymentRequests,
            )
            ToggleRow(
                title = bahaString(R.string.ui_claim_received_ecash_automatically),
                subtitle = bahaString(R.string.ui_off_asks_you_to_confirm_each_incoming_payment_before_it_s_claimed),
                checked = settings.receivePaymentRequestsAutomatically,
                onCheckedChange = settingsManager::setReceivePaymentRequestsAutomatically,
                enabled = settings.enablePaymentRequests,
                modifier = Modifier.alpha(if (settings.enablePaymentRequests) 1f else 0.5f),
            )
            ToggleRow(
                title = bahaString(R.string.ui_send_crash_reports),
                subtitle = bahaString(R.string.ui_crash_report_details),
                checked = settings.sentryEnabled,
                onCheckedChange = settingsManager::setSentryEnabled,
            )
            Text(
                text = bahaString(R.string.ui_these_settings_affect_your_privacy_and_wallet_responsiveness),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = CashuTheme.spacing.comfortable,
                    vertical = CashuTheme.spacing.tight,
                ),
            )
        }
    }
}
