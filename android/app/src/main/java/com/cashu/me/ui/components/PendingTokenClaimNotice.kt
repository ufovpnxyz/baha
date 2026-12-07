package com.cashu.me.ui.components

import com.cashu.me.R
import com.cashu.me.Core.bahaString
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cashu.me.Core.PendingTokenClaimCheckResult

@Composable
internal fun PendingTokenClaimNotice(outcome: PendingTokenClaimCheckResult?) {
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    when (outcome) {
        PendingTokenClaimCheckResult.NotClaimed -> InlineNotice(
            text = bahaString(R.string.ui_status_checked),
            detail = bahaString(R.string.ui_this_token_has_not_been_claimed_yet),
            severity = NoticeSeverity.Info,
            modifier = announcement,
        )
        is PendingTokenClaimCheckResult.Failed -> InlineNotice(
            text = bahaString(R.string.ui_couldn_t_check_status),
            detail = outcome.message.text,
            modifier = announcement,
            severity = NoticeSeverity.Caution,
        )
        PendingTokenClaimCheckResult.Claimed, null -> Unit
    }
}
