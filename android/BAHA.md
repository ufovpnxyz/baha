# Baha Android

Baha's initial Android base is Cashu Wallet [v1.0.3](https://github.com/cashubtc/wallet/releases/tag/v1.0.3) (`ac2025613b0f21daf305e3d02d892d1b98192133`). Its application ID is `ir.baha.wallet`. The app uses the Cashu Dev Kit version declared by that upstream tag.

## Updating the upstream base

1. Fetch release tags with `git fetch upstream --tags`. Keep the prior Baha release tag available for comparison and rollback.
2. Start a new branch at the chosen Cashu release tag. Cherry-pick the Android changes for Baha in order. Resolve overlaps in localization, display, pricing and Android branding using the current upstream UI.
3. Review `git diff <cashu-tag>..HEAD` to verify the changes against the exact upstream release. Review new Android text in both languages and verify that addresses, invoices, tokens, recovery words and copy/QR payloads retain the upstream bytes and ordering.
4. From `android/`, run `./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleRelease`. Check first launch, both languages, send/receive, restoration and installation over the previous Baha release with test funds.
5. Increase the Android version code if the upstream code is not greater than the previous Baha release. Tag the Baha release and sign its APK with the existing Baha signing key. Keep the upstream base tag in the release notes.

The Android price selector uses Coinbase with Kraken as a fallback for USD and the latest public Nobitex BTC/IRT trade for IRR. The market API returns rials and a trade timestamp. IRR quotes older than ten minutes can be shown as the last available price and are excluded from amount entry.
