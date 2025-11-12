package com.example.medstocks.Models

data class GroupedMedicine(
    val name: String,
    val companyName: String,
    val medicines: ArrayList<Medicine>,
    var isExpanded: Boolean = false
) {
    val totalQuantity: Long
        get() = medicines.sumOf { it.quantity }
}