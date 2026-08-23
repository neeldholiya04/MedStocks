package com.example.medstocks.Models

import com.example.medstocks.Utils.DateUtils

data class GroupedMedicine(
    val name: String,
    val companyName: String,
    val medicines: ArrayList<Medicine>,
    var isExpanded: Boolean = false
) {
    val totalQuantity: Long
        get() = medicines.sumOf { it.quantity }

    val batchCount: Int
        get() = medicines.size

    val stockValue: Double
        get() = medicines.sumOf { it.quantity * it.pricePerUnit }

    /** Sort key for "soonest expiry first" across the whole group. */
    val earliestExpiryMillis: Long
        get() = medicines.minOfOrNull { DateUtils.expiryKeyAscending(it.expiryDate) } ?: Long.MAX_VALUE

    /** Sort key for "latest expiry first" across the whole group. */
    val latestExpiryMillis: Long
        get() = medicines.maxOfOrNull { DateUtils.expiryKeyDescending(it.expiryDate) } ?: Long.MIN_VALUE

    /** The most urgent state among the batches, used for the card's status pill. */
    val worstExpiryStatus: DateUtils.ExpiryStatus
        get() = medicines
            .map { DateUtils.statusOf(it.expiryDate) }
            .minByOrNull { it.ordinal }
            ?: DateUtils.ExpiryStatus.UNKNOWN
}
