# Un-Blocker Translation Glossary (WP-53)

Technical terms and brand names that must remain consistent across all translations (`values-<lang>/strings.xml`).

| Term | Rule | Notes |
|---|---|---|
| **Un-Blocker** / **unblocker** | Keep as Latin brand name (or transliterate only alongside Latin where idiomatic). | Consistent brand recognition. |
| **DNS** | Keep `DNS` unchanged (do not translate to generic words like "नाम प्रणाली"). | Standard networking protocol term. |
| **VPN** | Keep `VPN` unchanged. | Matches Android OS system dialogs (`VpnService`). |
| **Private DNS / DoT / DoH** | Keep `Private DNS`, `DoT`, `DoH` recognizable (with localized explanation in parentheses if helpful). | Matches Android Settings → Network → Private DNS label. |
| **Smart Filter / SMART** | Localize descriptive title if helpful, keep `SMART` / mode concepts unambiguous. | Preserves decision-chain documentation alignment. |
| **My domains** | Consistent label for user-protected hosts list (`My domains` / `मेरे डोमेन`). | Matches Exceptions screen tab and section. |
| **NXDOMAIN / SERVFAIL** | Keep uppercase protocol codes unchanged. | Standard DNS wire-format status codes. |
| **Keystore / HMAC** | Keep `Keystore` and `HMAC` unchanged in technical details. | Cryptographic primitives. |
| **AMOLED** | Keep `AMOLED` unchanged. | Display technology term. |
| **Placeholders (`%1$s`, `%1$d`, `%2$s`)** | Keep exact argument order, types, and count. | Verified by Android Lint (`StringFormatInvalid`). |
