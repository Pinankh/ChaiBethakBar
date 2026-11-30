package com.pinankh.chaibethakbar.util

import com.google.firebase.Timestamp
import com.pinankh.chaibethakbar.model.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class PurchaseReportSummary(
    val totalPurchasesPaise: Long = 0L,
    val totalPaidPaise: Long = 0L,
    val totalOutstandingPaise: Long = 0L,
    val purchaseCount: Int = 0,
    val postedCount: Int = 0,
    val partiallyPaidCount: Int = 0,
    val paidCount: Int = 0,
    val cancelledCount: Int = 0,
    val totalTaxPaise: Long = 0L,
    val totalDiscountPaise: Long = 0L,
    val bySupplier: Map<String, SupplierPurchaseStat> = emptyMap(),
    val byDay: Map<String, Long> = emptyMap(),
    val byItem: Map<String, ItemPurchaseStat> = emptyMap()
)

data class SupplierPurchaseStat(
    val supplierName: String,
    val totalPurchasesPaise: Long,
    val totalPaidPaise: Long,
    val outstandingPaise: Long,
    val count: Int
)

data class ItemPurchaseStat(
    val itemName: String,
    val baseQuantity: Long,
    val totalCostPaise: Long,
    val weightedAvgCostPerBaseUnit: Long
)

data class SupplierOutstandingSummary(
    val supplierId: String,
    val supplierName: String,
    val totalPurchasesPaise: Long,
    val totalPaymentsPaise: Long,
    val outstandingBalancePaise: Long,
    val unallocatedCreditsPaise: Long,
    val lastPaymentDate: String?,
    val invoices: List<Purchase>
)

data class InventoryValuationSummary(
    val inventoryItemId: String,
    val itemName: String,
    val categoryName: String,
    val itemType: String,
    val currentStockBaseUnits: Long,
    val baseUnit: String,
    val purchaseUnit: String,
    val conversionFactor: Long,
    val weightedAvgCostPaise: Long,
    val valuationPaise: Long,
    val isEstimatedCost: Boolean,
    val isLowStock: Boolean,
    val isOutOfStock: Boolean
)

data class ConsumptionReportSummary(
    val totalConsumptionByItem: Map<String, IngredientConsumptionStat> = emptyMap(),
    val consumptionByMenuItem: Map<String, MenuConsumptionStat> = emptyMap(),
    val consumptionByRecipe: Map<String, RecipeConsumptionStat> = emptyMap(),
    val wastagePaise: Long = 0L,
    val damageExpiryTotalBaseUnits: Map<String, Long> = emptyMap(),
    val reversedConsumptionBaseUnits: Map<String, Long> = emptyMap()
)

data class IngredientConsumptionStat(
    val itemName: String,
    val baseUnit: String,
    val consumedBaseUnits: Long,
    val estimatedCostPaise: Long
)

data class MenuConsumptionStat(
    val menuName: String,
    val orderedCount: Int
)

data class RecipeConsumptionStat(
    val recipeName: String,
    val version: Int,
    val consumedBaseUnits: Long
)

data class BusinessDashboardSummary(
    val grossSalesPaise: Long = 0L,
    val completedOrdersCount: Int = 0,
    val cashSalesPaise: Long = 0L,
    val onlineSalesPaise: Long = 0L,
    val purchaseTotalsPaise: Long = 0L,
    val supplierOutstandingPaise: Long = 0L,
    val inventoryValuationPaise: Long = 0L,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val wastageTotalPaise: Long = 0L,
    val estimatedCogsPaise: Long = 0L,
    val estimatedGrossProfitPaise: Long = 0L,
    val estimatedTaxPaise: Long = 0L
)

object BusinessReportCalculator {
    private val zoneId = ZoneId.of("Asia/Kolkata")

    fun isDateInRange(timestamp: Timestamp?, rangeType: String, customStart: String?, customEnd: String?): Boolean {
        if (timestamp == null) return false
        val date = Instant.ofEpochSecond(timestamp.seconds).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        return when (rangeType) {
            "TODAY" -> date == today
            "YESTERDAY" -> date == today.minusDays(1)
            "THIS_WEEK" -> !date.isBefore(today.minusDays(6)) && !date.isAfter(today)
            "THIS_MONTH" -> date.year == today.year && date.month == today.month
            "CUSTOM" -> {
                val start = customStart?.let { LocalDate.parse(it) } ?: LocalDate.MIN
                val end = customEnd?.let { LocalDate.parse(it) } ?: LocalDate.MAX
                !date.isBefore(start) && !date.isAfter(end)
            }
            else -> true
        }
    }

    fun isDateStringInRange(dateStr: String, rangeType: String, customStart: String?, customEnd: String?): Boolean {
        if (dateStr.isBlank()) return true
        val date = try { LocalDate.parse(dateStr) } catch (_: Exception) { return true }
        val today = LocalDate.now(zoneId)
        return when (rangeType) {
            "TODAY" -> date == today
            "YESTERDAY" -> date == today.minusDays(1)
            "THIS_WEEK" -> !date.isBefore(today.minusDays(6)) && !date.isAfter(today)
            "THIS_MONTH" -> date.year == today.year && date.month == today.month
            "CUSTOM" -> {
                val start = customStart?.let { LocalDate.parse(it) } ?: LocalDate.MIN
                val end = customEnd?.let { LocalDate.parse(it) } ?: LocalDate.MAX
                !date.isBefore(start) && !date.isAfter(end)
            }
            else -> true
        }
    }

    fun calculatePurchaseReport(
        purchases: List<Purchase>,
        rangeType: String,
        customStart: String?,
        customEnd: String?,
        filterSupplierId: String? = null
    ): PurchaseReportSummary {
        val filtered = purchases.filter { p ->
            val dateMatch = isDateStringInRange(p.purchaseDate, rangeType, customStart, customEnd)
            val supplierMatch = filterSupplierId.isNullOrBlank() || p.supplierId == filterSupplierId
            dateMatch && supplierMatch
        }

        var totalPurchases = 0L
        var totalPaid = 0L
        var totalOutstanding = 0L
        var totalTax = 0L
        var totalDiscount = 0L
        var postedCount = 0
        var partPaidCount = 0
        var paidCount = 0
        var cancelledCount = 0

        val supplierMap = mutableMapOf<String, MutableSupplierStat>()
        val dayMap = mutableMapOf<String, Long>()
        val itemMap = mutableMapOf<String, MutableItemPurchaseStat>()

        for (p in filtered) {
            when (p.status) {
                "DRAFT" -> {}
                "CANCELLED" -> cancelledCount++
                "POSTED" -> {
                    postedCount++
                    totalPurchases += p.totalPaise
                    totalPaid += p.paidAmountPaise
                    totalOutstanding += p.outstandingAmountPaise
                    totalTax += p.taxPaise
                    totalDiscount += p.discountPaise

                    if (p.paidAmountPaise >= p.totalPaise) paidCount++
                    else if (p.paidAmountPaise > 0L) partPaidCount++

                    val supStat = supplierMap.getOrPut(p.supplierId) {
                        MutableSupplierStat(p.supplierSnapshot.name.ifBlank { "Unknown Supplier" })
                    }
                    supStat.totalPurchases += p.totalPaise
                    supStat.totalPaid += p.paidAmountPaise
                    supStat.outstanding += p.outstandingAmountPaise
                    supStat.count++

                    val dayKey = p.purchaseDate.ifBlank { "Unknown" }
                    dayMap[dayKey] = (dayMap[dayKey] ?: 0L) + p.totalPaise

                    for (line in p.items) {
                        val itemStat = itemMap.getOrPut(line.inventoryItemId.ifBlank { line.inventoryItemName }) {
                            MutableItemPurchaseStat(line.inventoryItemName.ifBlank { "Item" })
                        }
                        itemStat.baseQuantity += line.baseQuantity
                        itemStat.totalCost += line.totalPaise
                    }
                }
            }
        }

        val bySupplier = supplierMap.entries.associate { (id, stat) ->
            id to SupplierPurchaseStat(
                supplierName = stat.name,
                totalPurchasesPaise = stat.totalPurchases,
                totalPaidPaise = stat.totalPaid,
                outstandingPaise = stat.outstanding,
                count = stat.count
            )
        }

        val byItem = itemMap.entries.associate { (id, stat) ->
            id to ItemPurchaseStat(
                itemName = stat.name,
                baseQuantity = stat.baseQuantity,
                totalCostPaise = stat.totalCost,
                weightedAvgCostPerBaseUnit = if (stat.baseQuantity > 0) stat.totalCost / stat.baseQuantity else 0L
            )
        }

        return PurchaseReportSummary(
            totalPurchasesPaise = totalPurchases,
            totalPaidPaise = totalPaid,
            totalOutstandingPaise = totalOutstanding,
            purchaseCount = postedCount + cancelledCount,
            postedCount = postedCount,
            partiallyPaidCount = partPaidCount,
            paidCount = paidCount,
            cancelledCount = cancelledCount,
            totalTaxPaise = totalTax,
            totalDiscountPaise = totalDiscount,
            bySupplier = bySupplier,
            byDay = dayMap,
            byItem = byItem
        )
    }

    fun calculateSupplierOutstandingReports(
        suppliers: List<Supplier>,
        purchases: List<Purchase>,
        payments: List<SupplierPayment>,
        rangeType: String,
        customStart: String?,
        customEnd: String?
    ): List<SupplierOutstandingSummary> {
        val paymentMap = payments.groupBy { it.supplierId }
        val purchaseMap = purchases.filter { it.status == "POSTED" }.groupBy { it.supplierId }

        return suppliers.map { supplier ->
            val supPurchases = purchaseMap[supplier.supplierId] ?: emptyList()
            val supPayments = paymentMap[supplier.supplierId] ?: emptyList()

            val filteredPurchases = supPurchases.filter { isDateStringInRange(it.purchaseDate, rangeType, customStart, customEnd) }
            val filteredPayments = supPayments.filter { isDateStringInRange(it.paymentDate, rangeType, customStart, customEnd) }

            val totalPurchases = filteredPurchases.sumOf { it.totalPaise }
            val totalPayments = filteredPayments.sumOf { it.amountPaise }
            val outstanding = maxOf(0L, totalPurchases - totalPayments)
            val unallocated = if (totalPayments > totalPurchases) totalPayments - totalPurchases else 0L
            val lastPayment = filteredPayments.maxByOrNull { it.paymentDate }?.paymentDate

            SupplierOutstandingSummary(
                supplierId = supplier.supplierId,
                supplierName = supplier.name,
                totalPurchasesPaise = totalPurchases,
                totalPaymentsPaise = totalPayments,
                outstandingBalancePaise = outstanding,
                unallocatedCreditsPaise = unallocated,
                lastPaymentDate = lastPayment,
                invoices = filteredPurchases
            )
        }
    }

    fun calculateInventoryValuation(
        items: List<InventoryItem>,
        purchases: List<Purchase>
    ): List<InventoryValuationSummary> {
        val postedPurchases = purchases.filter { it.status == "POSTED" }
        val itemCostMap = mutableMapOf<String, Pair<Long, Long>>() // itemId -> (totalBaseQty, totalCostPaise)

        for (p in postedPurchases) {
            for (line in p.items) {
                if (line.inventoryItemId.isNotBlank() && line.baseQuantity > 0) {
                    val current = itemCostMap.getOrPut(line.inventoryItemId) { Pair(0L, 0L) }
                    itemCostMap[line.inventoryItemId] = Pair(current.first + line.baseQuantity, current.second + line.totalPaise)
                }
            }
        }

        return items.map { item ->
            val costPair = itemCostMap[item.inventoryItemId]
            val wacPaise: Long
            val isEstimated: Boolean

            if (costPair != null && costPair.first > 0L) {
                wacPaise = costPair.second / costPair.first
                isEstimated = false
            } else if (item.defaultPurchaseRatePaise > 0L && item.conversionFactor > 0L) {
                wacPaise = item.defaultPurchaseRatePaise / item.conversionFactor
                isEstimated = true
            } else {
                wacPaise = 0L
                isEstimated = true
            }

            val valuation = Math.multiplyExact(item.currentStockBaseUnits, wacPaise)
            val isLow = item.minimumStockBaseUnits > 0 && item.currentStockBaseUnits <= item.minimumStockBaseUnits
            val isOut = item.currentStockBaseUnits <= 0L

            InventoryValuationSummary(
                inventoryItemId = item.inventoryItemId,
                itemName = item.name,
                categoryName = item.categoryName,
                itemType = item.itemType,
                currentStockBaseUnits = item.currentStockBaseUnits,
                baseUnit = item.baseUnit,
                purchaseUnit = item.purchaseUnit,
                conversionFactor = item.conversionFactor,
                weightedAvgCostPaise = wacPaise,
                valuationPaise = valuation,
                isEstimatedCost = isEstimated,
                isLowStock = isLow,
                isOutOfStock = isOut
            )
        }
    }

    fun calculateConsumptionReport(
        movements: List<StockMovement>,
        rangeType: String,
        customStart: String?,
        customEnd: String?,
        valuationMap: Map<String, Long>
    ): ConsumptionReportSummary {
        val filtered = movements.filter { m ->
            isDateInRange(m.createdAt ?: m.operationTimestamp, rangeType, customStart, customEnd)
        }

        val itemConsumptionMap = mutableMapOf<String, Long>()
        val menuConsumptionMap = mutableMapOf<String, Int>()
        val recipeConsumptionMap = mutableMapOf<String, Long>()
        val damageExpiryMap = mutableMapOf<String, Long>()
        val reversedMap = mutableMapOf<String, Long>()
        var totalWastagePaise = 0L

        for (m in filtered) {
            when (m.movementType) {
                "SALE_OUT" -> {
                    val key = m.inventoryItemId
                    if (key.isNotBlank()) {
                        itemConsumptionMap[key] = (itemConsumptionMap[key] ?: 0L) + m.quantityBaseUnits
                    }
                    val recipeKey = "${m.recipeId}_v${m.recipeVersion}"
                    if (m.recipeId.isNotBlank()) {
                        recipeConsumptionMap[recipeKey] = (recipeConsumptionMap[recipeKey] ?: 0L) + m.quantityBaseUnits
                    }
                    for (contrib in m.contributions) {
                        val contribKey = contrib.menuItemName.ifBlank { contrib.menuItemId }
                        if (contribKey.isNotBlank()) {
                            menuConsumptionMap[contribKey] = (menuConsumptionMap[contribKey] ?: 0) + contrib.orderedMenuQty
                        }
                    }
                }
                "SALE_REVERSAL_IN" -> {
                    val key = m.inventoryItemId
                    if (key.isNotBlank()) {
                        reversedMap[key] = (reversedMap[key] ?: 0L) + m.quantityBaseUnits
                    }
                }
                "DAMAGE_OUT", "EXPIRY_OUT", "STOCK_ADJUSTMENT_OUT" -> {
                    val key = m.inventoryItemId
                    if (key.isNotBlank()) {
                        damageExpiryMap[key] = (damageExpiryMap[key] ?: 0L) + m.quantityBaseUnits
                        val wac = valuationMap[key] ?: 0L
                        totalWastagePaise += Math.multiplyExact(m.quantityBaseUnits, wac)
                    }
                }
            }
        }

        for ((itemId, revQty) in reversedMap) {
            val current = itemConsumptionMap[itemId] ?: 0L
            itemConsumptionMap[itemId] = maxOf(0L, current - revQty)
        }

        val byItem = itemConsumptionMap.entries.associate { (itemId, qty) ->
            itemId to IngredientConsumptionStat(
                itemName = itemId,
                baseUnit = "",
                consumedBaseUnits = qty,
                estimatedCostPaise = Math.multiplyExact(qty, valuationMap[itemId] ?: 0L)
            )
        }

        val byMenu = menuConsumptionMap.entries.associate { (name, count) ->
            name to MenuConsumptionStat(menuName = name, orderedCount = count)
        }

        val byRecipe = recipeConsumptionMap.entries.associate { (recipeKey, qty) ->
            recipeKey to RecipeConsumptionStat(recipeName = recipeKey, version = 1, consumedBaseUnits = qty)
        }

        return ConsumptionReportSummary(
            totalConsumptionByItem = byItem,
            consumptionByMenuItem = byMenu,
            consumptionByRecipe = byRecipe,
            wastagePaise = totalWastagePaise,
            damageExpiryTotalBaseUnits = damageExpiryMap,
            reversedConsumptionBaseUnits = reversedMap
        )
    }

    fun calculateBusinessSummary(
        orders: List<PosOrder>,
        purchases: List<Purchase>,
        payments: List<SupplierPayment>,
        movements: List<StockMovement>,
        inventoryItems: List<InventoryItem>,
        rangeType: String,
        customStart: String?,
        customEnd: String?
    ): BusinessDashboardSummary {
        val filteredOrders = orders.filter { o ->
            isDateInRange(o.closedAt ?: o.createdAt, rangeType, customStart, customEnd)
        }
        val paidOrders = filteredOrders.filter { it.status == "PAID" }

        val grossSales = paidOrders.sumOf { it.totalPaise }
        val completedCount = paidOrders.size
        val cashSales = paidOrders.filter { it.paymentMode.equals("CASH", true) }.sumOf { it.totalPaise }
        val onlineSales = paidOrders.filter { it.paymentMode.equals("ONLINE", true) }.sumOf { it.totalPaise }
        val estimatedTax = paidOrders.sumOf { it.cgstPaise + it.sgstPaise + it.vatPaise }

        val purchaseSummary = calculatePurchaseReport(purchases, rangeType, customStart, customEnd)
        val purchaseTotals = purchaseSummary.totalPurchasesPaise

        val postedPurchases = purchases.filter { it.status == "POSTED" }
        val totalPostedPurchases = postedPurchases.sumOf { it.totalPaise }
        val totalSupplierPayments = payments.sumOf { it.amountPaise }
        val supplierOutstanding = totalPostedPurchases - totalSupplierPayments

        val valuations = calculateInventoryValuation(inventoryItems, purchases)
        val inventoryValuation = valuations.sumOf { it.valuationPaise }
        val lowStockCount = valuations.count { it.isLowStock }
        val outOfStockCount = valuations.count { it.isOutOfStock }

        val valuationMap = valuations.associate { it.inventoryItemId to it.weightedAvgCostPaise }
        val consumptionSummary = calculateConsumptionReport(movements, rangeType, customStart, customEnd, valuationMap)
        val wastageTotals = consumptionSummary.wastagePaise

        val estimatedCogs = consumptionSummary.totalConsumptionByItem.values.sumOf { it.estimatedCostPaise }
        val revenueExcludingTax = grossSales - estimatedTax
        val estimatedGrossProfit = revenueExcludingTax - estimatedCogs

        return BusinessDashboardSummary(
            grossSalesPaise = grossSales,
            completedOrdersCount = completedCount,
            cashSalesPaise = cashSales,
            onlineSalesPaise = onlineSales,
            purchaseTotalsPaise = purchaseTotals,
            supplierOutstandingPaise = if (supplierOutstanding > 0L) supplierOutstanding else 0L,
            inventoryValuationPaise = inventoryValuation,
            lowStockCount = lowStockCount,
            outOfStockCount = outOfStockCount,
            wastageTotalPaise = wastageTotals,
            estimatedCogsPaise = estimatedCogs,
            estimatedGrossProfitPaise = estimatedGrossProfit,
            estimatedTaxPaise = estimatedTax
        )
    }

    private class MutableSupplierStat(val name: String) {
        var totalPurchases: Long = 0L
        var totalPaid: Long = 0L
        var outstanding: Long = 0L
        var count: Int = 0
    }

    private class MutableItemPurchaseStat(val name: String) {
        var baseQuantity: Long = 0L
        var totalCost: Long = 0L
    }
}
