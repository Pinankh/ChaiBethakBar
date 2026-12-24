# Product Requirements Document (PRD) V3: Chai Bathak Bar — Corporate Customer Management & Monthly Billing Extension

## 1. Introduction & Objectives
Building upon the lightweight, paperless digital POS (PRD V2), Phase 14 introduces **Corporate Customer Management, Recurring Deliveries, and Monthly Billing** to Chai Bathak Bar POS.

This extension enables Chai Bathak Bar to manage B2B corporate accounts (such as offices, studios, and corporate clients) receiving recurring daily tea/snack deliveries, tracking actual delivered quantities vs scheduled quantities, generating monthly invoices, recording partial/full payments, maintaining financial ledgers, and integrating delivery inventory consumption with existing recipe and stock movement logic—all while maintaining the rigorous financial integrity, offline-first reliability, and paise-precision of the POS system.

## 2. Scope & Architectural Boundaries (Phase 14.1)
- **Phase 14.1 (Foundation Only):** Architecture, domain models, Firestore schema design, financial invariants, concurrency & transaction boundary documentation, credit limit operational policies, and foundation unit tests.
- **Restrictions:**
  - Do not change existing POS order settlement or regular retail sales.
  - Do not modify supplier or purchase functionality.
  - Do not change existing tax calculations.
  - Do not change authentication.
  - Do not change Firestore security rules unless strictly required and reviewed.
  - Do not implement complete business screens or modify existing POS UI in Phase 14.1.

## 3. Core Business Rules & Accounting Invariants
1. **Multiple Corporate Companies:** Support multiple corporate entities (`CorporateCustomer`).
2. **Recurring Delivery Schedules:** Every company can have a different recurring delivery schedule (`CorporateSchedule`) containing schedule items with scheduled quantities.
3. **Multiple Deliveries Per Day:** A company can receive multiple deliveries per day via explicit time slots (e.g. "08:30" morning tea, "16:30" evening tea).
4. **Delivered vs Scheduled Quantities:** Actual delivery quantities (`CorporateDeliveryItem.deliveredQty`) may differ from scheduled quantities (`CorporateScheduleItem.scheduledQty`). Only actual confirmed deliveries are chargeable.
5. **Chargeability & Ledger Consistency:** Confirmed deliveries (`status == "CONFIRMED"`) create sales and receivables (`DEBIT_DELIVERY`) **exactly once**. Monthly invoices (`CorporateInvoice`) summarize confirmed deliveries with informational ledger entries (`INFO_INVOICE`, zero financial delta), ensuring zero double-counting.
6. **Deferred Payments & Partial Settlements:** Corporate customers pay later, supporting partial payments, invoice allocation, and unallocated customer credits (`CorporatePayment`), which reduce receivables (`CREDIT_PAYMENT`).
7. **Adjustments & Credit Notes:** Corrections are handled via auditable credit/debit adjustments (`CorporateAdjustment`, `CREDIT_ADJUSTMENT`).
8. **Central Product Rates & Historical Price Snapshots:** Corporate product rates reference common catalog items, but historical delivery rates (`CorporateDeliveryItem.unitPricePaise`) must be snapshotted at delivery time and **never change** even if central menu prices are updated later.
9. **Separation of Corporate Sales:** Corporate deliveries and billing are strictly separated from ordinary retail paid POS orders (`orders` vs `corporate_*` collections).
10. **Inventory Consumption Integration:** Corporate delivery confirmation automatically integrates with existing recipe and inventory consumption logic by generating immutable `StockMovement` records (`SALE_OUT`) with deterministic IDs.
11. **Credit Limit Operational Policy:** Exceeding credit limits triggers a warning and requires owner approval, but **never blocks recording an already physically delivered order** to prevent ledger corruption.

## 4. Domain Model Specifications
All monetary values are stored in integer paise (`Long`). Immutable Kotlin data classes are used for all corporate domain entities:
- `CorporateCustomer`
- `CorporateSchedule`
- `CorporateScheduleItem`
- `CorporateDelivery`
- `CorporateDeliveryItem`
- `CorporateInvoice`
- `CorporateInvoiceLine`
- `CorporatePayment`
- `CorporateLedgerEntry`
- `CorporateAdjustment`

## 5. Firestore Collection Architecture
- `corporate_customers`
- `corporate_schedules`
- `corporate_deliveries`
- `corporate_invoices`
- `corporate_payments`
- `corporate_ledger`
- `corporate_adjustments`

## 6. Verification & Testing
- Comprehensive unit tests in `CorporateModelTest.kt` and `CorporateFinancialLedgerTest.kt` verifying model creation, paise precision, stable identifiers, monthly date boundaries, ledger consistency, invoice finalization idempotency, payment allocation, ledger running balances, and credit limit operational policies.
