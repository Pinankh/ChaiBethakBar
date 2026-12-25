package com.pinankh.chaibethakbar.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class CorporateCustomer(
    @DocumentId val customerId: String = "",
    val companyName: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val billingAddress: String = "",
    val deliveryAddress: String = "",
    val gstin: String = "",
    val creditLimitPaise: Long = 0L,
    val billingCycle: String = "MONTHLY", // MONTHLY
    val billingDay: Int = 1,
    val paymentDueDays: Int = 30,
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class CorporateScheduleItem(
    val menuItemId: String = "",
    val menuItemNameSnapshot: String = "",
    val scheduledQty: Int = 0,
    val unitPricePaise: Long = 0L
)

data class DeliverySlot(
    val slotId: String = "",
    val slotName: String = "", // e.g. "Morning", "Evening"
    val plannedTime: String = "", // e.g. "10:00"
    val items: List<CorporateScheduleItem> = emptyList()
)

data class CorporateSchedule(
    @DocumentId val scheduleId: String = "",
    val customerId: String = "",
    val scheduleName: String = "",
    val frequency: String = "WEEKLY", // DAILY, WEEKLY, CUSTOM
    val selectedWeekdays: List<String> = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"),
    val slots: List<DeliverySlot> = emptyList(), // Multiple delivery slots per day
    val deliveryTimeSlot: String = "08:00", // Legacy support
    val items: List<CorporateScheduleItem> = emptyList(), // Legacy support
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    val effectiveFromDate: String = "", // "yyyy-MM-dd"
    val effectiveToDate: String = "", // "yyyy-MM-dd"
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class CorporateDeliveryItem(
    val menuItemId: String = "",
    val menuItemNameSnapshot: String = "",
    val plannedQty: Int = 0,
    val deliveredQty: Int = 0,
    val unitPricePaise: Long = 0L, // Historical fixed rate at delivery time
    val taxType: String = "NONE", // NONE, GST, VAT
    val taxPercent: Int = 0,
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val vatPaise: Long = 0L,
    val totalPaise: Long = 0L
)

data class CorporateDelivery(
    @DocumentId val deliveryId: String = "",
    val customerId: String = "",
    val customerNameSnapshot: String = "",
    val scheduleId: String = "", // Optional link to schedule if generated from schedule
    val slotId: String = "",
    val slotNameSnapshot: String = "",
    val occurrenceId: String = "", // Unique occurrence identity (scheduleId + date + slotId or UUID)
    val deliveryDate: String = "", // "yyyy-MM-dd"
    val deliveryTimeSlot: String = "08:00", // Supports multiple deliveries per day
    val status: String = "DRAFT", // DRAFT, CONFIRMED, CANCELLED
    val items: List<CorporateDeliveryItem> = emptyList(),
    val subtotalPaise: Long = 0L,
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val vatPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val inventoryDeducted: Boolean = false, // Tracks if inventory consumption has been processed
    val creditLimitExceeded: Boolean = false,
    val notes: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val confirmedAt: Timestamp? = null
)

data class CorporateInvoiceLine(
    val deliveryId: String = "",
    val deliveryDate: String = "",
    val menuItemId: String = "",
    val menuItemNameSnapshot: String = "",
    val qty: Int = 0,
    val unitPricePaise: Long = 0L,
    val totalPaise: Long = 0L
)

data class CorporateInvoice(
    @DocumentId val invoiceId: String = "",
    val invoiceNo: String = "", // e.g. "CBB-CORP-2410-001"
    val customerId: String = "",
    val customerNameSnapshot: String = "",
    val billingMonth: String = "", // "2024-10" (Monthly billing)
    val startDate: String = "", // "2024-10-01"
    val endDate: String = "", // "2024-10-31"
    val deliveryIds: List<String> = emptyList(), // Confirmed deliveries included in this invoice
    val lines: List<CorporateInvoiceLine> = emptyList(),
    val subtotalPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val paidAmountPaise: Long = 0L,
    val paymentStatus: String = "UNPAID", // UNPAID, PARTIALLY_PAID, PAID
    val status: String = "FINALIZED", // FINALIZED, CANCELLED
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val finalizedAt: Timestamp? = null
)

data class CorporatePaymentAllocation(
    @DocumentId val allocationId: String = "",
    val paymentId: String = "",
    val customerId: String = "",
    val invoiceId: String = "",
    val invoiceNo: String = "",
    val allocatedPaise: Long = 0L,
    val allocationDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CorporatePayment(
    @DocumentId val paymentId: String = "",
    val customerId: String = "",
    val customerNameSnapshot: String = "",
    val amountPaise: Long = 0L,
    val paymentMode: String = "BANK_TRANSFER", // BANK_TRANSFER, CHEQUE, UPI, CASH
    val paymentDate: String = "", // "yyyy-MM-dd"
    val referenceNumber: String = "", // Txn reference / Cheque number
    val allocatedInvoiceIds: List<String> = emptyList(),
    val unallocatedCreditPaise: Long = 0L, // Payment exceeding invoice balance becomes customer credit
    val status: String = "ACTIVE", // ACTIVE, REVERSED
    val notes: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CorporateLedgerEntry(
    @DocumentId val entryId: String = "",
    val customerId: String = "",
    val entryDate: String = "", // "yyyy-MM-dd"
    val entryType: String = "DEBIT_DELIVERY", // DEBIT_DELIVERY, CREDIT_PAYMENT, DEBIT_ADJUSTMENT, CREDIT_ADJUSTMENT
    val referenceId: String = "", // deliveryId, invoiceId, paymentId, adjustmentId
    val referenceNumber: String = "",
    val debitPaise: Long = 0L, // Increases receivable (Delivery / Invoice)
    val creditPaise: Long = 0L, // Decreases receivable (Payment / Credit Note)
    val runningBalancePaise: Long = 0L, // Running outstanding balance after entry
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CorporateAdjustment(
    @DocumentId val adjustmentId: String = "",
    val customerId: String = "",
    val adjustmentType: String = "CREDIT_NOTE", // CREDIT_NOTE, DEBIT_NOTE, WRITE_OFF
    val amountPaise: Long = 0L,
    val reason: String = "",
    val referenceInvoiceId: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
