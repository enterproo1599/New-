# PROJECT_STATE.md

## Quick Context
Native Android Jetpack Compose supervision app ("THE KING 👑" / `com.aistudio.siteprogress.kmzpro`), Room offline-first (v6, `exportSchema = true`), Google Auth (`CredentialManager`), named Firestore DB (`R.string.firestore_database_id`), App Check, Firebase AI Logic, CameraX, GNSS NMEA, KMZ/DXF/CSV/WhatsApp parsers, PDF/Web exports, WhatsApp-style Office Chat, Dedicated AI Tab, Secure KeyStore, Sunlight High-Contrast mode, and Debug APK export.

## Completed
- **Phase 0–5**: Foundation, Room v1->v6 migrations, Google Auth, AutoSyncCoordinator (with `consultant_chat` sync & remote delete reconciliation), responsive Dashboard, Google Maps Compose + Rich KMZ / GroundOverlay parser.
- **Phase 6**: Dual-stage handover engine, EXIF/SHA-256 site photo processor, CameraX barcode/QR scanner (`مسح كود`), KMZ placemark linking, unit tests.
- **Phase 7 & User Upgrades**:
  - Dedicated **`دردشة`** tab (WhatsApp-style office/team chat with group header, day dividers, read ticks, voice notes & photos) + Firestore rules (`consultant_chat`) & emulator tests.
  - Dedicated **`AI`** tab (`AiAssistantTab`) supporting open general/engineering chat + live project context.
  - Fixed `MoreTab`/`SettingsTab` nested `LazyColumn` crash; removed exposed sample invite codes from `AuthScreen`; removed login seal box; added animated splash progress bar; added 1-tap Sunlight High-Contrast toggle + 3-way theme cycling; unified `Permission` enum + admin-only project branding rules.
  - Verified build, unit/Robolectric tests, and <50 MB APK at `/apk/THE_KING-debug.apk`.

## Status
- Built, tested, and verified on disk.
