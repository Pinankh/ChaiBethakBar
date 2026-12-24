# Corporate Module Architecture — Chai Bathak Bar POS

## 1. Architectural Overview
The Corporate Module extends the existing MVVM + Repository pattern used throughout Chai Bathak Bar POS. It adheres to offline-first design principles, leveraging Firebase Cloud Firestore's persistent local cache and reactive Flow streams.

## 2. Layer Structure

### A. Domain Models (`com.pinankh.chaibethakbar.model`)
- Pure, immutable Kotlin data classes with default argument values for safe Firestore deserialisation.
- All monetary amounts stored as `Long` paise.
- Explicit status and transaction enums/strings.

### B. Repositories (`com.pinankh.chaibethakbar.data`)
- `CorporateRepository` (to be implemented in subsequent phases) will manage:
  - Real-time Firestore Flow listeners for customers, schedules, deliveries, invoices, payments, ledger, and adjustments.
  - Offline-safe write batches and Firestore transactions for delivery confirmation, inventory deduction, invoice finalization, and payment recording.

### C. ViewModels & UI (`com.pinankh.chaibethakbar.ui.corporate`)
- Future ViewModels exposing StateFlow to corporate management screens in landscape tablet UI.

### D. Integration with Inventory & Recipes
- When a corporate delivery is confirmed:
  1. Delivery status changes to `CONFIRMED`.
  2. Inventory consumption is calculated using active `Recipe` definitions (aggregating ingredient base units) with deterministic stock movement IDs (`corpsaleout_{deliveryId}_{inventoryItemId}`).
  3. Immutable `StockMovement` records (`movementType = "SALE_OUT"`) are generated and applied to `inventory_items` stock counts atomically.
  4. `inventoryDeducted` flag and server-enforced conditional checks prevent duplicate inventory deductions.
