package com.example.medstocks.Utils

import com.example.medstocks.Models.CartItem

object CartManager {
    private val cartItems = mutableListOf<CartItem>()
    private val listeners = mutableListOf<CartUpdateListener>()

    interface CartUpdateListener {
        fun onCartUpdated()
    }

    fun addListener(listener: CartUpdateListener) {
        listeners.add(listener)
    }

    fun removeListener(listener: CartUpdateListener) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it.onCartUpdated() }
    }

    fun addToCart(item: CartItem): Boolean {
        // Check if item already exists in cart
        val existingItem = cartItems.find { it.medicineId == item.medicineId }

        return if (existingItem != null) {
            // Update quantity if it doesn't exceed available quantity
            val newQuantity = existingItem.quantityToSell + item.quantityToSell
            if (newQuantity <= existingItem.availableQuantity) {
                existingItem.quantityToSell = newQuantity
                notifyListeners()
                true
            } else {
                false // Not enough stock
            }
        } else {
            // Add new item
            if (item.quantityToSell <= item.availableQuantity) {
                cartItems.add(item)
                notifyListeners()
                true
            } else {
                false // Not enough stock
            }
        }
    }

    fun removeFromCart(medicineId: String) {
        cartItems.removeAll { it.medicineId == medicineId }
        notifyListeners()
    }

    fun updateQuantity(medicineId: String, newQuantity: Long): Boolean {
        val item = cartItems.find { it.medicineId == medicineId }
        return if (item != null && newQuantity <= item.availableQuantity && newQuantity > 0) {
            item.quantityToSell = newQuantity
            notifyListeners()
            true
        } else {
            false
        }
    }

    fun getCartItems(): List<CartItem> = cartItems.toList()

    fun getCartItemCount(): Int = cartItems.size

    fun getTotalCartQuantity(): Long = cartItems.sumOf { it.quantityToSell }

    fun getTotalPrice(): Double = cartItems.sumOf { it.totalPrice }

    fun clearCart() {
        cartItems.clear()
        notifyListeners()
    }

    fun isInCart(medicineId: String): Boolean {
        return cartItems.any { it.medicineId == medicineId }
    }
}