package com.example.medstocks.Utils

import com.example.medstocks.R

/**
 * The sort orders offered on the inventory screen. EXPIRY_ASC/EXPIRY_DESC reorder the
 * medicine groups themselves; previously only the batches inside a group moved, which
 * made "sort by expiry" look like it did nothing.
 */
enum class SortOption(val labelRes: Int, val shortLabelRes: Int) {
    NAME_ASC(R.string.sort_name_asc, R.string.sort_short_name),
    NAME_DESC(R.string.sort_name_desc, R.string.sort_short_name),
    EXPIRY_ASC(R.string.sort_expiry_asc, R.string.sort_short_expiry),
    EXPIRY_DESC(R.string.sort_expiry_desc, R.string.sort_short_expiry),
    QUANTITY_DESC(R.string.sort_quantity_desc, R.string.sort_short_quantity),
    QUANTITY_ASC(R.string.sort_quantity_asc, R.string.sort_short_quantity);

    companion object {
        val DEFAULT = NAME_ASC

        fun fromNameOrDefault(name: String?): SortOption =
            values().firstOrNull { it.name == name } ?: DEFAULT
    }
}
