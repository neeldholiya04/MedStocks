package com.example.medstocks.Models

data class CartItem(
    val medicineId: String,
    val medicineName: String,
    val companyName: String,
    val expiryDate: String,
    val availableQuantity: Long,
    var quantityToSell: Long,
    val pricePerUnit: Double = 0.0
) {
    val totalPrice: Double
        get() = quantityToSell * pricePerUnit
}