/**
 * Trusted Firebase Cloud Function (Callable) for Corporate Payment Recording & Allocation.
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = admin.firestore();

exports.recordCorporatePayment = functions.https.onCall(async (data, context) => {
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Authentication required to record corporate payments.");
  }

  const { customerId, amountPaise, paymentMode, paymentDate, referenceNumber, notes, allocations, idempotencyKey } = data;

  if (!customerId || typeof customerId !== "string" || customerId.trim() === "") {
    throw new functions.https.HttpsError("invalid-argument", "customerId is required.");
  }
  if (typeof amountPaise !== "number" || amountPaise <= 0) {
    throw new functions.https.HttpsError("invalid-argument", "amountPaise must be greater than zero.");
  }
  if (!paymentMode || typeof paymentMode !== "string") {
    throw new functions.https.HttpsError("invalid-argument", "paymentMode is required.");
  }
  if (!idempotencyKey || typeof idempotencyKey !== "string" || idempotencyKey.trim() === "") {
    throw new functions.https.HttpsError("invalid-argument", "idempotencyKey is required.");
  }

  const sanitizedAllocations = Array.isArray(allocations) ? allocations : [];
  const totalAllocated = sanitizedAllocations.reduce((sum, a) => sum + (a.allocatedPaise || 0), 0);
  if (totalAllocated > amountPaise) {
    throw new functions.https.HttpsError("invalid-argument", "Total allocations cannot exceed received payment amount.");
  }

  const unallocatedCredit = amountPaise - totalAllocated;
  const idemRef = db.collection("idempotency_keys").doc(idempotencyKey);
  const paymentRef = db.collection("corporate_payments").doc();
  const paymentId = paymentRef.id;
  const dateStr = paymentDate || new Date().toISOString().split("T")[0];

  return db.runTransaction(async (transaction) => {
    // 1. Idempotency check
    const idemSnap = await transaction.get(idemRef);
    if (idemSnap.exists) {
      const idemData = idemSnap.data();
      return { success: true, paymentId: idemData.paymentId, message: "Duplicate request handled idempotently." };
    }

    // 2. Validate customer
    const customerRef = db.collection("corporate_customers").doc(customerId);
    const customerSnap = await transaction.get(customerRef);
    if (!customerSnap.exists) {
      throw new functions.https.HttpsError("not-found", "Corporate customer not found.");
    }
    const customer = customerSnap.data();

    // 3. Validate and update invoices
    const invoiceUpdates = [];
    const allocatedInvoiceIds = [];

    for (const alloc of sanitizedAllocations) {
      const invId = alloc.invoiceId;
      const allocPaise = alloc.allocatedPaise || 0;
      if (allocPaise <= 0 || !invId) continue;

      const invRef = db.collection("corporate_invoices").doc(invId);
      const invSnap = await transaction.get(invRef);
      if (!invSnap.exists) {
        throw new functions.https.HttpsError("not-found", `Invoice ${invId} not found.`);
      }
      const invoice = invSnap.data();

      if (invoice.status !== "FINALIZED") {
        throw new functions.https.HttpsError("failed-precondition", `Payments can only be allocated to FINALIZED invoices. Invoice ${invId} is ${invoice.status}.`);
      }
      if (invoice.customerId !== customerId) {
        throw new functions.https.HttpsError("permission-denied", `Invoice ${invId} does not belong to customer ${customerId}.`);
      }

      const currentPaid = invoice.paidAmountPaise || 0;
      const newPaid = currentPaid + allocPaise;
      const totalPaise = invoice.totalPaise || 0;

      if (newPaid > totalPaise) {
        throw new functions.https.HttpsError("invalid-argument", `Allocation of ${allocPaise} paise exceeds invoice ${invoice.invoiceNo} outstanding balance.`);
      }

      const newPaymentStatus = newPaid === 0 ? "UNPAID" : (newPaid < totalPaise ? "PARTIALLY_PAID" : "PAID");

      invoiceUpdates.push({
        ref: invRef,
        data: { paidAmountPaise: newPaid, paymentStatus: newPaymentStatus }
      });
      allocatedInvoiceIds.push(invId);
    }

    // 4. Create payment record
    const paymentData = {
      paymentId: paymentId,
      customerId: customerId,
      customerNameSnapshot: customer.companyName || "",
      amountPaise: amountPaise,
      paymentMode: paymentMode,
      paymentDate: dateStr,
      referenceNumber: referenceNumber || "",
      allocatedInvoiceIds: [...new Set(allocatedInvoiceIds)],
      unallocatedCreditPaise: unallocatedCredit,
      notes: notes || "",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    };
    transaction.set(paymentRef, paymentData);

    // 5. Create allocation records
    for (const alloc of sanitizedAllocations) {
      const allocPaise = alloc.allocatedPaise || 0;
      if (allocPaise <= 0 || !alloc.invoiceId) continue;

      const allocRef = db.collection("corporate_payment_allocations").doc();
      transaction.set(allocRef, {
        allocationId: allocRef.id,
        paymentId: paymentId,
        customerId: customerId,
        invoiceId: alloc.invoiceId,
        invoiceNo: alloc.invoiceNo || "",
        allocatedPaise: allocPaise,
        allocationDate: dateStr,
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    }

    // 6. Apply invoice updates
    for (const update of invoiceUpdates) {
      transaction.update(update.ref, update.data);
    }

    // 7. Post CREDIT_PAYMENT ledger entry (reduces accounts receivable)
    const entryId = `le_pay_${paymentId}`;
    const ledgerRef = db.collection("corporate_ledger").doc(entryId);
    transaction.set(ledgerRef, {
      entryId: entryId,
      customerId: customerId,
      entryDate: dateStr,
      entryType: "CREDIT_PAYMENT",
      referenceId: paymentId,
      referenceNumber: referenceNumber || "",
      debitPaise: 0,
      creditPaise: amountPaise,
      runningBalancePaise: amountPaise,
      notes: `Payment received (${paymentMode}) - Ref: ${referenceNumber || "N/A"}`,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    // 8. Store idempotency key record
    transaction.set(idemRef, {
      paymentId: paymentId,
      payloadHash: JSON.stringify({ customerId, amountPaise, paymentMode, allocations: sanitizedAllocations }),
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    return { success: true, paymentId: paymentId, amountPaise: amountPaise };
  });
});
