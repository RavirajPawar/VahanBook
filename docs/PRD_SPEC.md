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
    REPO -->|Shared Workspace Sync + Offline Cache<br/>vehicles & pool_transactions| FS[(Firebase Firestore<br/>VahanBook Spark Free Tier)]
    REPO -->|Atomic Overwrite on Every Write| JSON[(Local Backup<br/>vahanbook_backup.json)]
    JSON -->|Import / Restore JSON| REPO
```

## 2. Authentication, Security & Shared Access
- **Invite-Only Access:** Partner accounts are created manually in Firebase Authentication Console (Email/Password). No public Sign-Up flow in the app.
- **Persistent Session + Device Lock:**
    - First launch: Partner logs in with Email + Password.
    - Subsequent launches: Firebase session persists; app immediately prompts Android's system **BiometricPrompt** (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).
    - If the device has no screen lock configured, fall back gracefully to Firebase password login.
- **Top-Bar Account Menu:** **Backup & Restore**, **Change Password** (requires current password re-authentication), and **Sign Out**.
- **Shared Partner Collections:** Both partners read and write the same top-level `vehicles/{vehicleId}` and `pool_transactions/{txId}` collections. See `docs/FIRESTORE_RULES.md` for production security rules.

## 3. Data Schema

### 3.1 Collection: `vehicles` (`vehicles/{vehicleId}`)
Future-ready for two-wheelers (Day 1), four-wheelers, and tractors:

| Field | Type | Required | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `String` | Yes | Firestore document ID (UUID) |
| `vehicleType` | `VehicleType` | Yes | `TWO_WHEELER` (default), `FOUR_WHEELER`, `TRACTOR` (hidden on Day 1 UI) |
| `brand` | `String` | Yes | e.g., `Hero`, `Honda`, `TVS`, `Bajaj` |
| `model` | `String` | Yes | e.g., `Splendor Plus`, `Activa 6G` |
| `monthYear` | `String` | Yes | Mfg Month-Year (e.g., `Apr 2021` or `04-2021`) |
| `vehicleNumber` | `String` | Yes | Registration number, auto-uppercased (e.g., `MH-09-AB-1234`) |
| `buyDate` | `Long` | Yes | Epoch millis (defaults to today) |
| `boughtFrom` | `String` | Yes | Auction or dealer name (e.g., `Kolhapur Auction`) |
| `buyPrice` | `Double` | Yes | Base purchase/auction price (INR) |
| `repairCost` | `Double` | No | Default `0.0` |
| `rtoPaperCost` | `Double` | No | RTO, NOC, transfer, challans. Default `0.0` |
| `rentCost` | `Double` | No | Garage/parking/storage rent allocation. Default `0.0` |
| `otherCost` | `Double` | No | Transport, washing, misc. Default `0.0` |
| `status` | `VehicleStatus` | Yes | `IN_REPAIR`, `IN_STOCK`, `SOLD` |
| `targetPrice` | `Double` | No | Expected selling price. Default `0.0` |
| `soldDate` | `Long?` | No | Epoch millis; required when `status == SOLD` |
| `soldPrice` | `Double?` | No | Final sale price; required when `status == SOLD` |
| `remarks` | `String` | No | Free-text notes |
| `createdAt` | `Long` | Yes | Epoch millis |
| `updatedAt` | `Long` | Yes | Epoch millis |
| `createdBy` | `String` | Yes | Authenticated user email |
| `updatedBy` | `String` | Yes | Authenticated user email |

**Computed Properties on `Vehicle` (Kotlin-only, annotated `@get:Exclude` for Firestore):**
- `totalCost = buyPrice + repairCost + rtoPaperCost + rentCost + otherCost`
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
| `type` | `PoolTxType` | Yes | `CAPITAL_IN`, `PROFIT_PAYOUT`, `CAPITAL_WITHDRAWAL`, `MISC_EXPENSE` |
| `amount` | `Double` | Yes | Positive INR value (> 0) |
| `partnerName` | `String` | Yes | Partner involved (e.g., `Raviraj`, `Partner`, `Joint Pool`) |
| `paymentMode` | `PaymentMode` | Yes | `UPI`, `BANK_TRANSFER`, `CASH` |
| `date` | `Long` | Yes | Epoch millis |
| `note` | `String` | No | e.g., `"Initial tranche"`, `"Oct 50/50 profit split"` |
| `createdAt` | `Long` | Yes | Epoch millis |
| `updatedAt` | `Long` | Yes | Epoch millis |
| `createdBy` | `String` | Yes | Authenticated user email |
| `updatedBy` | `String` | Yes | Authenticated user email |

**Computed Pool & Settlement Formulas (`CapitalSummary`):**
- `totalCapitalInvested = sum(CAPITAL_IN) - sum(CAPITAL_WITHDRAWAL)`
- `capitalLockedInVehicles = sum(totalCost)` for all unsold vehicles (`IN_REPAIR` + `IN_STOCK`)
- `totalRealizedProfit = sum(netProfit)` for all `SOLD` vehicles
- `totalProfitPaidOut = sum(PROFIT_PAYOUT)`
- `totalMiscExpenses = sum(MISC_EXPENSE)`
- `undistributedProfit = totalRealizedProfit - totalProfitPaidOut - totalMiscExpenses`
- `cashInHand = totalCapitalInvested + totalRealizedProfit - capitalLockedInVehicles - totalProfitPaidOut - totalMiscExpenses`
- `totalBusinessValue = cashInHand + capitalLockedInVehicles`

### 3.3 Local JSON Backup Format (`vahanbook_backup.json`)
Overwritten atomically (`write .tmp -> rename`) on every write operation. Stored in app-private external documents dir, shareable via `FileProvider`, and importable via `OpenDocument`:

```json
{
  "schemaVersion": 1,
  "lastBackedUpAt": "2026-12-06T16:15:00+05:30",
  "exportedBy": "partner@vahanbook.com",
  "vehicles": [ ... ],
  "poolTransactions": [ ... ]
}
```

## 4. UI Wireframes (Material 3)

### Flow 1: Auth, Inventory Tab & Vehicle Detail

```text
+-------------------------------+   +-------------------------------+   +-------------------------------+
|           VahanBook           |   | VahanBook   [Search] [Menu]   |   | <- Hero Splendor Plus  [Edit] |
|     Vehicle Business Ledger   |   +-------------------------------+   +-------------------------------+
|                               |   | +---------------------------+ |   | MH-09-AB-1234 • Apr 2021      |
|  Email                        |   | | Stock: 3  Locked: ₹1.35L  | |   | [IN STOCK]       [18 Days]    |
|  [ partner@vahanbook.com    ] |   | | Cash: ₹65,000             | |   | Bought: Kolhapur Auction      |
|                               |   | +---------------------------+ |   +-------------------------------+
|  Password                     |   | [All 8][Repair 1][Stock 2] -> |   | [ Mark as Sold ] [In Repair]  |
|  [ ••••••••••••        (eye)] |   | Sort: Oldest Held v           |   +-------------------------------+
|                               |   |                               |   | UNIT ECONOMICS                |
|  [         Sign In          ] |   | +---------------------------+ |   | Buy Price             ₹34,000 |
|                               |   | | Hero Splendor Plus [2021] | |   | Repair Cost            ₹4,500 |
|       Forgot Password?        |   | | MH-09-AB-1234 • [IN STOCK]| |   | RTO & Paper            ₹3,500 |
|                               |   | | Cost: ₹43k | Tgt: ₹58k    | |   | Rent / Other           ₹1,000 |
|  (Subsequent launches trigger |   | | Held: 18d (Normal)        | |   | ----------------------------- |
|   OS Fingerprint / PIN lock)  |   | +---------------------------+ |   | Total Cost            ₹43,000 |
|                               |   |                               |   | Target Price          ₹58,000 |
|                               |   | +---------------------------+ |   | +---------------------------+ |
|                               |   | | TVS Jupiter       [2021]  | |   | | Est. Profit: +₹15,000     | |
|                               |   | | MH-09-GH-3456 • [IN STOCK]| |   | | 50/50 Share: ₹7,500 each  | |
|                               |   | | Cost: ₹44.5k | Tgt: ₹56k  | |   | +---------------------------+ |
|                               |   | | [!] Held: 47d (Stuck)     | |   |                               |
|                               |   | +---------------------------+ |   | Remarks: New rear tyre fitted |
|                               |   |                    (+ Add)    |   | Added by friend • 2d ago      |
|                               |   +-------------------------------+   | [ Delete Vehicle ]            |
|                               |   | [Inventory] [Capital] [Stats] |   +-------------------------------+
+-------------------------------+   +-------------------------------+   +-------------------------------+
   1. Launch / Login Screen            2. Inventory Tab (Home)            3. Vehicle Detail Screen
```

### Flow 2: Capital Pool Tab, Analytics Tab & Add/Edit Vehicle

```text
+-------------------------------+   +-------------------------------+   +-------------------------------+
| Capital Pool          [Menu]  |   | Analytics             [Menu]  |   | <- Add / Edit Vehicle  [Save] |
+-------------------------------+   +-------------------------------+   +-------------------------------+
| +---------------------------+ |   | [All] [Month] [3M] [Year]     |   | 1. VEHICLE IDENTITY           |
| | Cash in Hand:   ₹1,45,000 | |   | +---------------------------+ |   | [Hero][Honda][TVS][Bajaj] ->  |
| | Locked in Stock:  ₹55,000 | |   | | Total Profit:   +₹50,000  | |   | Brand:  [ Hero              ] |
| | Total Pool Val: ₹2,00,000 | |   | | My 50%: ₹25k | His: ₹25k  | |   | Model:  [ Splendor Plus     ] |
| +---------------------------+ |   | +---------------------------+ |   | M-Year: [ Apr 2021          ] |
| | Profit Earned:    ₹50,000 | |   | +------------+ +------------+ |   | Reg No: [ MH-09-AB-1234     ] |
| | Profit Paid Out:  ₹25,000 | |   | | Sold: 5    | | Avg Profit | |   | From:   [ Kolhapur Auction  ] |
| | Undistributed:    ₹25,000 | |   | | Stock: 2   | | ₹10,000    | |   | Buy Date: [ 12 Oct 2026  📅 ] |
| +---------------------------+ |   | +------------+ +------------+ |   |                               |
|                               |   | +------------+ +------------+ |   | 2. COST BREAKDOWN (INR)       |
| [All] [Cap In] [Payout] [Out] |   | | Avg Hold   | | Stuck >45d | |   | Buy Price: [ 34000          ] |
|                               |   | | 24 Days    | | 1 (₹44.5k) | |   | Repair:    [ 4500           ] |
| +₹1,50,000  Capital In  Oct 1 |   | +------------+ +------------+ |   | RTO/Paper: [ 3500           ] |
| Raviraj • Bank Transfer       |   |                               |   | Rent:      [ 0              ] |
|-------------------------------|   | MONTHLY PROFIT (6M)           |   | Other:     [ 1000           ] |
| -₹12,500  Profit Payout Nov 2 |   |   |  _    _                   |   | [ Total Landed Cost: ₹43,000 ]|
| Raviraj • UPI • Oct split     |   |   | | |  | |  _               |   |                               |
|-------------------------------|   |   |_|_|__|_|_|_|___           |   | 3. STATUS & PRICING           |
| -₹12,500  Profit Payout Nov 2 |   |     Aug  Sep  Oct             |   | [In Repair][In Stock][Sold]   |
| Partner • Cash • Oct split    |   |                               |   | Target Price: [ 58000       ] |
|                               |   | TOP MODELS (PROFIT / DAYS)    |   | (If Sold: Date + Sold Price)  |
|                  (+ Log Tx)   |   | 1. Splendor+   +₹22k • 19d    |   |                               |
+-------------------------------+   | 2. Activa 6G   +₹18k • 21d    |   | 4. REMARKS                    |
| [Inventory] [Capital] [Stats] |   +-------------------------------+   | [ Notes...                  ] |
+-------------------------------+   | [Inventory] [Capital] [Stats] |   +-------------------------------+
   4. Capital / Cashbook Tab          5. Analytics Tab (Stats)            6. Add / Edit Vehicle Screen
```

## 5. Core Interaction Rules
- **Launch Gate:** Unauthenticated -> `LoginScreen`. Authenticated -> `BiometricLockScreen` (auto-triggers Fingerprint/PIN) -> `MainScaffold`.
- **3-Tab Bottom Navigation:** `Inventory`, `Capital`, `Analytics`.
- **Inventory Tab:** Pinned KPI strip (`Stock Count`, `Locked Capital`, `Cash in Hand`), Search bar, Status filter chips (`All`, `In Repair`, `In Stock`, `Sold`) with counts, Sort menu (`Newest Bought`, `Oldest Held`, `Highest Profit`, `Highest Cost`), color-coded vehicle cards with aging badges (`31–45d` Amber, `>45d` Red), and `+ Add` FAB.
- **Vehicle Detail Screen:** Hero header, 1-tap **Mark as Sold** dialog (captures Sold Date + Sold Price with live profit & 50/50 preview), quick `In Repair` <-> `In Stock` toggle, itemized Unit Economics card, 50/50 split highlight box, remarks, audit footer, Edit, and Delete (with confirmation dialog).
- **Capital Pool Tab:** Live `Cash in Hand`, `Locked in Stock`, `Total Pool Value`, and `Profit Settlement` (`Earned`, `Paid Out`, `Undistributed`). Type filter chips, chronological transaction list with edit/delete, and `AddEditPoolTxSheet`.
- **Analytics Tab:** Time-range chips (`All Time`, `This Month`, `Last 3 Months`, `This Year`), Total Profit + 50/50 Split Hero Card, 2x2 KPI Grid, native Compose `Canvas` Cost Structure stacked bar & 6-Month Profit bar chart, Model Performance Leaderboard, and Aging Watchlist (`>30d` unsold vehicles).
- **Backup & Restore:** Accessible from top-bar menu (`BackupInspectorDialog`). Shows last backup timestamp, counts, file size, **Share JSON** (`FileProvider`), and **Import / Restore JSON** (`OpenDocument` with confirmation dialog + chunked `WriteBatch` commit).