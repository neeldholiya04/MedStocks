package com.example.medstocks.Utils

import com.example.medstocks.Models.Medicine

/** Which slice of the inventory the list is showing. */
enum class InventoryFilter { ALL, EXPIRING }

object InventoryFilters {

    /**
     * An expired batch that has nothing left in it is finished business: it can no
     * longer be sold and there is nothing to write off, so it is hidden from the
     * list and left out of every count. Expired batches that still hold stock stay
     * visible, because someone has to deal with them.
     */
    fun isRetired(medicine: Medicine): Boolean =
        medicine.quantity <= 0L &&
            DateUtils.statusOf(medicine.expiryDate) == DateUtils.ExpiryStatus.EXPIRED

    fun stocked(medicines: List<Medicine>): List<Medicine> = medicines.filterNot(::isRetired)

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
