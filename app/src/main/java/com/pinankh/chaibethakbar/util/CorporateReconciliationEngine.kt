package com.pinankh.chaibethakbar.util

import com.pinankh.chaibethakbar.model.*

enum class DiscrepancySeverity {
    INFO, WARNING, ERROR
}

data class ReconciliationDiscrepancy(
    val category: String,
    val severity: DiscrepancySeverity,
    val description: String,
    val recommendation: String,
    val referenceId: String = ""
)

data class ReconciliationReport(
    val customerId: String,
    val totalChecksRun: Int,
    val discrepancies: List<ReconciliationDiscrepancy>,
    val isConsistent: Boolean
)

object CorporateReconciliationEngine {

    fun reconcileCustomer(
        deliveries: List<CorporateDelivery>,
        invoices: List<CorporateInvoice>,
        payments: List<CorporatePayment>,
        allocations: List<CorporatePaymentAllocation>,
        ledger: List<CorporateLedgerEntry>
    ): ReconciliationReport {
        val discrepancies = mutableListOf<ReconciliationDiscrepancy>()
        var checksCount = 0

        val ledgerMap = ledger.associateBy { it.referenceId }

        // 1. Delivery Reconciliation
        for (delivery in deliveries) {
            checksCount++
            val entry = ledgerMap[delivery.deliveryId]
            if (delivery.status == "CONFIRMED") {
                if (entry == null) {
                    discrepancies.add(
                        ReconciliationDiscrepancy(
                            category = "Delivery",
                            severity = DiscrepancySeverity.ERROR,
                            description = "Confirmed delivery ${delivery.deliveryId} has no DEBIT_DELIVERY ledger entry.",
                            recommendation = "Verify backend confirmation transaction.",
                            referenceId = delivery.deliveryId
                        )
                    )
                } else if (entry.debitPaise != delivery.totalPaise) {
                    discrepancies.add(
                        ReconciliationDiscrepancy(
                            category = "Delivery",
                            severity = DiscrepancySeverity.ERROR,
                            description = "Delivery amount (${delivery.totalPaise}) does not match ledger debit (${entry.debitPaise}).",
                            recommendation = "Correct ledger entry amount.",
                            referenceId = delivery.deliveryId
                        )
                    )
                }
            } else {
                if (entry != null && entry.entryType == "DEBIT_DELIVERY") {
                    discrepancies.add(
                        ReconciliationDiscrepancy(
                            category = "Delivery",
                            severity = DiscrepancySeverity.ERROR,
                            description = "Draft or cancelled delivery ${delivery.deliveryId} improperly has recognized revenue in ledger.",
                            recommendation = "Remove invalid debit entry.",
                            referenceId = delivery.deliveryId
                        )
                    )
                }
            }
        }

        // 2. Invoice Reconciliation
        val billedDeliveryIds = mutableSetOf<String>()
        for (invoice in invoices.filter { it.status == "FINALIZED" }) {
            checksCount++
            val infoEntry = ledgerMap[invoice.invoiceId]
            if (infoEntry == null) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Invoice",
                        severity = DiscrepancySeverity.WARNING,
                        description = "Finalized invoice #${invoice.invoiceNo} has no INFO_INVOICE ledger entry.",
                        recommendation = "Post INFO_INVOICE entry.",
                        referenceId = invoice.invoiceId
                    )
                )
            } else if (infoEntry.debitPaise != 0L || infoEntry.creditPaise != 0L) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Invoice",
                        severity = DiscrepancySeverity.ERROR,
                        description = "INFO_INVOICE entry for #${invoice.invoiceNo} has non-zero financial values (debit=${infoEntry.debitPaise}, credit=${infoEntry.creditPaise}).",
                        recommendation = "Zero out debit and credit on INFO_INVOICE entries.",
                        referenceId = invoice.invoiceId
                    )
                )
            }

            // Check payment status invariant
            val expectedPaymentStatus = when {
                invoice.paidAmountPaise == 0L -> "UNPAID"
                invoice.paidAmountPaise < invoice.totalPaise -> "PARTIALLY_PAID"
                else -> "PAID"
            }
            if (invoice.paymentStatus != expectedPaymentStatus) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Invoice",
                        severity = DiscrepancySeverity.ERROR,
                        description = "Invoice #${invoice.invoiceNo} has paymentStatus '${invoice.paymentStatus}' inconsistent with paidAmount (${invoice.paidAmountPaise}/${invoice.totalPaise}). Expected '$expectedPaymentStatus'.",
                        recommendation = "Correct invoice payment status.",
                        referenceId = invoice.invoiceId
                    )
                )
            }

            for (dId in invoice.deliveryIds) {
                if (!billedDeliveryIds.add(dId)) {
                    discrepancies.add(
                        ReconciliationDiscrepancy(
                            category = "Invoice",
                            severity = DiscrepancySeverity.ERROR,
                            description = "Delivery $dId is assigned to multiple finalized invoices.",
                            recommendation = "Remove duplicate delivery assignment.",
                            referenceId = invoice.invoiceId
                        )
                    )
                }
            }
        }

        // 3. Payment Reconciliation
        for (payment in payments) {
            checksCount++
            val payEntry = ledgerMap[payment.paymentId]
            if (payEntry == null) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Payment",
                        severity = DiscrepancySeverity.ERROR,
                        description = "Payment ${payment.paymentId} has no CREDIT_PAYMENT ledger entry.",
                        recommendation = "Post missing payment ledger entry.",
                        referenceId = payment.paymentId
                    )
                )
            } else if (payEntry.creditPaise != payment.amountPaise) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Payment",
                        severity = DiscrepancySeverity.ERROR,
                        description = "Payment amount (${payment.amountPaise}) does not match ledger credit (${payEntry.creditPaise}).",
                        recommendation = "Correct payment credit entry.",
                        referenceId = payment.paymentId
                    )
                )
            }
        }

        // 4. Allocation Reconciliation
        val paymentAmounts = payments.associateBy({ it.paymentId }, { it.amountPaise })
        val paymentAllocSum = allocations.groupBy { it.paymentId }.mapValues { (_, allocs) -> allocs.sumOf { it.allocatedPaise } }

        for ((pId, totalAllocated) in paymentAllocSum) {
            checksCount++
            val pAmount = paymentAmounts[pId] ?: 0L
            if (totalAllocated > pAmount) {
                discrepancies.add(
                    ReconciliationDiscrepancy(
                        category = "Allocation",
                        severity = DiscrepancySeverity.ERROR,
                        description = "Total allocations ($totalAllocated) for payment $pId exceed payment amount ($pAmount).",
                        recommendation = "Adjust allocation records.",
                        referenceId = pId
                    )
                )
            }
        }

        return ReconciliationReport(
            customerId = deliveries.firstOrNull()?.customerId ?: invoices.firstOrNull()?.customerId ?: "",
            totalChecksRun = checksCount,
            discrepancies = discrepancies,
            isConsistent = discrepancies.none { it.severity == DiscrepancySeverity.ERROR }
        )
    }
}
