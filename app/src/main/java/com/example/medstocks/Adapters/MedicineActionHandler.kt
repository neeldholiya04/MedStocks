package com.example.medstocks.Adapters

import com.example.medstocks.Models.Medicine

/**
 * Actions a single batch supports. The host activity implements this so the card
 * adapter, the table adapter and the row action sheet all share one code path
 * instead of each casting their context back to MainActivity.
 */
interface MedicineActionHandler {
    fun onAddToCart(medicine: Medicine)
    fun onSell(medicine: Medicine)
    fun onPurchase(medicine: Medicine)
    fun onEdit(medicine: Medicine)
    fun onDelete(medicine: Medicine)

    /** Opens the sheet holding the less-used actions (edit, delete). */
    fun onShowActions(medicine: Medicine)
}
