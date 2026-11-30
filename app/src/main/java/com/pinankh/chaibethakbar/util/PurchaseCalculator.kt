package com.pinankh.chaibethakbar.util

import com.pinankh.chaibethakbar.model.PurchaseLine

object PurchaseCalculator {
    fun calculateBaseQuantity(quantity: Int, conversionFactor: Long): Long {
        require(quantity >= 0) { "Quantity cannot be negative" }
        require(conversionFactor > 0) { "Conversion factor must be greater than 0" }
        // Overflow check
        return Math.multiplyExact(quantity.toLong(), conversionFactor)
    }

    fun calculateLineTotal(
        quantity: Int,
        ratePaise: Long,
        discountPaise: Long,
        taxType: String,
        taxPercent: Int
    ): PurchaseLineResult {
        require(quantity >= 0) { "Quantity cannot be negative" }
        require(ratePaise >= 0) { "Rate cannot be negative" }
        require(discountPaise >= 0) { "Discount cannot be negative" }
        require(taxPercent >= 0) { "Tax percent cannot be negative" }

        val grossAmount = Math.multiplyExact(quantity.toLong(), ratePaise)
        require(discountPaise <= grossAmount) { "Discount cannot exceed line subtotal" }
        val afterDiscount = grossAmount - discountPaise

        var cgst = 0L
        var sgst = 0L
        var totalTax = 0L

        if (taxType == "GST" && taxPercent > 0) {
            val taxAmount = Math.round((afterDiscount * taxPercent) / 100.0)
            cgst = taxAmount / 2
            sgst = taxAmount - cgst
            totalTax = cgst + sgst
        }

        val total = afterDiscount + totalTax

        return PurchaseLineResult(
            cgstPaise = cgst,
            sgstPaise = sgst,
            totalTaxPaise = totalTax,
            totalPaise = total
        )
    }

    fun calculatePurchaseTotal(lines: List<PurchaseLine>, additionalDiscountPaise: Long = 0L): PurchaseResult {
        var subtotal = 0L
        var totalTax = 0L
        var totalDiscount = additionalDiscountPaise

        for (line in lines) {
            val grossAmount = Math.multiplyExact(line.quantity.toLong(), line.ratePaise)
            subtotal = Math.addExact(subtotal, grossAmount)
            totalDiscount = Math.addExact(totalDiscount, line.discountPaise)
            totalTax = Math.addExact(totalTax, Math.addExact(line.cgstPaise, line.sgstPaise))
        }

        require(totalDiscount <= subtotal) { "Total discount cannot exceed subtotal" }
        val total = Math.addExact(subtotal - totalDiscount, totalTax)

        return PurchaseResult(
            subtotalPaise = subtotal,
            discountPaise = totalDiscount,
            taxPaise = totalTax,
            totalPaise = total
        )
    }
}

data class PurchaseLineResult(
    val cgstPaise: Long,
    val sgstPaise: Long,
    val totalTaxPaise: Long,
    val totalPaise: Long
)

data class PurchaseResult(
    val subtotalPaise: Long,
    val discountPaise: Long,
    val taxPaise: Long,
    val totalPaise: Long
)
