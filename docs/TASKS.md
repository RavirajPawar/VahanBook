# VahanBook — Task Tracker

## Phase 1: Project Setup, Models & Local JSON Backup
- [x] **T1.1** Configure Gradle dependencies: Firebase BoM (`firebase-firestore`, `firebase-auth`), `kotlinx-serialization-json`, `kotlinx-coroutines-play-services`, `androidx.biometric:biometric`, Material 3, Compose Navigation, Material Icons Extended, Lifecycle ViewModel.
- [x] **T1.2** Create serializable data models (`Vehicle`, `VehicleType`, `VehicleStatus`, `AgingTier`, `PoolTransaction`, `PoolTxType`, `PaymentMode`, `CapitalSummary`, `AnalyticsTimeRange`, `BusinessAnalytics`, `ModelPerformance`, `MonthlyProfitPoint`, `BackupSnapshot`) with computed unit-economics & pool math properties (`@get:Exclude` on computed getters), plus `en-IN` INR/date formatting utilities.
- [x] **T1.3** Build `LocalJsonBackupManager` that atomically writes/overwrites pretty-printed `vahanbook_backup.json` (`write .tmp -> rename`) in app-private external documents dir, configures `FileProvider` for sharing, exposes backup metadata, and implements `readBackupFromUri(uri)` validation for restore.

## Phase 2: Auth, Biometric Lock & Launch Flow
- [x] **T2.1** Build `AuthRepository` wrapping Firebase Auth (`signInWithEmailAndPassword`, `changePassword` with `EmailAuthProvider` re-authentication, `sendPasswordResetEmail`, `signOut`, and `currentUser` state) and `AuthViewModel`.
- [x] **T2.2** Build `BiometricAuthManager` using `androidx.biometric.BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) with graceful fallback when no device screen lock is configured.
- [x] **T2.3** Build `LoginScreen` (invite-only Email/Password + Forgot Password), `BiometricLockScreen` (auto-prompts fingerprint/PIN on app launch when already signed in), and `ChangePasswordDialog`.

## Phase 3: Shared Firestore Repository & ViewModels
- [x] **T3.1** Build `FirestoreDataSource` with offline persistence enabled (`persistentCacheSettings {}`) and real-time `callbackFlow` listeners on top-level `vehicles` and `pool_transactions` collections, CRUD operations stamping `createdBy`/`updatedBy`, and chunked `WriteBatch` restore (`<= 450` ops per batch).
- [x] **T3.2** Build `VahanBookRepository` coordinating shared Firestore CRUD across both collections + automatic `LocalJsonBackupManager.writeBackup(...)` after every write and restore.
- [x] **T3.3** Create `VahanBookApplication`, `InventoryViewModel`, `CapitalViewModel` (live `Cash in Hand`, `Locked in Stock`, `Undistributed Profit`, transaction filters & CRUD), and `AnalyticsViewModel` (time-range filtering, 50/50 profit split, avg days held, cost breakdown, monthly profit series, model leaderboard, aging watchlist).

## Phase 4: Theme, Navigation & Inventory UI
- [x] **T4.1** Setup Material 3 theme (deep slate/indigo primary, emerald green profit/cash-in, amber aging warning, crimson red loss/cash-out/stuck) and Compose Navigation graph (`Login` -> `BiometricLock` -> `MainScaffold [Inventory | Capital | Analytics]` -> `VehicleDetail` / `AddEditVehicle`).
- [x] **T4.2** Build `InventoryScreen` with top-bar search & menu (`Backup & Restore`, `Change Password`, `Sign Out`), pinned KPI strip (Active Stock, Capital Locked, Cash in Hand), status filter chips with counts, sort dropdown, color-coded vehicle cards with aging pills, empty state, and `+ Add` FAB.
- [x] **T4.3** Build `AddEditVehicleScreen` with 4 grouped form sections (Identity with quick Brand chips, Cost Breakdown with live Total Landed Cost, Status & Pricing with conditional Sold fields, Remarks), Material 3 DatePickers, and form validation.

## Phase 5: Vehicle Detail, Quick Sale & Capital Pool UI
- [ ] **T5.1** Build `VehicleDetailScreen` showing hero header, itemized Unit Economics Cost Breakdown card, Profit & 50/50 Partner Split box, Remarks, audit metadata (`createdBy`/`updatedBy`), Edit action, and Delete with confirmation dialog.
- [ ] **T5.2** Build `MarkAsSoldDialog` for 1-tap sale completion from `VehicleDetailScreen` (Sold Date + Sold Price inputs with live Net Profit & 50/50 split preview) and quick `In Repair` <-> `In Stock` status toggle.
- [ ] **T5.3** Build `CapitalScreen` showing Pool Summary Card (`Cash in Hand`, `Locked in Stock`, `Total Pool Value`), Profit Settlement Card (`Profit Earned`, `Profit Paid Out`, `Undistributed Profit`), type filter chips (`All`, `Capital In`, `Payout`, `Withdrawal`, `Misc`), transaction list with edit/delete, and `AddEditPoolTxSheet`.
- [ ] **T5.4** Build `BackupInspectorDialog` displaying last backup time, vehicle & pool transaction counts, file size, **Share JSON** via `FileProvider`, and **Import / Restore JSON** via `ActivityResultContracts.OpenDocument` with pre-restore summary confirmation and snackbar feedback.

## Phase 6: Analytics Dashboard & Unit Tests
- [ ] **T6.1** Build `AnalyticsScreen` with time-range filter chips (`All Time`, `This Month`, `Last 3 Months`, `This Year`), Capital & Profit Hero Card (Total Profit + 50/50 Partner Split), and 2x2 Business Health KPI Grid (Sold vs. Stock, Avg Profit/Vehicle, Avg Days to Sell, Stuck >45d Stock).
- [ ] **T6.2** Build native Compose `Canvas` visualizations: Cost Structure horizontal stacked bar (Buy / Repair / RTO / Rent / Other) and 6-Month Net Profit vertical bar chart.
- [ ] **T6.3** Build Model Performance Leaderboard (ranked by total profit & avg days to sell) and Aging Watchlist (>30d unsold vehicles with tap-to-open detail).
- [ ] **T6.4** Add unit tests for `Vehicle` computed economics, `CapitalSummary` cash-in-hand/settlement math, `AnalyticsViewModel` aggregations, and `LocalJsonBackupManager` serialization/restore.