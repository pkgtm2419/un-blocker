# Accessibility Audit — Un-Blocker v3.0.0 (WP-51)

**Date:** 2026-11-29  
**Checklist baseline:** `docs/superpowers/plans/2026-11-28-feature-parity-and-ux.md` (WP-51)

## Programmatic & Code-Level Verification

| Checklist Item | Verification & Changes Made | Status |
|---|---|---|
| Interactive roles & localized `contentDescription` | Added `Role.Button`, localized start/stop `contentDescription`, and `stateDescription` to hero Shield toggle (`UnblockerScreen`); added merged `Role.Tab` + `selected` + `contentDescription` to `FloatingPillNavBar`; localized `contentDescription` on all 6 theme accent swatches (`SettingsSectionsContent`). | Verified in source; `AccessibilitySemanticsTest` compiled (`connectedDebugAndroidTest`: NOT RUN — no attached device/emulator). |
| Touch targets ≥ 48 dp | Increased `LogViewerScreen` domain history `IconButton` (`24.dp` → `48.dp`), `LogViewerScreen` top-bar action containers (`42.dp` → `48.dp`), `ExtensionsScreen` overflow `IconButton` (`32.dp` → `48.dp`), and `AgentStatusPanel` settings `IconButton` (`32.dp` → `48.dp`); enforced `defaultMinSize(minHeight = 48.dp)` on pill tabs. | Verified in source. |
| Toggle `Role.Switch` & state | All toggles use Material 3 `Switch` (`Role.Switch` + `ToggleableState` exposed natively). | Verified in source. |
| Headings (`heading()` semantics) | Added `SemanticsProperties.Heading` (`heading()`) on screen titles (`UnblockerScreen` status heading, `SettingsScreen` overview/group/detail headers, `LogViewerScreen` title, `ExceptionsScreen` TopAppBar title, `StatisticsScreen` header). | Verified in source. |
| No information by color alone | Hero status, Private DNS warning, Auto-pause notice, `AgentStatusPanel`, and `LogViewerScreen` decision rows pair text labels + icons (`Blocked` / `Allowed` / `Failed`). | Verified in source. |
| Font scale 1.0× / 1.3× / 2.0× | Removed `maxLines = 3` truncation on `UnblockerScreen` Private DNS body; `FloatingPillNavBar` supports wrapped/ellipsized labels inside expanded height; `AccessibilitySemanticsTest` renders Settings at 1.0×, 1.3×, and 2.0× font scale. | Compile-verified (`compileDebugAndroidTestKotlin`). Device run: NOT RUN. |
| TalkBack announces VPN state changes | Added `LiveRegionMode.Polite` (`liveRegion`) container displaying current VPN / Pause / Auto-Pause state in `UnblockerScreen`. | Verified in source. |
| Reduced motion | Honors `ReducedMotionPolicy` (`rememberBreathingPulse` and `MotionPrimitives`) checking `ANIMATOR_DURATION_SCALE == 0f`. | Verified in source. |
| Dialogs trap focus | All modal popups use `AlertDialog` / `Dialog` with platform focus-trapping. | Verified in source. |
| WCAG AA contrast | Automated unit check `ThemeContrastTest` enforces `>= 4.5:1` contrast across all 6 accents in Light, Dark, and AMOLED color schemes. | **PASSED** via `./gradlew testDebugUnitTest`. |

## On-Device Accessibility Scanner Pass

- **Google Accessibility Scanner:** **NOT RUN** (requires interactive emulator or physical Android device UI pass). Owner should run Accessibility Scanner on Home, Learn, Logs, Exceptions, Statistics, Onboarding, and Settings before Play/F-Droid final sign-off and append findings here.
