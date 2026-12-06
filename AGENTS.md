# Project Rules: VahanBook

@./docs/PRD_SPEC.md

## Hard Constraints
- App Name: **VahanBook** | Package: `com.vahanbook.app`
- Project Path: `C:\Users\pawar\AndroidStudioProjects\VahanBook`
- Language & UI: **Kotlin + Jetpack Compose + Material 3** only. No XML layouts.
- Cloud Database: **Firebase Cloud Firestore** (Spark Free Tier) via Firebase BoM, with offline persistence enabled (`persistentCacheSettings {}`).
- Multi-User Model: **Shared Partner Workspace**. Both invited partner accounts share full CRUD access to top-level `vehicles` and `pool_transactions` collections. Never isolate data per-user. Stamp `createdBy` and `updatedBy` (authenticated user email) on every write.
- Future-Ready Naming: Use `Vehicle` (not `Bike`) in models and Firestore (`vehicles/{vehicleId}`), with `vehicleType: VehicleType = VehicleType.TWO_WHEELER` so 4-wheelers and tractors can be enabled later with zero schema migration.
- Authentication: **Firebase Authentication** (Email/Password only, invite-only — NEVER build a public Sign-Up screen). Support in-app **Change Password** (with current password re-authentication), **Forgot Password**, and **Sign Out**.
- App Lock: Use **`androidx.biometric:biometric`** with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (fingerprint / face / phone PIN). Once logged in, every app launch unlocks via device biometric/PIN instead of re-entering email/password.
- Local Backup: On EVERY write operation (create/update/delete vehicle or pool transaction), atomically overwrite a single human-readable, pretty-printed JSON file (`vahanbook_backup.json`) in app-private external documents dir using `kotlinx.serialization`, exposed via `FileProvider` Share Sheet, with JSON Import/Restore support.
- Architecture: Unidirectional Data Flow (`Repository` -> `ViewModel` -> `StateFlow` -> Compose UI).
- Dependency Injection: Lightweight manual DI via `VahanBookApplication` + `ViewModelProvider.Factory`. Do NOT add Hilt or Dagger.
- Currency & Locale: Indian Rupee (`₹`) with Indian numbering format (`en-IN`, e.g., `₹1,25,000`).
- Charts: Build analytics charts using lightweight native **Jetpack Compose `Canvas`** (no heavy third-party charting libraries).

## Coding Style & Workflow
- Keep packages clean and modular: `auth/`, `data/model/`, `data/remote/`, `data/backup/`, `data/repository/`, `util/`, `ui/theme/`, `ui/auth/`, `ui/navigation/`, `ui/inventory/`, `ui/detail/`, `ui/capital/`, `ui/analytics/`, `ui/components/`.
- Follow Material 3 industry UX standards: clear visual hierarchy, color-coded finance & aging states (Profit / Cash In = Emerald Green, Loss / Cash Out / >45d Stuck = Crimson Red, 31–45d Warning = Amber), empty states, loading states, and confirmation dialogs for destructive actions.
- Only implement the specific task(s) requested from `docs/TASKS.md`. Do not add unrequested features.
- After completing a task, check off its box in `docs/TASKS.md` and run `./gradlew assembleDebug` to verify zero compile errors.