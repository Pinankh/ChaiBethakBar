package com.pinankh.chaibethakbar.util

import com.pinankh.chaibethakbar.model.CorporateInvoice
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class AgeingBucket(
    val category: String,
    val invoices: List<InvoiceAgeingItem>,
    val totalOutstandingPaise: Long
)

data class InvoiceAgeingItem(
    val invoice: CorporateInvoice,
    val dueDate: LocalDate,
    val daysOverdue: Long,
    val outstandingPaise: Long,
    val category: String
)

object CorporateAgeingCalculator {

    fun calculateAgeing(
        invoices: List<CorporateInvoice>,
        paymentDueDays: Int,
        currentDate: LocalDate = LocalDate.now()
    ): List<AgeingBucket> {
        val eligibleInvoices = invoices.filter { it.status == "FINALIZED" && it.paymentStatus != "PAID" }

        val items = eligibleInvoices.map { inv ->
            // Base date: finalizedAt or billingMonth start or createdAt
            val baseDate = try {
                LocalDate.parse(inv.startDate)
            } catch (_: Exception) {
                try {
                    LocalDate.parse("${inv.billingMonth}-01")
                } catch (_: Exception) {
                    currentDate
                }
            }

            val dueDate = baseDate.plusDays(paymentDueDays.toLong())
            val daysOverdue = ChronoUnit.DAYS.between(dueDate, currentDate)
            val outstanding = inv.totalPaise - inv.paidAmountPaise

            val category = when {
                daysOverdue <= 0 -> "Not yet due"
                daysOverdue in 1..30 -> "1-30 days overdue"
                daysOverdue in 31..60 -> "31-60 days overdue"
                daysOverdue in 61..90 -> "61-90 days overdue"
                else -> "More than 90 days overdue"
            }

            InvoiceAgeingItem(
                invoice = inv,
                dueDate = dueDate,
                daysOverdue = maxOf(0L, daysOverdue),
                outstandingPaise = outstanding,
                category = category
            )
        }

        val categories = listOf(
            "Not yet due",
            "1-30 days overdue",
            "31-60 days overdue",
            "61-90 days overdue",
            "More than 90 days overdue"
        )

        return categories.map { cat ->
            val catInvoices = items.filter { it.category == cat }
            AgeingBucket(
                category = cat,
                invoices = catInvoices,
                totalOutstandingPaise = catInvoices.sumOf { it.outstandingPaise }
            )
        }
    }
}
