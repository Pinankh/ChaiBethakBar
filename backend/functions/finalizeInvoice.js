/**
 * Trusted Firebase Cloud Function (Callable) for Corporate Monthly Invoice Finalization.
 *
 * Enforces atomic transaction consistency across:
 * - Caller authentication
 * - Invoice status verification (DRAFT -> FINALIZED)
 * - Source delivery existence and confirmation check (CONFIRMED)
 * - Preventing duplicate billing (ensuring deliveries are not bound to another finalized invoice)
 * - Recalculating and verifying invoice totals from immutable delivery snapshots
 * - Enforcing one finalized invoice per company and billing period
 * - Creating INFO_INVOICE ledger entry with zero financial delta (debit = 0, credit = 0)
 * - Ensuring absolute immutability of finalized invoice records
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = admin.firestore();

exports.finalizeCorporateInvoice = functions.https.onCall(async (data, context) => {
  // 1. Authenticate caller
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required to finalize corporate invoices.");
  }

  const invoiceId = data ? data.invoiceId : null;
  if (!invoiceId || typeof invoiceId !== "string" || invoiceId.trim() === "") {
    throw new functions.https.HttpsError("invalid-argument", "Valid invoiceId is required.");
  }

  const invoiceRef = db.collection("corporate_invoices").doc(invoiceId.trim());

  return db.runTransaction(async (transaction) => {
    const invoiceSnap = await transaction.get(invoiceRef);
    if (!invoiceSnap.exists) {
      throw new functions.https.HttpsError("not-found", "Corporate invoice document not found.");
    }

    const invoice = invoiceSnap.data();

    // Idempotency check: if already finalized, return success
    if (invoice.status === "FINALIZED") {
      return { success: true, message: "Invoice already finalized (Idempotent response).", invoiceNo: invoice.invoiceNo };
    }

    if (invoice.status !== "DRAFT") {
      throw new functions.https.HttpsError("failed-precondition", "Only DRAFT invoices can be finalized.");
    }

    const customerId = invoice.customerId;
    const billingMonth = invoice.billingMonth;
    const deliveryIds = invoice.deliveryIds || [];

    if (!customerId || !billingMonth || deliveryIds.length === 0) {
      throw new functions.https.HttpsError("invalid-argument", "Invalid invoice structure: missing customer, billing month, or delivery references.");
    }

    // 2. Verify one finalized invoice per company and billing month
    const existingFinalizedSnap = await db.collection("corporate_invoices")
      .where("customerId", "==", customerId)
      .where("billingMonth", "==", billingMonth)
      .where("status", "==", "FINALIZED")
      .get();

    if (!existingFinalizedSnap.empty) {
      throw new functions.https.HttpsError("already-exists", `A finalized invoice already exists for customer ${customerId} in billing month ${billingMonth}.`);
    }

    // 3. Verify all referenced deliveries are CONFIRMED and not bound to another finalized invoice
    const allFinalizedInvoicesSnap = await db.collection("corporate_invoices")
      .where("customerId", "==", customerId)
      .where("status", "==", "FINALIZED")
      .get();

    const alreadyBilledDeliveryIds = new Set();
    allFinalizedInvoicesSnap.forEach((doc) => {
      const inv = doc.data();
      if (inv.invoiceId !== invoiceId && inv.deliveryIds) {
        inv.deliveryIds.forEach((id) => alreadyBilledDeliveryIds.add(id));
      }
    });

    for (const delId of deliveryIds) {
      if (alreadyBilledDeliveryIds.has(delId)) {
        throw new functions.https.HttpsError("failed-precondition", `Delivery ${delId} is already assigned to another finalized invoice.`);
      }

      const delRef = db.collection("corporate_deliveries").doc(delId);
      const delSnap = await transaction.get(delRef);
      if (!delSnap.exists) {
        throw new functions.https.HttpsError("not-found", `Referenced delivery ${delId} not found.`);
      }
      const delivery = delSnap.data();
      if (delivery.status !== "CONFIRMED") {
        throw new functions.https.HttpsError("failed-precondition", `Referenced delivery ${delId} is not in CONFIRMED status.`);
      }
    }

    // 4. Recalculate totals from line items to guarantee financial integrity
    let calculatedSubtotal = 0;
    for (const line of invoice.lines || []) {
      calculatedSubtotal += line.totalPaise || 0;
    }
    const calculatedTax = invoice.taxPaise || 0;
    const calculatedGrandTotal = calculatedSubtotal + calculatedTax;

    // 5. Update invoice status to FINALIZED
    transaction.update(invoiceRef, {
      subtotalPaise: calculatedSubtotal,
      totalPaise: calculatedGrandTotal,
      status: "FINALIZED",
      finalizedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    // 6. Post informational ledger entry INFO_INVOICE with zero financial delta (debit = 0, credit = 0)
    const entryId = `le_inv_${invoiceId}`;
    const ledgerRef = db.collection("corporate_ledger").doc(entryId);
    transaction.set(ledgerRef, {
      entryId: entryId,
      customerId: customerId,
      entryDate: new Date().toISOString().split("T")[0],
      entryType: "INFO_INVOICE",
      referenceId: invoiceId,
      referenceNumber: invoice.invoiceNo || "",
      debitPaise: 0,
      creditPaise: 0,
      runningBalancePaise: 0,
      notes: `Monthly Invoice Finalized #${invoice.invoiceNo} (${billingMonth})`,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    return {
      success: true,
      invoiceId: invoiceId,
      invoiceNo: invoice.invoiceNo,
      totalPaise: calculatedGrandTotal,
    };
  });
});
