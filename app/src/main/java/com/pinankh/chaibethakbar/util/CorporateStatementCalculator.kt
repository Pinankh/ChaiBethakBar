package com.pinankh.chaibethakbar.util

import com.pinankh.chaibethakbar.model.CorporateLedgerEntry

data class StatementPeriodResult(
    val startDate: String,
    val endDate: String,
    val openingBalancePaise: Long,
    val periodEntries: List<LedgerEntryWithRunningBalance>,
    val totalDebitPaise: Long,
    val totalCreditPaise: Long,
    val closingBalancePaise: Long
)

data class LedgerEntryWithRunningBalance(
    val entry: CorporateLedgerEntry,
    val runningBalancePaise: Long
)

object CorporateStatementCalculator {

    fun calculateStatement(
        allEntries: List<CorporateLedgerEntry>,
        startDate: String,
        endDate: String
    ): StatementPeriodResult {
        val sortedEntries = allEntries.sortedWith(
            compareBy<CorporateLedgerEntry> { it.entryDate }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.entryId }
        )

        var openingBalance = 0L
        for (entry in sortedEntries) {
            if (entry.entryDate < startDate) {
                openingBalance += (entry.debitPaise - entry.creditPaise)
            }
        }

        var running = openingBalance
        val periodEntries = mutableListOf<LedgerEntryWithRunningBalance>()
        var totalDebit = 0L
        var totalCredit = 0L

        for (entry in sortedEntries) {
            if (entry.entryDate in startDate..endDate) {
                running += (entry.debitPaise - entry.creditPaise)
                periodEntries.add(LedgerEntryWithRunningBalance(entry, running))
                totalDebit += entry.debitPaise
                totalCredit += entry.creditPaise
            }
        }

        val closingBalance = openingBalance + totalDebit - totalCredit

        return StatementPeriodResult(
            startDate = startDate,
            endDate = endDate,
            openingBalancePaise = openingBalance,
            periodEntries = periodEntries,
            totalDebitPaise = totalDebit,
            totalCreditPaise = totalCredit,
            closingBalancePaise = closingBalance
        )
    }
}
