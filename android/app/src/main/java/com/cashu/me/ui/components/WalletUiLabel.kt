package com.cashu.me.ui.components

import com.cashu.me.Core.Protocols.CurrencyRegistry
import com.cashu.me.Core.BahaLocale
import com.cashu.me.Core.bahaString
import com.cashu.me.R

// Translate presentation labels at the UI boundary. Receipt identifiers and
// English labels used to assemble and copy technical details retain their values.
internal fun walletUiLabel(label: String): String {
    if (BahaLocale.current.language != "fa") return label
    val resource = when (label) {
        "Today" -> R.string.ui_today
        "Yesterday" -> R.string.ui_yesterday
        "This Week" -> R.string.ui_this_week
        "This Month" -> R.string.ui_this_month
        "Earlier" -> R.string.ui_earlier
        "Status" -> R.string.ui_status
        "Date" -> R.string.ui_date
        "Fee" -> R.string.ui_fee
        "From" -> R.string.ui_from
        "To" -> R.string.ui_to
        "Mint" -> R.string.ui_mint
        "Hash" -> R.string.ui_hash
        "Memo" -> R.string.ui_memo
        "Address" -> R.string.ui_address
        "Transaction ID" -> R.string.ui_transaction_id
        "Payment Proof" -> R.string.ui_payment_proof
        "Paid" -> R.string.ui_paid
        "Claimed" -> R.string.ui_claimed
        "Confirmed" -> R.string.ui_confirmed
        "Completed" -> R.string.ui_completed
        "Pending" -> R.string.ui_pending
        "Failed" -> R.string.ui_failed
        "Expired" -> R.string.ui_expired
        "Ecash token" -> R.string.ui_ecash_token
        "Payment request" -> R.string.ui_payment_request
        "Cashu Request" -> R.string.ui_cashu_request
        "Bitcoin address", "Bitcoin Address" -> R.string.ui_bitcoin_address
        "Ecash to claim" -> R.string.ui_ecash_to_claim
        "Lightning paid" -> R.string.ui_lightning_paid
        "Lightning invoice" -> R.string.ui_lightning_invoice
        "Reusable invoice", "Reusable Invoice" -> R.string.ui_reusable_invoice
        "On-chain address" -> R.string.ui_on_chain_address
        "One-time, instant" -> R.string.ui_one_time_instant
        "Any amount, paid many times" -> R.string.ui_any_amount_repeated
        "Slower, for larger amounts" -> R.string.ui_large_amount_slower
        "Create invoice" -> R.string.ui_create_invoice
        "Create address" -> R.string.ui_create_address
        "Lightning received" -> R.string.ui_lightning_received
        "Bitcoin sent" -> R.string.ui_bitcoin_sent
        "Bitcoin received" -> R.string.ui_bitcoin_received
        "Ecash received" -> R.string.ui_ecash_received
        "Ecash sent" -> R.string.ui_ecash_sent
        "Incoming" -> R.string.ui_incoming
        "Outgoing" -> R.string.ui_outgoing
        "Amount hidden" -> R.string.ui_amount_hidden
        "Request" -> R.string.ui_request
        "Amount" -> R.string.ui_amount
        "Total" -> R.string.ui_total
        "Quote ID" -> R.string.ui_quote_id
        "Confirmations" -> R.string.ui_confirmations
        "Public key" -> R.string.ui_public_key
        "Expiry" -> R.string.ui_expiry
        "Route" -> R.string.ui_route
        "Method" -> R.string.ui_method
        "Destination" -> R.string.ui_destination
        "No fee" -> R.string.ui_no_fee
        "Unavailable" -> R.string.ui_unavailable
        "Network fee" -> R.string.ui_network_fee
        "Input fee" -> R.string.ui_input_fee
        "Amount + fee reserve" -> R.string.ui_amount_fee_reserve
        "Total excluding mint fees" -> R.string.ui_total_excluding_mint_fees
        "Set an amount to receive by tap." -> R.string.ui_nfc_set_amount
        "Choose a default mint to receive by NFC." -> R.string.ui_nfc_choose_default_mint
        "Connection lost while receiving. Keep the phones together and try again." -> R.string.ui_nfc_connection_lost
        "Receiving by tap isn't available on this device." -> R.string.ui_nfc_receive_unsupported
        "Turn on NFC to receive by tap." -> R.string.ui_nfc_turn_on_to_receive
        "Phone detected" -> R.string.ui_nfc_phone_detected
        "No valid Cashu token was received." -> R.string.ui_nfc_invalid_token
        "This payment is already being received." -> R.string.ui_nfc_payment_already_in_progress
        "NFC payment failed." -> R.string.ui_nfc_payment_failed
        "Moving payment to your default mint" -> R.string.ui_nfc_moving_payment
        "The payment was not credited." -> R.string.ui_nfc_payment_not_credited
        "Nostr key unavailable" -> R.string.ui_request_nostr_key_unavailable
        "This wallet can't receive payments for this request. Check Settings → Nostr → Nostr key." -> R.string.ui_request_check_nostr_key
        "No usable relay" -> R.string.ui_request_no_usable_relay
        "This wallet can't receive payments for this request. Add a ws:// or wss:// relay in Settings → Nostr → Relays." -> R.string.ui_request_add_nostr_relay
        "Payment requests are off" -> R.string.ui_request_listening_off
        "You can share this request, but this wallet won't receive payments until you turn on Settings → Privacy → Listen for payment requests." -> R.string.ui_request_enable_listening
        "Keep phones together" -> R.string.ui_keep_phones_together
        "Checking payment" -> R.string.ui_checking_payment
        "Securing ecash" -> R.string.ui_securing_ecash
        "Payment received" -> R.string.ui_payment_received_announcement
        "ID" -> R.string.ui_details_id
        "Transaction" -> R.string.ui_details_transaction
        "Quote" -> R.string.ui_details_quote
        "Payment" -> R.string.ui_details_payment
        "Quote amount" -> R.string.ui_details_quote_amount
        "Fee reserve" -> R.string.ui_details_fee_reserve
        "Amount paid" -> R.string.ui_details_amount_paid
        "Amount issued" -> R.string.ui_details_amount_issued
        "Enable Lightning Address" -> R.string.ui_enable_lightning_address
        "Receive Lightning payments to your wallet using a Lightning address." -> R.string.ui_enable_lightning_address_explanation
        "Auto-claim payments" -> R.string.ui_lightning_auto_claim
        "Incoming payments are minted as ecash at your chosen mint." -> R.string.ui_lightning_mint_explanation
        "Receiving mint" -> R.string.ui_lightning_receiving_mint
        "Select a mint" -> R.string.ui_lightning_select_mint
        "Check for payments" -> R.string.ui_lightning_check_payments
        "Not checked yet" -> R.string.ui_lightning_never_checked
        "To check for payments, allow incoming invoice checks in Privacy settings." -> R.string.ui_lightning_checks_off
        "Backed up by your seed phrase" -> R.string.ui_key_backed_by_seed
        "On this device only — not in your seed backup" -> R.string.ui_key_device_only
        "Repair required before this key can be used" -> R.string.ui_key_repair_required
        "Receive Locked Ecash" -> R.string.ui_receive_locked_ecash
        "Created" -> R.string.ui_created
        "Total received" -> R.string.ui_total_received
        "Ecash" -> R.string.ui_ecash
        "Your Key" -> R.string.ui_your_key
        else -> {
            if (label.startsWith("Transfer to ")) {
                return bahaString(R.string.ui_transfer_to_mint, label.removePrefix("Transfer to "))
            }
            return label
        }
    }
    return bahaString(resource)
}


internal fun walletUnitLabel(unit: String): String =
    if (BahaLocale.current.language == "fa" && CurrencyRegistry.isSatoshiUnit(unit)) {
        bahaString(R.string.ui_sat_unit_name)
    } else {
        unit.uppercase()
    }
