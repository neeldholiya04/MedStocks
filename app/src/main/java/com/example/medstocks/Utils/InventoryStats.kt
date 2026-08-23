package com.example.medstocks.Utils

import com.example.medstocks.Models.Medicine

/** Headline numbers shown in the inventory header strip. */
data class InventoryStats(
    val distinctMedicines: Int,
    val batches: Int,
    val units: Long,
    val expiringSoon: Int,
    val expired: Int,
    val stockValue: Double
) {
    companion object {
        val EMPTY = InventoryStats(0, 0, 0L, 0, 0, 0.0)

        fun from(medicines: List<Medicine>): InventoryStats {
            if (medicines.isEmpty()) return EMPTY
            val statuses = medicines.map { DateUtils.statusOf(it.expiryDate) }
            return InventoryStats(
                distinctMedicines = medicines.map { InventorySorter.groupKey(it) }.toSet().size,
                batches = medicines.size,
                units = medicines.sumOf { it.quantity },
                // Approaching expiry only. Already-expired batches are counted
                // separately so the "Expiring" tile matches what tapping it shows.
                expiringSoon = statuses.count {
                    it == DateUtils.ExpiryStatus.CRITICAL || it == DateUtils.ExpiryStatus.SOON
                },
                expired = statuses.count { it == DateUtils.ExpiryStatus.EXPIRED },
                stockValue = medicines.sumOf { it.quantity * it.pricePerUnit }
            )
        }
    }
}
