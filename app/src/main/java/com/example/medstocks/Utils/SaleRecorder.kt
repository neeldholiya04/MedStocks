package com.example.medstocks.Utils

import com.example.medstocks.FirebaseOperations.AddSaleToDB
import com.example.medstocks.Models.CartItem
import com.example.medstocks.Models.SaleLineItem
import com.example.medstocks.Models.SaleRecord

/**
 * Builds and stores the history entry for a sale. Both the cart checkout and the
 * single-batch quick sell funnel through here so every sale is recorded the same
 * way, against the patient it was dispensed to.
 */
object SaleRecorder {

    fun recordCartSale(patientName: String, note: String, items: List<CartItem>): SaleRecord {
        val lines = items.map { item ->
            SaleLineItem(
                medicineId = item.medicineId,
                medicineName = item.medicineName,
                companyName = item.companyName,
                expiryDate = item.expiryDate,
                quantity = item.quantityToSell,
                pricePerUnit = item.pricePerUnit
            )
        }
        return store(patientName, note, lines, SaleRecord.SOURCE_CART)
    }

    fun recordQuickSale(
        patientName: String,
        note: String,
        medicineId: String,
        medicineName: String,
        companyName: String,
        expiryDate: String,
        quantity: Long,
        pricePerUnit: Double
    ): SaleRecord {
        val line = SaleLineItem(
            medicineId = medicineId,
            medicineName = medicineName,
            companyName = companyName,
            expiryDate = expiryDate,
            quantity = quantity,
            pricePerUnit = pricePerUnit
        )
        return store(patientName, note, listOf(line), SaleRecord.SOURCE_QUICK_SELL)
    }

    private fun store(
        patientName: String,
        note: String,
        lines: List<SaleLineItem>,
        source: String
    ): SaleRecord {
        val subtotal = lines.sumOf { it.lineTotal }
        val discount = Money.discountOn(subtotal)
        val sale = SaleRecord(
            id = generateSaleId(),
            patientName = patientName.trim(),
            note = note.trim(),
            timestamp = System.currentTimeMillis(),
            subtotal = subtotal,
            discount = discount,
            total = subtotal - discount,
            source = source,
            items = lines.toMutableList()
        )
        AddSaleToDB().addSaleToDB(sale)
        return sale
    }

    private fun generateSaleId(): String = "${(1000..9999).random()}_${System.currentTimeMillis()}"
}
