package com.example.medstocks.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Models.CartItem
import com.example.medstocks.R
import com.example.medstocks.Utils.CartManager
import com.google.android.material.button.MaterialButton

class CartAdapter(
    private val context: Context,
    private var cartItems: List<CartItem>
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val medicineNameView: TextView = itemView.findViewById(R.id.cartItemMedicineName)
        val expiryDateView: TextView = itemView.findViewById(R.id.cartItemExpiryDate)
        val availableQuantityView: TextView = itemView.findViewById(R.id.cartItemAvailableQuantity)
        val pricePerUnitView: TextView = itemView.findViewById(R.id.cartItemPricePerUnit)
        val lineTotalView: TextView = itemView.findViewById(R.id.cartItemLineTotal)
        val quantityInput: EditText = itemView.findViewById(R.id.cartItemQuantityInput)
        val updateButton: Button = itemView.findViewById(R.id.cartItemUpdateButton)
        val removeButton: MaterialButton = itemView.findViewById(R.id.cartItemRemoveButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_cart, parent, false)
        return CartViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]

        holder.medicineNameView.text = "${cartItem.medicineName} (${cartItem.companyName})"
        holder.expiryDateView.text = "Expiry: ${cartItem.expiryDate}"
        holder.availableQuantityView.text = "Available: ${cartItem.availableQuantity}"
        holder.quantityInput.setText(cartItem.quantityToSell.toString())
        holder.pricePerUnitView.text = "Price: ₹${String.format("%.2f", cartItem.pricePerUnit)}"
        holder.lineTotalView.text = "Total: ₹${String.format("%.2f", cartItem.totalPrice)}"

        holder.updateButton.setOnClickListener {
            val newQuantityText = holder.quantityInput.text.toString().trim()

            if (newQuantityText.isEmpty()) {
                Toast.makeText(context, "Please enter quantity", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val newQuantity = newQuantityText.toLong()

                if (newQuantity <= 0) {
                    Toast.makeText(context, "Quantity must be greater than 0", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val success = CartManager.updateQuantity(cartItem.medicineId, newQuantity)
                if (success) {
                    Toast.makeText(context, "Quantity updated", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid quantity or exceeds available stock", Toast.LENGTH_SHORT).show()
                    holder.quantityInput.setText(cartItem.quantityToSell.toString())
                }

            } catch (e: NumberFormatException) {
                Toast.makeText(context, "Please enter a valid quantity", Toast.LENGTH_SHORT).show()
            }
        }

        holder.removeButton.setOnClickListener {
            CartManager.removeFromCart(cartItem.medicineId)
            Toast.makeText(context, "Removed from cart", Toast.LENGTH_SHORT).show()
        }
    }

    override fun getItemCount(): Int = cartItems.size

    fun updateCart(newItems: List<CartItem>) {
        cartItems = newItems
        notifyDataSetChanged()
    }
}