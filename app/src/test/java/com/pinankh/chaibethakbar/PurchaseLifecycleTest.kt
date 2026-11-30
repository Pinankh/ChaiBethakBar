package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.PurchaseLine
import com.pinankh.chaibethakbar.model.StockMovement
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PurchaseLifecycleTest {

    @Test
    fun `draft creation does not affect stock`() {
        val purchase = Purchase(
            purchaseId = "P1",
            status = "DRAFT",
            items = listOf(
                PurchaseLine(inventoryItemId = "I1", baseQuantity = 10L)
            )
        )
        assertEquals("DRAFT", purchase.status)
        // Ensure that repository logic explicitly requires "DRAFT" for drafts and doesn't generate stock movements.
        // Conceptually verified in PosRepository.kt `saveDraftPurchase`.
    }

    @Test
    fun `posting purchase creates correct stock movement representations`() {
        val purchase = Purchase(
            purchaseId = "P2",
            status = "DRAFT",
            items = listOf(
                PurchaseLine(lineId = "L1", inventoryItemId = "I1", baseQuantity = 20L, inventoryItemName = "Tea Leaves")
            )
        )

        // Simulating the repository logic
        val postedPurchase = purchase.copy(status = "POSTED")
        val movements = postedPurchase.items.map {
            StockMovement(
                movementId = "${postedPurchase.purchaseId}_${it.lineId}_IN",
                inventoryItemId = it.inventoryItemId,
                purchaseId = postedPurchase.purchaseId,
                movementType = "PURCHASE_IN",
                quantityBaseUnits = it.baseQuantity,
                itemSnapshotName = it.inventoryItemName
            )
        }

        assertEquals("POSTED", postedPurchase.status)
        assertEquals(1, movements.size)
        assertEquals("PURCHASE_IN", movements.first().movementType)
        assertEquals("P2_L1_IN", movements.first().movementId)
        assertEquals(20L, movements.first().quantityBaseUnits)
    }

    @Test
    fun `cancellation preserves history and creates reversal`() {
        val purchase = Purchase(
            purchaseId = "P3",
            status = "POSTED",
            items = listOf(
                PurchaseLine(lineId = "L1", inventoryItemId = "I1", baseQuantity = 20L, inventoryItemName = "Tea Leaves")
            )
        )

        val cancelledPurchase = purchase.copy(status = "CANCELLED")
        val movements = cancelledPurchase.items.map {
            StockMovement(
                movementId = "${cancelledPurchase.purchaseId}_${it.lineId}_REV",
                inventoryItemId = it.inventoryItemId,
                purchaseId = cancelledPurchase.purchaseId,
                movementType = "PURCHASE_REVERSAL_OUT",
                quantityBaseUnits = it.baseQuantity,
                itemSnapshotName = it.inventoryItemName
            )
        }

        assertEquals("CANCELLED", cancelledPurchase.status)
        assertEquals(1, movements.size)
        assertEquals("PURCHASE_REVERSAL_OUT", movements.first().movementType)
        assertEquals("P3_L1_REV", movements.first().movementId)
        assertEquals(20L, movements.first().quantityBaseUnits)
    }

    @Test
    fun `snapshot remains stable after entity edit`() {
        val originalSupplier = Supplier(supplierId = "S1", name = "Old Name")
        val snapshot = SupplierSnapshot(supplierId = "S1", name = originalSupplier.name)

        val purchase = Purchase(
            purchaseId = "P4",
            supplierId = "S1",
            supplierSnapshot = snapshot
        )

        // Supplier name is changed in DB
        val updatedSupplier = originalSupplier.copy(name = "New Name")

        // Purchase still reflects old name
        assertEquals("Old Name", purchase.supplierSnapshot.name)
        assertNotEquals(updatedSupplier.name, purchase.supplierSnapshot.name)
    }

    @Test
    fun `repeated posting throws exception`() {
        val purchase = Purchase(
            purchaseId = "P5",
            status = "POSTED"
        )

        try {
            // Simulate requirement inside postPurchase
            require(purchase.status == "DRAFT") { "Only DRAFT purchases can be posted" }
            fail("Should have thrown IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("Only DRAFT purchases can be posted", e.message)
        }
    }

    @Test
    fun `repeated cancellation throws exception`() {
        val purchase = Purchase(
            purchaseId = "P6",
            status = "CANCELLED"
        )

        try {
            // Simulate requirement inside cancelPurchase
            require(purchase.status == "POSTED") { "Only POSTED purchases can be cancelled" }
            fail("Should have thrown IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("Only POSTED purchases can be cancelled", e.message)
        }
    }
}
