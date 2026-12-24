# Financial Invariants, Ledger Consistency, and Transaction Safety — Corporate Module

## 1. Unambiguous Accounting Model & Ledger Consistency
- **Sales & Receivable Event**: A confirmed corporate delivery (`status == "CONFIRMED"`) creates the sales and receivable event **exactly once**. This is posted to the ledger as a `DEBIT_DELIVERY` entry with the delivery's total paise.
- **Monthly Invoice Summary**: Monthly invoices (`CorporateInvoice`) summarize previously confirmed deliveries for the billing period (`billingMonth`).
- **Invoice Finalization Ledger Rules**: Finalizing an invoice **must not** create duplicate revenue or duplicate receivables. The ledger entry for invoice finalization is categorized as `INFO_INVOICE` (Informational Reference) with `debitPaise = 0L` and `creditPaise = 0L`. It links the invoice number to the underlying deliveries without altering the receivable balance.
- **Payments Reduce Receivables**: Payments received from corporate customers are posted as `CREDIT_PAYMENT` entries, reducing the outstanding accounts receivable.
- **Adjustments & Credit Notes**: Corrections, returns, or write-offs are posted through explicit `CREDIT_ADJUSTMENT` or `DEBIT_ADJUSTMENT` entries backed by `CorporateAdjustment` records.
- **Idempotent Finalization**: Repeated invoice finalization calls are guaranteed to be safe and produce zero financial delta.

## 2. Inventory Idempotency & Stock Movement Strategy
Treating a simple boolean flag (`inventoryDeducted`) as an absolute guarantee is insufficient for distributed offline-first clients. The inventory deduction strategy mandates:
- **Stable Corporate Delivery Operation ID**: Generated deterministically from customer, date, and time slot (e.g. `corp_delivery_{customerId}_{deliveryDate}_{deliveryTimeSlot}`).
- **Deterministic Stock Movement IDs**: Generated as `corpsaleout_{deliveryId}_{inventoryItemId}`, ensuring that retrying a write batch or transaction overwrites or skips identical movements safely.
- **Expected Status Transition**: Deliveries transition from `DRAFT` $\rightarrow$ `CONFIRMED`.
- **Server-Enforced Conditional Update**: Firestore security rules or server-side transactions must enforce that `inventoryDeducted == false` at the moment of status transition to `CONFIRMED`.
- **Movement Payload Verification**: Prior to writing movements, the system verifies whether movement documents already exist for the given `deliveryId`.
- **Retry Recovery**: In the event of an ambiguous network response, idempotent IDs ensure safe retry recovery.
- **Recipe Integration**: Confirmed deliveries aggregate menu item quantities and compute ingredient base-unit consumption using active `Recipe` definitions, generating `SALE_OUT` stock movements with complete `RecipeContribution` snapshots.

## 3. Backend Transaction Requirements
Operations are classified into two distinct tiers:
### A. Safe Client-Side Draft / Offline Operations
- Creating draft schedules or deliveries.
- Editing corporate customer details or schedules.
- Viewing local ledger and delivery reports.

### B. Operations Requiring Trusted Server-Side Transaction Enforcement
- **Delivery Confirmation & Inventory Deduction**: Must occur within an atomic Firestore transaction to ensure stock counts are updated correctly and duplicate deductions are prevented.
- **Invoice Finalization**: Locking deliveries for a billing month to prevent overlapping or duplicate billing.
- **Payment Posting & Allocation**: Ensuring payments are allocated to invoices without race conditions in concurrent multi-device environments.
- **Credit Adjustments**: Auditing and applying credit notes or write-offs.
*Note: Deterministic document IDs provide idempotency during retries, but strict concurrency protection for credit limits and payment allocations requires server-side transaction enforcement.*

## 4. Credit Limit Semantics & Operational Policy
- **Optional Credit Limit**: `creditLimitPaise` can be set per customer (0L represents unconstrained or default policy).
- **Warning & Owner Approval**: When projected outstanding balance exceeds `creditLimitPaise`, the system triggers a warning and requires explicit owner authorization.
- **Operational Policy (Non-Blocking Physical Deliveries)**: **Exceeding the credit limit must not block recording an already physically delivered order.** Because physical tea/snacks have already been delivered and consumed, blocking the POS record would create financial mismatch, unrecorded revenue, and ledger corruption. Instead, delivery confirmation proceeds with a warning flag (`creditLimitExceeded = true`), requiring owner sign-off while preserving accurate financial records.
- **Overdue Balance Calculation**: Calculated as the sum of unpaid invoice receivables past their billing due date.
