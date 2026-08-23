package com.example.medstocks.Utils

import com.example.medstocks.Models.Medicine

/** Which slice of the inventory the list is showing. */
enum class InventoryFilter { ALL, EXPIRING }

object InventoryFilters {

    /**
     * A batch with no units left is not stock, whether or not it has expired, so it
     * is hidden from both views and left out of every count. Expired batches that
     * still hold units stay visible, because someone has to deal with those.
     *
     * Note this means a medicine whose batches all reach zero disappears from the
     * inventory; restocking it goes through "Add New Medicine" rather than Purchase.
     */
    fun isEmptyBatch(medicine: Medicine): Boolean = medicine.quantity <= 0L

    fun stocked(medicines: List<Medicine>): List<Medicine> = medicines.filterNot(::isEmptyBatch)

    /** Approaching expiry but not past it - what the "Expiring" tile counts. */
    fun isNearExpiry(medicine: Medicine): Boolean =
        when (DateUtils.statusOf(medicine.expiryDate)) {
            DateUtils.ExpiryStatus.CRITICAL, DateUtils.ExpiryStatus.SOON -> true
            else -> false
        }

    fun apply(medicines: List<Medicine>, filter: InventoryFilter): List<Medicine> =
        when (filter) {
            InventoryFilter.ALL -> medicines
            InventoryFilter.EXPIRING -> medicines.filter(::isNearExpiry)
        }
}
