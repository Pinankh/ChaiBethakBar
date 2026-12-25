/**
 * Trusted Firebase Cloud Function (Callable) for Corporate Payment Reversal.
 *
 * Atomically reverses a corporate payment, restores invoice outstanding balances,
 * marks payment status as REVERSED, and posts a DEBIT_ADJUSTMENT ledger entry.
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = admin.firestore();

exports.reverseCorporatePayment = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required to reverse corporate payments.");
  }

  const { paymentId, reason } = data || {};
  if (!paymentId || typeof paymentId !== "string" || paymentId.trim() === "") {
    throw new functions.https.HttpsError("invalid-argument", "Valid paymentId is required.");
  }

  const cleanPaymentId = paymentId.trim();

  return db.runTransaction(async (transaction) => {
    const paymentRef = db.collection("corporate_payments").doc(cleanPaymentId);
    const paymentSnap = await transaction.get(paymentRef);
    if (!paymentSnap.exists) {
      throw new functions.https.HttpsError("not-found", "Payment record not found.");
    }
    const payment = paymentSnap.data();

    if (payment.status === "REVERSED") {
      return { success: true, message: "Payment already reversed (Idempotent response).", paymentId: cleanPaymentId };
    }

    // Fetch allocations for this payment
    const allocSnap = await db.collection("corporate_payment_allocations")
      .where("paymentId", "==", cleanPaymentId)
      .get();

    for (const allocDoc of allocSnap.docs) {
      const alloc = allocDoc.data();
      if (!alloc.invoiceId) continue;

      const invRef = db.collection("corporate_invoices").doc(alloc.invoiceId);
      const invSnap = await transaction.get(invRef);
      if (invSnap.exists) {
        const invoice = invSnap.data();
        const allocatedPaise = alloc.allocatedPaise || 0;
        const currentPaid = invoice.paidAmountPaise || 0;
        const newPaid = Math.max(0, currentPaid - allocatedPaise);
        const totalPaise = invoice.totalPaise || 0;
        const newStatus = newPaid === 0 ? "UNPAID" : (newPaid < totalPaise ? "PARTIALLY_PAID" : "PAID");

        transaction.update(invRef, {
          paidAmountPaise: newPaid,
          paymentStatus: newStatus,
        });
      }
    }

    // Update payment record to REVERSED
    transaction.update(paymentRef, {
      status: "REVERSED",
      reversedAt: admin.firestore.FieldValue.serverTimestamp(),
      reversalReason: reason || "Administrative reversal",
    });

    // Create DEBIT_ADJUSTMENT ledger entry (replaces the credit payment balance)
    const entryId = `le_rev_${cleanPaymentId}`;
    const ledgerRef = db.collection("corporate_ledger").doc(entryId);
    transaction.set(ledgerRef, {
      entryId: entryId,
      customerId: payment.customerId,
      entryDate: new Date().toISOString().split("T")[0],
      entryType: "DEBIT_ADJUSTMENT",
      referenceId: cleanPaymentId,
      referenceNumber: payment.referenceNumber || "",
      debitPaise: payment.amountPaise || 0,
      creditPaise: 0,
      runningBalancePaise: payment.amountPaise || 0,
      notes: `Payment reversal - Reason: ${reason || "Administrative correction"}`,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    return { success: true, paymentId: cleanPaymentId };
  });
});
