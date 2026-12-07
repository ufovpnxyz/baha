package com.cashu.me.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.cashu.me.Core.BahaLocale
import com.cashu.me.R
import com.cashu.me.ui.components.CashuModalBottomSheet
import com.cashu.me.ui.components.FlowSheetTitle
import com.cashu.me.ui.components.SettingsPickerRow
import com.cashu.me.ui.components.rememberSheetDismissAction
import com.cashu.me.ui.theme.CashuTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguagePicker(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage = BahaLocale.current.language
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val dismiss = rememberSheetDismissAction(sheetState)

    CashuModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = !dismiss.isDismissing,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            FlowSheetTitle(title = stringResource(R.string.baha_language_select))
            Column(modifier = Modifier.selectableGroup()) {
                for ((locale, label) in listOf(
                    BahaLocale.persian to R.string.baha_language_fa,
                    Locale.US to R.string.baha_language_en,
                )) {
                    SettingsPickerRow(
                        title = stringResource(label),
                        selected = currentLanguage == locale.language,
                        onClick = {
                            dismiss {
                                onDismiss()
                                context.findActivity()?.let { BahaLocale.select(it, locale) }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(CashuTheme.spacing.snug))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
