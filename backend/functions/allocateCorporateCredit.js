/**
 * Trusted Firebase Cloud Function (Callable) for Corporate Credit Allocation.
 *
 * Allocates available customer credit (or credit from an unallocated payment) to a finalized invoice.
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = admin.firestore();

exports.allocateCorporateCredit = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required to allocate corporate credit.");
  }

  const { customerId, invoiceId, allocatePaise, paymentId } = data || {};
  if (!customerId || !invoiceId || typeof allocatePaise !== "number" || allocatePaise <= 0) {
    throw new functions.https.HttpsError("invalid-argument", "customerId, invoiceId, and positive allocatePaise are required.");
  }

  return db.runTransaction(async (transaction) => {
    const invRef = db.collection("corporate_invoices").doc(invoiceId);
    const invSnap = await transaction.get(invRef);
    if (!invSnap.exists) {
      throw new functions.https.HttpsError("not-found", "Invoice not found.");
    }
    const invoice = invSnap.data();

    if (invoice.status !== "FINALIZED" || invoice.customerId !== customerId) {
      throw new functions.https.HttpsError("failed-precondition", "Invoice must be FINALIZED and belong to the specified customer.");
    }

    const currentPaid = invoice.paidAmountPaise || 0;
    const newPaid = currentPaid + allocatePaise;
    if (newPaid > (invoice.totalPaise || 0)) {
      throw new functions.https.HttpsError("invalid-argument", "Allocation exceeds invoice outstanding balance.");
    }

    // If paymentId is specified, check and deduct unallocated credit on that payment
    if (paymentId && paymentId !== "credit_allocation") {
      const payRef = db.collection("corporate_payments").doc(paymentId);
      const paySnap = await transaction.get(payRef);
      if (paySnap.exists) {
        const payment = paySnap.data();
        const availableCredit = payment.unallocatedCreditPaise || 0;
        if (availableCredit < allocatePaise) {
          throw new functions.https.HttpsError("failed-precondition", `Payment has insufficient unallocated credit (${availableCredit} available).`);
        }
        transaction.update(payRef, {
          unallocatedCreditPaise: availableCredit - allocatePaise,
          allocatedInvoiceIds: admin.firestore.FieldValue.arrayUnion(invoiceId)
        });
      }
    }

    const newPaymentStatus = newPaid === 0 ? "UNPAID" : (newPaid < (invoice.totalPaise || 0) ? "PARTIALLY_PAID" : "PAID");

    transaction.update(invRef, {
      paidAmountPaise: newPaid,
      paymentStatus: newPaymentStatus,
    });

    const allocRef = db.collection("corporate_payment_allocations").doc();
    transaction.set(allocRef, {
      allocationId: allocRef.id,
      paymentId: paymentId || "credit_allocation",
      customerId: customerId,
      invoiceId: invoiceId,
      invoiceNo: invoice.invoiceNo || "",
      allocatedPaise: allocatePaise,
      allocationDate: new Date().toISOString().split("T")[0],
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    return { success: true, invoiceId: invoiceId, newPaidAmountPaise: newPaid };
  });
});
