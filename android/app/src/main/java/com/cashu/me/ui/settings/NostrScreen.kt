package com.cashu.me.ui.settings

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.cashu.me.Core.Wallet.ActionErrorMessages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.cashu.me.Core.AppLockManager
import com.cashu.me.Core.NostrService
import com.cashu.me.Core.NostrSignerSelectionAction
import com.cashu.me.Core.NostrSignerType
import com.cashu.me.Core.NwcManager
import com.cashu.me.Core.RelayAddResult
import com.cashu.me.Core.SettingsManager
import com.cashu.me.Core.nostrSignerSelectionAction
import com.cashu.me.ui.components.ActionConfirmationSheet
import com.cashu.me.ui.components.CashuTextField
import com.cashu.me.ui.components.InlineNotice
import com.cashu.me.ui.components.LocalConfirmationToastController
import com.cashu.me.ui.components.NavRow
import com.cashu.me.ui.components.NoticeSeverity
import com.cashu.me.ui.components.PrimaryButton
import com.cashu.me.ui.components.SecondaryButton
import com.cashu.me.ui.components.SectionHeader
import com.cashu.me.ui.components.SettingsFooterText
import com.cashu.me.ui.components.SheetHeader
import com.cashu.me.ui.components.ToolbarIcon
import com.cashu.me.ui.theme.CashuTheme

/** Shown inside the reveal sheet, at the moment the key is about to be exposed. */
internal const val NostrPrivateKeyWarningText =
    "Anyone with this key can control your Lightning address. Never share it."

internal enum class NostrIdentityMutation(
    val progressMessage: String,
) {
    SwitchSigner("Updating Nostr key source…"),
    ImportKey("Importing Nostr key…"),
    GenerateKey("Generating a new Nostr key…"),
    ResetKey("Resetting to the wallet seed…"),
    ;

    fun failureMessage(error: Throwable): String {
        val context = when (this) {
            ImportKey -> ActionErrorMessages.Context.KeyImport
            GenerateKey -> ActionErrorMessages.Context.KeyGenerate
            else -> ActionErrorMessages.Context.KeyUpdate
        }
        val detail = ActionErrorMessages.message(error, context)
        return "$detail Your current identity was not changed."
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NostrScreen(
    nostrService: NostrService,
    settingsManager: SettingsManager,
    nwcManager: NwcManager,
    appLockManager: AppLockManager,
    onOpenWalletConnect: () -> Unit,
    onClose: () -> Unit,
) {
    val nostrState by nostrService.state.collectAsState()
    val settings by settingsManager.state.collectAsState()
    val nwcState by nwcManager.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val confirmationToastController = LocalConfirmationToastController.current
    val scope = rememberCoroutineScope()
    var showNsecReveal by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importInput by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var relayInput by remember { mutableStateOf("") }
    var addRelayError by remember { mutableStateOf<String?>(null) }
    var showRelayResetConfirm by remember { mutableStateOf(false) }
    var showMissingCustomKeyChoice by remember { mutableStateOf(false) }
    var showGenerateConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var identityMutation by remember { mutableStateOf<NostrIdentityMutation?>(null) }
    var identityMutationError by remember { mutableStateOf<String?>(null) }

    fun submitRelay() {
        when (val result = settingsManager.addRelay(relayInput)) {
            null -> Unit
            is RelayAddResult.Added -> {
                relayInput = ""
                addRelayError = null
            }
            is RelayAddResult.Rejected -> addRelayError = result.message
        }
    }

    fun performIdentityMutation(
        mutation: NostrIdentityMutation,
        operation: () -> Unit,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = { identityMutationError = it },
    ) {
        if (identityMutation != null) return
        identityMutation = mutation
        identityMutationError = null
        scope.launch {
            try {
                withContext(Dispatchers.Default) { operation() }
                onSuccess()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onFailure(mutation.failureMessage(error))
            } finally {
                identityMutation = null
            }
        }
    }
    var pendingSignerType by remember { mutableStateOf<NostrSignerType?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ui_nostr), style = MaterialTheme.typography.titleMedium) },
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
            Text(
                text = bahaString(R.string.ui_nostr_features),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = CashuTheme.spacing.comfortable,
                    vertical = CashuTheme.spacing.snug,
                ),
            )
            Spacer(Modifier.height(CashuTheme.spacing.default))

            NostrKeySection(
                npub = nostrState.npub,
                publicKeyHex = nostrState.publicKeyHex,
                isReady = nostrState.isInitialized && nostrState.npub.isNotBlank(),
                signerType = nostrState.signerType,
                isMutating = identityMutation != null,
                progressMessage = identityMutation?.progressMessage,
                errorMessage = identityMutationError,
                onRevealNsec = { showNsecReveal = true },
                onSelectSigner = { kind ->
                    when (
                        nostrSignerSelectionAction(
                            current = nostrState.signerType,
                            requested = kind,
                            hasCustomKey = nostrService.hasCustomPrivateKey(),
                        )
                    ) {
                        NostrSignerSelectionAction.NoChange -> Unit
                        NostrSignerSelectionAction.ChooseCustomKey ->
                            showMissingCustomKeyChoice = true
                        NostrSignerSelectionAction.Switch ->
                            if (kind == NostrSignerType.Seed) {
                                showResetConfirm = true
                            } else {
                                pendingSignerType = kind
                            }
                    }
                },
                onGenerateKey = { showGenerateConfirm = true },
                onImportKey = { showImport = true },
                onResetToSeed = { showResetConfirm = true },
            )

            SectionHeader(stringResource(R.string.ui_relays))
            NostrRelayInputRow(
                value = relayInput,
                onValueChange = { relayInput = it; addRelayError = null },
                onSubmit = { submitRelay() },
                isError = addRelayError != null,
                errorText = addRelayError,
                modifier = Modifier.padding(horizontal = CashuTheme.spacing.comfortable),
            )
            Spacer(Modifier.height(CashuTheme.spacing.snug))
            // Relay add/remove animates the list resize (iOS
            // .animation(value: settings.nostrRelays) parity).
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            ) {
                if (settings.nostrRelays.isEmpty()) {
                    InlineNotice(
                        text = bahaString(R.string.ui_nostr_relays_empty),
                        severity = NoticeSeverity.Caution,
                        modifier = Modifier.padding(
                            horizontal = CashuTheme.spacing.comfortable,
                            vertical = CashuTheme.spacing.snug,
                        ),
                    )
                } else {
                    settings.nostrRelays.forEach { relay ->
                        NostrRelayRow(
                            relay = relay,
                            onCopy = {
                                clipboard.setText(AnnotatedString(relay))
                                confirmationToastController?.show(bahaString(R.string.ui_copied_relay_url))
                            },
                            onRemove = { settingsManager.removeRelay(relay) },
                        )
                    }
                }
            }
            SettingsFooterText(
                "Relays sync your Nostr data for compatible features like npub.cash and backups.",
            )
            NavRow(
                title = bahaString(R.string.ui_reset_to_default_relays),
                leadingIcon = Icons.Outlined.RestartAlt,
                showChevron = false,
                onClick = {
                    addRelayError = null
                    if (shouldConfirmRelayReset(
                            settings.nostrRelays,
                            SettingsManager.defaultNostrRelays,
                        )
                    ) {
                        showRelayResetConfirm = true
                    } else {
                        settingsManager.resetNostrRelaysToDefault()
                    }
                },
            )

            SectionHeader(stringResource(R.string.ui_apps))
            NavRow(
                title = bahaString(R.string.ui_wallet_connect),
                leadingIcon = Icons.Outlined.Bolt,
                trailingValue = if (nwcState.isEnabled) "On" else "Off",
                onClick = onOpenWalletConnect,
            )
            SettingsFooterText(
                "Let a Nostr app create invoices and pay Lightning invoices from this wallet.",
            )
            Spacer(Modifier.height(CashuTheme.spacing.section))
        }
    }

    if (showMissingCustomKeyChoice) {
        ModalBottomSheet(onDismissRequest = { showMissingCustomKeyChoice = false }) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = CashuTheme.spacing.comfortable)
                    .padding(bottom = CashuTheme.spacing.section),
                verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.snug),
            ) {
                SheetHeader(title = bahaString(R.string.ui_choose_a_custom_key))
                Text(
                    stringResource(R.string.ui_generate_a_new_nostr_key_or_import_one_you_already_use),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NavRow(
                    title = bahaString(R.string.ui_generate_a_new_key),
                    leadingIcon = Icons.Outlined.AddCircleOutline,
                    showChevron = false,
                    onClick = {
                        showMissingCustomKeyChoice = false
                        showGenerateConfirm = true
                    },
                )
                NavRow(
                    title = bahaString(R.string.ui_import_an_existing_nsec),
                    leadingIcon = Icons.Outlined.FileDownload,
                    showChevron = false,
                    onClick = {
                        showMissingCustomKeyChoice = false
                        showImport = true
                    },
                )
                SecondaryButton(stringResource(R.string.ui_cancel), onClick = { showMissingCustomKeyChoice = false })
            }
        }
    }

    if (showImport) {
        NsecImportSheet(
            input = importInput,
            onInputChange = { importInput = it },
            error = importError,
            onErrorChange = { importError = it },
            importing = identityMutation == NostrIdentityMutation.ImportKey,
            onConfirmImport = { nsec, onSuccess, onFailure ->
                performIdentityMutation(
                    mutation = NostrIdentityMutation.ImportKey,
                    operation = { nostrService.importNsec(nsec) },
                    onSuccess = {
                        importInput = ""
                        onSuccess()
                    },
                    onFailure = onFailure,
                )
            },
            onDismiss = {
                showImport = false
                importError = null
            },
        )
    }

    if (showGenerateConfirm) {
        ActionConfirmationSheet(
            title = bahaString(R.string.ui_generate_new_key_2),
            message = NostrIdentityReplacementWarnings.Generate,
            actionLabel = bahaString(R.string.ui_generate),
            onConfirm = {
                showGenerateConfirm = false
                performIdentityMutation(
                    mutation = NostrIdentityMutation.GenerateKey,
                    operation = { nostrService.generateRandomKeypair() },
                )
            },
            onDismiss = { showGenerateConfirm = false },
        )
    }

    if (showResetConfirm) {
        ActionConfirmationSheet(
            title = bahaString(R.string.ui_reset_to_wallet_seed_2),
            message = NostrIdentityReplacementWarnings.Reset,
            actionLabel = bahaString(R.string.ui_reset),
            // Deletes the custom key — the commit wears destructive red.
            destructive = true,
            onConfirm = {
                showResetConfirm = false
                performIdentityMutation(
                    mutation = NostrIdentityMutation.ResetKey,
                    operation = { nostrService.resetToSeedKey() },
                )
            },
            onDismiss = { showResetConfirm = false },
        )
    }

    pendingSignerType?.let { signerType ->
        ActionConfirmationSheet(
            title = bahaString(R.string.ui_switch_nostr_key),
            message = NostrIdentityReplacementWarnings.switchTo(signerType.displayName),
            actionLabel = bahaString(R.string.ui_switch),
            destructive = true,
            onConfirm = {
                pendingSignerType = null
                performIdentityMutation(
                    mutation = NostrIdentityMutation.SwitchSigner,
                    operation = { nostrService.switchSignerType(signerType) },
                )
            },
            onDismiss = { pendingSignerType = null },
        )
    }

    if (showRelayResetConfirm) {
        ActionConfirmationSheet(
            title = bahaString(R.string.ui_reset_to_default_relays_2),
            message = bahaString(
                R.string.ui_nostr_reset_relay_list,
                SettingsManager.defaultNostrRelays.joinToString(", "),
            ),
            actionLabel = bahaString(R.string.ui_reset),
            destructive = true,
            onConfirm = {
                showRelayResetConfirm = false
                settingsManager.resetNostrRelaysToDefault()
            },
            onDismiss = { showRelayResetConfirm = false },
        )
    }

    if (showNsecReveal) {
        PrivateKeyRevealSheet(
            title = bahaString(R.string.ui_nostr_private_key),
            // Read through the service so a generate/import while the sheet is
            // open cannot hand back the key it replaced.
            loadNsec = { nostrService.state.value.nsec.takeIf(String::isNotBlank) },
            appLockManager = appLockManager,
            warning = NostrPrivateKeyWarningText,
            onDismiss = { showNsecReveal = false },
        )
    }
}

private enum class NsecImportStep { Entry, Confirm, Success }

private val ImportSuccessGlyphSize = 64.dp

/**
 * Imports a custom nsec on the house sheet recipe (iOS `ImportNsecSheet`
 * parity): one sheet, three faces — entry, the replace-key confirmation, and
 * success — cross-fading while the sheet resizes between them, instead of
 * stacking AlertDialogs on top of each other.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NsecImportSheet(
    input: String,
    onInputChange: (String) -> Unit,
    error: String?,
    onErrorChange: (String?) -> Unit,
    importing: Boolean,
    onConfirmImport: (nsec: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var step by remember { mutableStateOf(NsecImportStep.Entry) }

    fun review() {
        val trimmed = input.trim()
        if (!trimmed.lowercase().startsWith("nsec1")) {
            onErrorChange("Invalid format. nsec must start with 'nsec1'")
            return
        }
        if (trimmed.length < 59) {
            onErrorChange(
                "That doesn't look like a complete nsec. Check you copied the whole key and try again.",
            )
            return
        }
        onErrorChange(null)
        // Hide concurrently with the face swap — the confirm face has no field.
        keyboard?.hide()
        step = NsecImportStep.Confirm
    }

    ModalBottomSheet(
        onDismissRequest = { if (!importing) onDismiss() },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = CashuTheme.spacing.comfortable)
                    .padding(bottom = CashuTheme.spacing.section),
                verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.section),
            ) {
                SheetHeader(
                    title = when (step) {
                        NsecImportStep.Entry -> bahaString(R.string.ui_import_key_2)
                        NsecImportStep.Confirm -> bahaString(R.string.ui_replace_nostr_key)
                        NsecImportStep.Success -> bahaString(R.string.ui_key_imported)
                    },
                )
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                            fadeOut(spring(stiffness = Spring.StiffnessMedium))
                    },
                    label = "nsec-import-step",
                ) { current ->
                    when (current) {
                        NsecImportStep.Entry -> Column(
                            modifier = Modifier.animateContentSize(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ),
                            verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.section),
                        ) {
                            Text(
                                text = bahaString(R.string.ui_nostr_import_nsec_details),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            CashuTextField(
                                value = input,
                                onValueChange = {
                                    onInputChange(it)
                                    onErrorChange(null)
                                },
                                label = bahaString(R.string.ui_nostr_private_key_2),
                                placeholder = "nsec1…",
                                singleLine = true,
                                isError = error != null,
                                supportingText = error,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                ),
                                trailingIcon = if (input.isNotBlank()) {
                                    {
                                        IconButton(onClick = {
                                            onInputChange("")
                                            onErrorChange(null)
                                        }) {
                                            Icon(Icons.Outlined.Cancel, contentDescription = bahaString(R.string.ui_clear))
                                        }
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CashuTheme.spacing.snug),
                            ) {
                                SecondaryButton(
                                    text = bahaString(R.string.ui_paste),
                                    onClick = {
                                        val text = clipboard.getText()?.text?.trim().orEmpty()
                                        if (text.isEmpty()) {
                                            onErrorChange("Clipboard is empty.")
                                        } else {
                                            onInputChange(text)
                                            onErrorChange(null)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                PrimaryButton(
                                    text = bahaString(R.string.ui_review_import),
                                    onClick = ::review,
                                    enabled = input.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        NsecImportStep.Confirm -> Column(
                            verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.section),
                        ) {
                            Text(
                                text = NostrIdentityReplacementWarnings.Import,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CashuTheme.spacing.snug),
                            ) {
                                SecondaryButton(
                                    text = bahaString(R.string.ui_cancel),
                                    onClick = { step = NsecImportStep.Entry },
                                    enabled = !importing,
                                    modifier = Modifier.weight(1f),
                                )
                                PrimaryButton(
                                    text = bahaString(R.string.ui_import),
                                    onClick = {
                                        onConfirmImport(
                                            input.trim(),
                                            { step = NsecImportStep.Success },
                                            { message ->
                                                onErrorChange(message)
                                                step = NsecImportStep.Entry
                                            },
                                        )
                                    },
                                    loading = importing,
                                    colors = ButtonDefaults.buttonColors(),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        NsecImportStep.Success -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CashuTheme.spacing.section),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = bahaString(R.string.ui_success),
                                tint = CashuTheme.colors.onReceivedContainer,
                                modifier = Modifier.size(ImportSuccessGlyphSize),
                            )
                            Text(
                                text = bahaString(R.string.ui_nostr_import_nsec_success),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            // Neutral fill, matching PaymentStatusScreen's terminal
                            // Done. secondaryContainer (#262626) sits *above*
                            // surfaceContainerHigh (#1C1C1C) in dark, so demoting
                            // to SecondaryButton here made this Done the loudest.
                            PrimaryButton(
                                text = bahaString(R.string.ui_done),
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
