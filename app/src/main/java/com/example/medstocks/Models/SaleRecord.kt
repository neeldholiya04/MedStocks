package com.example.medstocks.Models

/**
 * A completed sale, stored under the "Sales" node. Written by cart checkout and by
 * the quick-sell dialog; read back by the sales history screen.
 *
 * Plain vars with a no-arg constructor because Firebase deserialises into it.
 */
class SaleRecord {
    var id: String = ""
    var patientName: String = ""
    var note: String = ""
    var timestamp: Long = 0L
    var itemCount: Int = 0
    var totalQuantity: Long = 0L
    var subtotal: Double = 0.0
    var discount: Double = 0.0
    var total: Double = 0.0

    /** [SOURCE_CART] or [SOURCE_QUICK_SELL]. */
    var source: String = SOURCE_CART

    var items: MutableList<SaleLineItem> = mutableListOf()

    constructor()

    constructor(
        id: String,
        patientName: String,
        note: String,
        timestamp: Long,
        subtotal: Double,
        discount: Double,
        total: Double,
        source: String,
        items: MutableList<SaleLineItem>
    ) {
        this.id = id
        this.patientName = patientName
        this.note = note
        this.timestamp = timestamp
        this.subtotal = subtotal
        this.discount = discount
        this.total = total
        this.source = source
        this.items = items
        this.itemCount = items.size
        this.totalQuantity = items.sumOf { it.quantity }
    }

    companion object {
        const val SOURCE_CART = "CART"
        const val SOURCE_QUICK_SELL = "QUICK_SELL"
    }
}
