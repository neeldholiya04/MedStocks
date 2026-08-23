package com.example.medstocks.Models

/**
 * One medicine batch as it was sold. The name, price and expiry are copied rather
 * than referenced so a historical receipt keeps reading correctly even after the
 * batch is edited or deleted from the inventory.
 */
class SaleLineItem {
    var medicineId: String = ""
    var medicineName: String = ""
    var companyName: String = ""
    var expiryDate: String = ""
    var quantity: Long = 0
    var pricePerUnit: Double = 0.0
    var lineTotal: Double = 0.0

    constructor()

    constructor(
        medicineId: String,
        medicineName: String,
        companyName: String,
        expiryDate: String,
        quantity: Long,
        pricePerUnit: Double
    ) {
        this.medicineId = medicineId
        this.medicineName = medicineName
        this.companyName = companyName
        this.expiryDate = expiryDate
        this.quantity = quantity
        this.pricePerUnit = pricePerUnit
        this.lineTotal = quantity * pricePerUnit
    }
}
