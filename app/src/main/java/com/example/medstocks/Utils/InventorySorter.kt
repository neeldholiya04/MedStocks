package com.example.medstocks.Utils

import com.example.medstocks.Models.GroupedMedicine
import com.example.medstocks.Models.Medicine
import java.util.Locale

/**
 * Single source of truth for how the inventory is filtered, grouped and ordered.
 * Both the card view and the table view read from here so they can never disagree.
 */
object InventorySorter {

    /** Case/whitespace-insensitive key deciding which batches belong to the same card. */
    fun groupKey(medicine: Medicine): String =
        normalize(medicine.name) + "|" + normalize(medicine.companyName)

    fun normalize(value: String?): String =
        value?.trim()?.lowercase(Locale.getDefault())?.replace(Regex("\\s+"), " ").orEmpty()

    fun filter(medicines: List<Medicine>, query: String?): List<Medicine> {
        val needle = query?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        if (needle.isEmpty()) return medicines
        return medicines.filter { medicine ->
            medicine.name.lowercase(Locale.getDefault()).contains(needle) ||
                medicine.companyName.lowercase(Locale.getDefault()).contains(needle)
        }
    }

    /** Flat batch list for the table view, ordered by [sort]. */
    fun sortBatches(medicines: List<Medicine>, sort: SortOption): List<Medicine> {
        val byName = compareBy(String.CASE_INSENSITIVE_ORDER) { m: Medicine -> m.name }
        return when (sort) {
            SortOption.NAME_ASC ->
                medicines.sortedWith(byName.thenBy { DateUtils.expiryKeyAscending(it.expiryDate) })
            SortOption.NAME_DESC ->
                medicines.sortedWith(byName.reversed().thenBy { DateUtils.expiryKeyAscending(it.expiryDate) })
            SortOption.EXPIRY_ASC ->
                medicines.sortedWith(compareBy<Medicine> { DateUtils.expiryKeyAscending(it.expiryDate) }.then(byName))
            SortOption.EXPIRY_DESC ->
                medicines.sortedWith(compareByDescending<Medicine> { DateUtils.expiryKeyDescending(it.expiryDate) }.then(byName))
            SortOption.QUANTITY_DESC ->
                medicines.sortedWith(compareByDescending<Medicine> { it.quantity }.then(byName))
            SortOption.QUANTITY_ASC ->
                medicines.sortedWith(compareBy<Medicine> { it.quantity }.then(byName))
        }
    }

    /**
     * Groups batches by medicine + company, orders the batches inside each group along
     * the same dimension as [sort], then orders the groups themselves.
     */
    fun group(medicines: List<Medicine>, sort: SortOption): ArrayList<GroupedMedicine> {
        val groups = medicines
            .groupBy { groupKey(it) }
            .values
            .filter { it.isNotEmpty() }
            .map { batches ->
                val ordered = sortBatchesWithinGroup(batches, sort)
                GroupedMedicine(
                    name = ordered.first().name,
                    companyName = ordered.first().companyName,
                    medicines = ArrayList(ordered)
                )
            }

        return ArrayList(sortGroups(groups, sort))
    }

    private fun sortBatchesWithinGroup(batches: List<Medicine>, sort: SortOption): List<Medicine> =
        when (sort) {
            SortOption.QUANTITY_DESC -> batches.sortedByDescending { it.quantity }
            SortOption.QUANTITY_ASC -> batches.sortedBy { it.quantity }
            SortOption.EXPIRY_DESC -> batches.sortedByDescending { DateUtils.expiryKeyDescending(it.expiryDate) }
            // Soonest-to-expire first is the useful default for every other order.
            else -> batches.sortedBy { DateUtils.expiryKeyAscending(it.expiryDate) }
        }

    private fun sortGroups(groups: List<GroupedMedicine>, sort: SortOption): List<GroupedMedicine> {
        val byName = compareBy(String.CASE_INSENSITIVE_ORDER) { g: GroupedMedicine -> g.name }
        return when (sort) {
            SortOption.NAME_ASC -> groups.sortedWith(byName)
            SortOption.NAME_DESC -> groups.sortedWith(byName.reversed())
            SortOption.EXPIRY_ASC ->
                groups.sortedWith(compareBy<GroupedMedicine> { it.earliestExpiryMillis }.then(byName))
            SortOption.EXPIRY_DESC ->
                groups.sortedWith(compareByDescending<GroupedMedicine> { it.latestExpiryMillis }.then(byName))
            SortOption.QUANTITY_DESC ->
                groups.sortedWith(compareByDescending<GroupedMedicine> { it.totalQuantity }.then(byName))
            SortOption.QUANTITY_ASC ->
                groups.sortedWith(compareBy<GroupedMedicine> { it.totalQuantity }.then(byName))
        }
    }
}
