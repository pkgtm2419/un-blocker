# Localization Human Review Checklist (WP-53)

Per `docs/superpowers/plans/2026-11-28-feature-parity-and-ux.md` (WP-53 & Section 12 Owner Checklist), machine-drafted translations require native/human review before marking them final.

## Locale Status

| Locale | File | Lint `MissingTranslation` | Reviewer | Status |
|---|---|---|---|---|
| `en` (base) | `app/src/main/res/values/strings.xml` | Canonical source | Owner / maintainer | Approved |
| `en-XA`, `ar-XB` | Pseudo-locales (`isPseudoLocalesEnabled = true` in debug) | Auto-generated | `PseudoLocaleRenderTest` | Compiled (device run: NOT RUN) |
| `hi` (Hindi) | `app/src/main/res/values-hi/strings.xml` | Complete key parity; `tools:ignore="MissingTranslation"` flagged for human review | Pending native reviewer | Machine-drafted (review pending) |

## Review Steps for Translators

1. Read `docs/i18n/GLOSSARY.md` first so `DNS`, `VPN`, `Private DNS`, `NXDOMAIN`, `HMAC`, and placeholders stay consistent.
2. Check phrasing naturalness across Home, Learn, Logs, Exceptions, Statistics, Onboarding, and Settings (`values-hi/strings.xml`).
3. Verify Hindi plural forms in `<plurals>` (`learn_domain_queries`, `extensions_rule_count`) and test on-device with Settings → Appearance → App Language → `हिन्दी (Hindi)` at `1.0×` and `1.3×` font scale.
4. Once approved, remove the draft notice header and update the table row above with reviewer name and date.
