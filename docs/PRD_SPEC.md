# VahanBook — PRD & Technical Spec

## 1. Launch, Auth & Data Flow

```mermaid
flowchart TD
    LAUNCH[App Launch] --> AUTH{Firebase Session<br/>Active?}
    AUTH -->|No| LOGIN[Login Screen<br/>Invite-Only Email + Password]
    LOGIN -->|Success| MAIN[MainScaffold<br/>Inventory • Capital • Analytics]
    AUTH -->|Yes| BIO[Biometric / Phone Lock Prompt<br/>Fingerprint / Face / Device PIN]
    BIO -->|Verified| MAIN
    BIO -->|Cancelled / Failed| LOCKED[Locked Screen<br/>Unlock or Sign Out]
    MAIN --> REPO[VahanBookRepository]
    REPO -->|Shared Workspace Sync + Offline Cache<br/>vehicles • pool_transactions • partner_profiles • config| FS[(Firebase Firestore<br/>VahanBook Spark Free Tier)]
    REPO -->|Atomic Overwrite on Every Write| JSON[(Local Backup<br/>vahanbook_backup.json)]
    JSON -->|Import / Restore JSON| REPO
```

## 2. Authentication, Security & Shared Access
- **Invite-Only Access:** Partner accounts are created manually in Firebase Authentication Console (Email/Password). No public Sign-Up flow in the app.
- **Persistent Session + Device Lock:**
  - First launch: Partner logs in with Email + Password.
  - Subsequent launches: Firebase session persists; app immediately prompts Android's system **BiometricPrompt** (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
  - If the device has no screen lock configured, fall back gracefully to Firebase password login.
- **Top-Bar Account Menu:** **My Profile** (edit Display Name & Phone Number; Email read-only), **Backup & Restore**, **Change Password** (requires current password re-authentication), and **Sign Out**.
- **Shared Partner Collections:** Both partners read and write the same top-level `vehicles/{vehicleId}`, `pool_transactions/{txId}`, `partner_profiles/{uid}`, and `vahanbook_config/{docId}` collections. See `docs/FIRESTORE_RULES.md` for production security rules.

## 3. Data Schema

### 3.1 Collection: `vehicles` (`vehicles/{vehicleId}`)
Future-ready for two-wheelers (Day 1), four-wheelers, and tractors:

| Field | Type | Required | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `String` | Yes | Firestore document ID (UUID) |
| `vehicleType` | `VehicleType` | Yes | `TWO_WHEELER` (default), `FOUR_WHEELER`, `TRACTOR` (hidden on Day 1 UI) |
| `brand` | `String` | Yes | Selected from shared editable Brand dropdown (new custom brands auto-saved to `vahanbook_config/brands`) |
| `model` | `String` | Yes | e.g., `Splendor Plus`, `Activa 6G` |
| `monthYear` | `String` | Yes | Mfg Month-Year picked via Month-Year picker dialog in strict `MM-YYYY` format (e.g., `04-2021`) |
| `vehicleNumber` | `String` | Yes | Registration number, auto-uppercased and auto-hyphenated (e.g., `MH-09-GC-1111`, `MH-09-A-1234`, `22-BH-1234-AA`) |
| `buyDate` | `Long` | Yes | Epoch millis (defaults to today) |
| `boughtFrom` | `String` | Yes | Auction or dealer name (e.g., `Kolhapur Auction`) |
| `buyPrice` | `Double` | Yes | Base purchase/auction price (INR) |
| `repairCost` | `Double` | No | Default `0.0` |
| `rtoPaperCost` | `Double` | No | RTO, NOC, challans, paper fees. Default `0.0` |
| `transferCost` | `Double` | No | Fixed ownership transfer cost. Default `0.0` (added in v1.1) |
| `rentCost` | `Double` | No | Garage/parking/storage rent allocation. Default `0.0` |
| `otherCost` | `Double` | No | Transport, washing, misc. Default `0.0` |
| `status` | `VehicleStatus` | Yes | `IN_REPAIR`, `IN_STOCK`, `SOLD` |
| `targetPrice` | `Double` | No | Expected selling price. Default `0.0` |
| `soldDate` | `Long?` | No | Epoch millis; required when `status == SOLD` |
| `soldPrice` | `Double?` | No | Final sale price; required when `status == SOLD` |
| `remarks` | `String` | No | Free-text notes |
| `createdAt` | `Long` | Yes | Epoch millis |
| `updatedAt` | `Long` | Yes | Epoch millis |
| `createdBy` | `String` | Yes | Authenticated user email (resolved to Profile Name in UI) |
| `updatedBy` | `String` | Yes | Authenticated user email (resolved to Profile Name in UI) |

**Computed Properties on `Vehicle` (Kotlin-only, annotated `@get:Exclude` for Firestore):**
- `totalCost = buyPrice + repairCost + rtoPaperCost + transferCost + rentCost + otherCost`
- `daysHeld = calendarDaysBetween(buyDate, soldDate ?: today).coerceAtLeast(0)`
- `netProfit = if (status == SOLD && soldPrice != null) soldPrice - totalCost else null`
- `partnerShare = netProfit?.div(2.0)` (50/50 split)
- `expectedProfit = if (targetPrice > 0 && status != SOLD) targetPrice - totalCost else null`
- `agingTier` (unsold only): `NORMAL` (`0–30d`), `WARNING` (`31–45d`), `CRITICAL` (`>45d`)

### 3.2 Collection: `pool_transactions` (`pool_transactions/{txId}`)
Tracks capital entering or leaving the joint venture pool (vehicle purchases and sales update cash automatically from `vehicles`):

| Field | Type | Required | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `String` | Yes | Firestore document ID (UUID) |
| `type` | `PoolTxType` | Yes | `CAPITAL_IN` ("Capital In"), `CAPITAL_WITHDRAWAL` ("Capital Out"), `PROFIT_PAYOUT` ("Profit Payout"), `MISC_EXPENSE` ("Misc Expense") |
| `amount` | `Double` | Yes | Positive INR value (> 0) |
| `partnerUid` | `String` | No | Partner's Firebase Auth UID (default `""` for legacy v1.0 / `Joint Pool` entries; added in v1.1) |
| `partnerName` | `String` | Yes | Selected from Partner Profile dropdown (or `"Joint Pool"` for Misc Expense) |
| `paymentMode` | `PaymentMode` | Yes | `UPI`, `BANK_TRANSFER`, `CASH` |
| `date` | `Long` | Yes | Epoch millis |
| `note` | `String` | No | e.g., `"Initial tranche"`, `"Oct 50/50 profit split"` |
| `createdAt` | `Long` | Yes | Epoch millis |
| `updatedAt` | `Long` | Yes | Epoch millis |
| `createdBy` | `String` | Yes | Authenticated user email (resolved to Profile Name in UI) |
| `updatedBy` | `String` | Yes | Authenticated user email (resolved to Profile Name in UI) |

**Computed Pool & Settlement Formulas (`CapitalSummary`):**
- `totalCapitalInvested = sum(CAPITAL_IN) - sum(CAPITAL_WITHDRAWAL)`
- `capitalLockedInVehicles = sum(totalCost)` for all unsold vehicles (`IN_REPAIR` + `IN_STOCK`)
- `totalRealizedProfit = sum(netProfit)` for all `SOLD` vehicles
- `totalProfitPaidOut = sum(PROFIT_PAYOUT)`
- `totalMiscExpenses = sum(MISC_EXPENSE)`
- `undistributedProfit = totalRealizedProfit - totalProfitPaidOut - totalMiscExpenses`
- `cashInHand = totalCapitalInvested + totalRealizedProfit - capitalLockedInVehicles - totalProfitPaidOut - totalMiscExpenses`
- `totalBusinessValue = cashInHand + capitalLockedInVehicles`
- `partnerContributions: List<PartnerContribution>` = Per-partner rollup matching by `partnerUid` (or `partnerName` fallback for v1.0 records): `capitalIn`, `capitalOut`, `netCapital = capitalIn - capitalOut`, and `profitPaidOut`.

### 3.3 Collection: `partner_profiles` (`partner_profiles/{uid}`)
Auto-created on sign-in / launch for each invited partner if not yet present:

| Field | Type | Required | Notes |
| :--- | :--- | :--- | :--- |
| `uid` | `String` | Yes | Firebase Auth UID (document ID) |
| `name` | `String` | Yes | Editable display name (defaults to capitalized email prefix) |
| `email` | `String` | Yes | Read-only Firebase Auth email |
| `phone` | `String` | No | Editable contact number (default `""`) |
| `updatedAt` | `Long` | Yes | Epoch millis |

### 3.4 Collection: `vahanbook_config` (`vahanbook_config/brands`)
Shared dynamic brand catalog synced across partners:

| Field | Type | Required | Notes |
| :--- | :--- | :--- | :--- |
| `brands` | `List<String>` | Yes | Merged with default brands (`Hero`, `Honda`, `TVS`, `Bajaj`, `Suzuki`, `Yamaha`, `Royal Enfield`) and any custom brands added by partners |
| `updatedAt` | `Long` | Yes | Epoch millis |

### 3.5 Local JSON Backup Format (`vahanbook_backup.json`)
Overwritten atomically (`write .tmp -> rename`) on every write operation. Stored in app-private external documents dir, shareable via `FileProvider`, and importable via `OpenDocument` (supports both `schemaVersion: 1` legacy backups and `schemaVersion: 2` backups):

```json
{
  "schemaVersion": 2,
  "lastBackedUpAt": "2026-12-08T14:30:00+05:30",
  "exportedBy": "partner@vahanbook.com",
  "vehicles": [ ... ],
  "poolTransactions": [ ... ],
  "partnerProfiles": [ ... ],
  "customBrands": [ ... ]
}
```

## 4. UI Wireframes (Material 3)

### Flow 1: Auth, Inventory Tab & Vehicle Detail

```text
+-------------------------------+   +-------------------------------+   +-------------------------------+
|           VahanBook           |   | VahanBook   [Search] [Menu]   |   | <- Hero Splendor Plus  [Edit] |
|     Vehicle Business Ledger   |   +-------------------------------+   +-------------------------------+
|                               |   | +---------------------------+ |   | MH-09-GC-1111 • 04-2021       |
|  Email                        |   | | Stock: 3  Locked: ₹1.35L  | |   | [IN STOCK]       [18 Days]    |
|  [ partner@vahanbook.com    ] |   | | Cash: ₹65,000             | |   | Bought: Kolhapur Auction      |
|                               |   | +---------------------------+ |   +-------------------------------+
|  Password                     |   | [All 8][Repair 1][Stock 2] -> |   | [ Mark as Sold ] [In Repair]  |
|  [ ••••••••••••        (eye)] |   | Sort: Oldest Held v           |   +-------------------------------+
|                               |   |                               |   | UNIT ECONOMICS                |
|  [         Sign In          ] |   | +---------------------------+ |   | Buy Price             ₹34,000 |
|                               |   | | Hero Splendor Plus 04-2021| |   | Repair Cost            ₹4,500 |
|       Forgot Password?        |   | | MH-09-GC-1111 • [IN STOCK]| |   | RTO & Paper            ₹2,000 |
|                               |   | | Cost: ₹43k | Tgt: ₹58k    | |   | Transfer Cost          ₹1,500 |
|  (Subsequent launches trigger |   | | Held: 18d (Normal)        | |   | Rent / Other           ₹1,000 |
|   OS Fingerprint / PIN lock)  |   | +---------------------------+ |   | ----------------------------- |
|                               |   |                               |   | Total Cost            ₹43,000 |
|                               |   | +---------------------------+ |   | Target Price          ₹58,000 |
|                               |   | | TVS Jupiter       08-2021 | |   | +---------------------------+ |
|                               |   | | MH-09-GH-3456 • [IN STOCK]| |   | | Est. Profit: +₹15,000     | |
|                               |   | | Cost: ₹44.5k | Tgt: ₹56k  | |   | | 50/50 Share: ₹7,500 each  | |
|                               |   | | [!] Held: 47d (Stuck)     | |   | +---------------------------+ |
|                               |   | +---------------------------+ |   |                               |
|                               |   |                    (+ Add)    |   | Remarks: New rear tyre fitted |
|                               |   +-------------------------------+   | Added by Raviraj • 2d ago     |
|                               |   | [Inventory] [Capital] [Stats] |   | [ Delete Vehicle ]            |
+-------------------------------+   +-------------------------------+   +-------------------------------+
   1. Launch / Login Screen            2. Inventory Tab (Home)            3. Vehicle Detail Screen
```

### Flow 2: Capital Pool Tab, Analytics Tab & Add/Edit Vehicle

```text
+-------------------------------+   +-------------------------------+   +-------------------------------+
| Capital Pool          [Menu]  |   | Analytics             [Menu]  |   | <- Add / Edit Vehicle  [Save] |
+-------------------------------+   +-------------------------------+   +-------------------------------+
| +---------------------------+ |   | [All] [Month] [3M] [Year]     |   | 1. VEHICLE IDENTITY           |
| | Cash in Hand:   ₹1,45,000 | |   | +---------------------------+ |   | Brand:  [ Hero            v ] |
| | Locked in Stock:  ₹55,000 | |   | | Total Profit:   +₹50,000  | |   |         (Type to add custom)  |
| | Total Pool Val: ₹2,00,000 | |   | | My 50%: ₹25k | His: ₹25k  | |   | Model:  [ Splendor Plus     ] |
| +---------------------------+ |   | +---------------------------+ |   | M-Year: [ 04-2021        📅 ] |
| | PARTNER CONTRIBUTIONS     | |   | +------------+ +------------+ |   | Reg No: [ MH-09-GC-1111     ] |
| | Raviraj: ₹1,50,000 (Net)  | |   | | Sold: 5    | | Avg Profit | |   | From:   [ Kolhapur Auction  ] |
| | Partner:   ₹50,000 (Net)  | |   | | Stock: 2   | | ₹10,000    | |   | Buy Date: [ 12 Oct 2026  📅 ] |
| +---------------------------+ |   | +------------+ +------------+ |   |                               |
| | Profit Earned:    ₹50,000 | |   | +------------+ +------------+ |   | 2. COST BREAKDOWN (INR)       |
| | Paid Out: ₹25k | Due: ₹25k| |   | | Avg Hold   | | Stuck >45d | |   | Buy Price: [ 34000          ] |
| +---------------------------+ |   | | 24 Days    | | 1 (₹44.5k) | |   | Repair:    [ 4500           ] |
|                               |   | +------------+ +------------+ |   | RTO/Paper: [ 2000           ] |
| [All][Cap In][Cap Out][Payout]|   |                               |   | Transfer:  [ 1500           ] |
|                               |   | MONTHLY PROFIT (6M)           |   | Rent:      [ 0              ] |
| +₹1,50,000  Capital In  Oct 1 |   |   |  _    _                   |   | Other:     [ 1000           ] |
| Raviraj • Bank Transfer       |   |   | | |  | |  _               |   | [ Total Landed Cost: ₹43,000 ]|
|-------------------------------|   |   |_|_|__|_|_|_|___           |   |                               |
| -₹12,500  Profit Payout Nov 2 |   |     Aug  Sep  Oct             |   | 3. STATUS & PRICING           |
| Raviraj • UPI • Oct split     |   |                               |   | [In Repair][In Stock][Sold]   |
|                  (+ Log Tx)   |   | TOP MODELS (PROFIT / DAYS)    |   | Target Price: [ 58000       ] |
+-------------------------------+   | 1. Splendor+   +₹22k • 19d    |   | (If Sold: Date + Sold Price)  |
| [Inventory] [Capital] [Stats] |   +-------------------------------+   | 4. REMARKS                    |
+-------------------------------+   | [Inventory] [Capital] [Stats] |   +-------------------------------+
   4. Capital / Cashbook Tab          5. Analytics Tab (Stats)            6. Add / Edit Vehicle Screen
```

## 5. Core Interaction Rules
- **Launch Gate:** Unauthenticated -> `LoginScreen`. Authenticated -> `BiometricLockScreen` (auto-triggers Fingerprint/PIN) -> `MainScaffold` (auto-ensures the signed-in user's `partner_profiles/{uid}` document exists).
- **3-Tab Bottom Navigation:** `Inventory`, `Capital`, `Analytics`.
- **My Profile (Top-Bar Menu):** Opens `ProfileDialog` allowing the signed-in user to edit **Name** and **Phone Number** while keeping **Email** read-only. Profile names replace raw emails across audit footers (`Added by` / `Updated by`) and populate the Partner dropdown.
- **Inventory Tab & Add/Edit Vehicle:** Pinned KPI strip (`Stock Count`, `Locked Capital`, `Cash in Hand`), Search bar, Status filter chips (`All`, `In Repair`, `In Stock`, `Sold`) with counts, Sort menu, aging badges (`31–45d` Amber, `>45d` Red), and `+ Add` FAB. `AddEditVehicleScreen` uses an editable **Brand dropdown** (replacing brand chip cards; typing a new brand saves it to `vahanbook_config/brands`), a **Month-Year picker** outputting strict `MM-YYYY`, **auto-hyphenated Vehicle Number** formatting (`MH-09-GC-1111`), and a dedicated **Transfer Cost** field.
- **Vehicle Detail Screen:** Hero header (with formatted `vehicleNumber`), 1-tap **Mark as Sold** dialog, quick `In Repair` <-> `In Stock` toggle, itemized Unit Economics card (including **Transfer Cost**), 50/50 split highlight box, remarks, resolved-name audit footer, Edit, and Delete (with confirmation dialog).
- **Capital Pool Tab:** Live `Cash in Hand`, `Locked in Stock`, `Total Pool Value`, **Partner Contributions** card (per-partner Net Capital Contributed & Profit Paid Out), and `Profit Settlement` (`Earned`, `Paid Out`, `Undistributed`). Type filter chips (`All`, `Capital In`, `Capital Out`, `Payout`, `Misc`), chronological transaction list with edit/delete, and `AddEditPoolTxSheet` featuring a **Transaction Type dropdown** (`Capital In`, `Capital Out`, `Profit Payout`, `Misc Expense`) and a **Partner dropdown** populated from `partner_profiles` (plus `Joint Pool` for `Misc Expense`).
- **Analytics Tab:** Time-range chips (`All Time`, `This Month`, `Last 3 Months`, `This Year`), Total Profit + 50/50 Split Hero Card, 2x2 KPI Grid, native Compose `Canvas` Cost Structure stacked bar (Buy / Repair / RTO / Transfer / Rent / Other) & 6-Month Profit bar chart, Model Performance Leaderboard, and Aging Watchlist (`>30d` unsold vehicles).
- **Backup & Restore:** Accessible from top-bar menu (`BackupInspectorDialog`). Shows last backup timestamp, counts, file size, **Share JSON** (`FileProvider`), and **Import / Restore JSON** (`OpenDocument` supporting both `v1` and `v2` snapshots with confirmation dialog + chunked `WriteBatch` commit).