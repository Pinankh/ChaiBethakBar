package com.pinankh.chaibethakbar

import com.google.firebase.Timestamp
import com.pinankh.chaibethakbar.model.*
import com.pinankh.chaibethakbar.util.BusinessReportCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class BusinessReportsTest {

    private val istZone = ZoneId.of("Asia/Kolkata")
    private val todayStr = LocalDate.now(istZone).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

    @Test
    fun `test posted vs draft and cancelled purchase totals`() {
        val purchases = listOf(
            Purchase(purchaseId = "P1", status = "POSTED", purchaseDate = todayStr, totalPaise = 100000L, paidAmountPaise = 40000L, outstandingAmountPaise = 60000L),
            Purchase(purchaseId = "P2", status = "DRAFT", purchaseDate = todayStr, totalPaise = 50000L),
            Purchase(purchaseId = "P3", status = "CANCELLED", purchaseDate = todayStr, totalPaise = 30000L),
            Purchase(purchaseId = "P4", status = "POSTED", purchaseDate = todayStr, totalPaise = 200000L, paidAmountPaise = 200000L, outstandingAmountPaise = 0L)
        )

        val summary = BusinessReportCalculator.calculatePurchaseReport(purchases, "TODAY", null, null)

        assertEquals(300000L, summary.totalPurchasesPaise)
        assertEquals(240000L, summary.totalPaidPaise)
        assertEquals(60000L, summary.totalOutstandingPaise)
        assertEquals(2, summary.postedCount)
        assertEquals(1, summary.cancelledCount)
    }

    @Test
    fun `test supplier outstanding and advance payment separation`() {
        val supplier = Supplier(supplierId = "S1", name = "Dairy Farm")
        val purchases = listOf(
            Purchase(purchaseId = "P1", supplierId = "S1", status = "POSTED", purchaseDate = todayStr, totalPaise = 100000L, outstandingAmountPaise = 100000L)
        )
        val payments = listOf(
            SupplierPayment(paymentId = "PY1", supplierId = "S1", amountPaise = 120000L, paymentDate = todayStr)
        )

        val summaries = BusinessReportCalculator.calculateSupplierOutstandingReports(
            listOf(supplier), purchases, payments, "TODAY", null, null
        )

        assertEquals(1, summaries.size)
        val summary = summaries[0]
        assertEquals(100000L, summary.totalPurchasesPaise)
        assertEquals(120000L, summary.totalPaymentsPaise)
        assertEquals(0L, summary.outstandingBalancePaise)
        assertEquals(20000L, summary.unallocatedCreditsPaise)
    }

    @Test
    fun `test weighted average cost calculation and inventory valuation`() {
        val item = InventoryItem(inventoryItemId = "I1", name = "Milk", currentStockBaseUnits = 5000L, conversionFactor = 1000L)
        val purchases = listOf(
            Purchase(
                purchaseId = "P1",
                status = "POSTED",
                items = listOf(
                    PurchaseLine(inventoryItemId = "I1", baseQuantity = 10000L, totalPaise = 50000L)
                )
            ),
            Purchase(
                purchaseId = "P2",
                status = "POSTED",
                items = listOf(
                    PurchaseLine(inventoryItemId = "I1", baseQuantity = 10000L, totalPaise = 70000L)
                )
            )
        )

        val valuations = BusinessReportCalculator.calculateInventoryValuation(listOf(item), purchases)

        assertEquals(1, valuations.size)
        val valResult = valuations[0]
        assertEquals(6L, valResult.weightedAvgCostPaise)
        assertEquals(30000L, valResult.valuationPaise)
        assertEquals(false, valResult.isEstimatedCost)
    }

    @Test
    fun `test missing cost data fallback and estimation`() {
        val item = InventoryItem(inventoryItemId = "I2", name = "Sugar", currentStockBaseUnits = 2000L, defaultPurchaseRatePaise = 4000L, conversionFactor = 1000L)
        val purchases = emptyList<Purchase>()

        val valuations = BusinessReportCalculator.calculateInventoryValuation(listOf(item), purchases)

        assertEquals(1, valuations.size)
        val valResult = valuations[0]
        assertEquals(4L, valResult.weightedAvgCostPaise)
        assertEquals(true, valResult.isEstimatedCost)
    }

    @Test
    fun `test sale consumption aggregation and sale reversal treatment`() {
        val todayDate = LocalDate.now(istZone)
        val zdt = ZonedDateTime.of(todayDate, java.time.LocalTime.of(12, 0), istZone)
        val ts = Timestamp(zdt.toEpochSecond(), 0)

        val movementSale = StockMovement(
            movementId = "M1",
            inventoryItemId = "I1",
            movementType = "SALE_OUT",
            quantityBaseUnits = 500L,
            createdAt = ts
        )

        val movementReversal = StockMovement(
            movementId = "M2",
            inventoryItemId = "I1",
            movementType = "SALE_REVERSAL_IN",
            quantityBaseUnits = 100L,
            createdAt = ts
        )

        val valuationMap = mapOf("I1" to 2L)

        val consumptionSummary = BusinessReportCalculator.calculateConsumptionReport(
            listOf(movementSale, movementReversal), "TODAY", null, null, valuationMap
        )

        val stat = consumptionSummary.totalConsumptionByItem["I1"]
        assertEquals(400L, stat?.consumedBaseUnits)
        assertEquals(800L, stat?.estimatedCostPaise)
    }

    @Test
    fun `test business summary dashboard calculations and limitations`() {
        val todayDate = LocalDate.now(istZone)
        val zdt = ZonedDateTime.of(todayDate, java.time.LocalTime.of(12, 0), istZone)
        val ts = Timestamp(zdt.toEpochSecond(), 0)

        val order = PosOrder(
            id = "O1",
            status = "PAID",
            paymentMode = "CASH",
            totalPaise = 10000L,
            cgstPaise = 250L,
            sgstPaise = 250L,
            createdAt = ts
        )

        val purchase = Purchase(
            purchaseId = "P1",
            status = "POSTED",
            totalPaise = 4000L,
            paidAmountPaise = 4000L,
            outstandingAmountPaise = 0L,
            purchaseDate = todayStr
        )

        val movement = StockMovement(
            movementId = "M1",
            inventoryItemId = "I1",
            movementType = "SALE_OUT",
            quantityBaseUnits = 200L,
            createdAt = ts
        )

        val item = InventoryItem(
            inventoryItemId = "I1",
            name = "Tea Leaves",
            currentStockBaseUnits = 800L,
            defaultPurchaseRatePaise = 1000L,
            conversionFactor = 100L
        )

        val dashboard = BusinessReportCalculator.calculateBusinessSummary(
            listOf(order), listOf(purchase), emptyList(), listOf(movement), listOf(item), "TODAY", null, null
        )

        assertEquals(10000L, dashboard.grossSalesPaise)
        assertEquals(1, dashboard.completedOrdersCount)
        assertEquals(10000L, dashboard.cashSalesPaise)
        assertEquals(4000L, dashboard.purchaseTotalsPaise)
        assertEquals(500L, dashboard.estimatedTaxPaise)
    }
}
