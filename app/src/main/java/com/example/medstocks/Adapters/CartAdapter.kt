package com.example.medstocks.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Models.CartItem
import com.example.medstocks.R
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.Money
import com.google.android.material.button.MaterialButton

class CartAdapter(
    private val context: Context,
    private var cartItems: List<CartItem>
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    /**
     * True while a quantity field has focus. Rebinding then would pull the cursor
     * out from under the user, so [updateCart] swaps the data silently instead.
     */
    private var isEditingQuantity = false

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val medicineNameView: TextView = itemView.findViewById(R.id.cartItemMedicineName)
        val expiryDateView: TextView = itemView.findViewById(R.id.cartItemExpiryDate)
        val availableQuantityView: TextView = itemView.findViewById(R.id.cartItemAvailableQuantity)
        val pricePerUnitView: TextView = itemView.findViewById(R.id.cartItemPricePerUnit)
        val lineTotalView: TextView = itemView.findViewById(R.id.cartItemLineTotal)
        val quantityInput: EditText = itemView.findViewById(R.id.cartItemQuantityInput)
        val decreaseButton: MaterialButton = itemView.findViewById(R.id.cartItemDecreaseButton)
        val increaseButton: MaterialButton = itemView.findViewById(R.id.cartItemIncreaseButton)
        val removeButton: MaterialButton = itemView.findViewById(R.id.cartItemRemoveButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_cart, parent, false)
        return CartViewHolder(itemView)
    }

    override fun getItemCount(): Int = cartItems.size

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]

        holder.medicineNameView.text = if (cartItem.companyName.isBlank()) {
            cartItem.medicineName
        } else {
            "${cartItem.medicineName} (${cartItem.companyName})"
        }
        holder.expiryDateView.text = "Expiry ${DateUtils.normalizeForDisplay(cartItem.expiryDate)}"
        holder.availableQuantityView.text = "${cartItem.availableQuantity} in stock"
        holder.pricePerUnitView.text = "${Money.format(cartItem.pricePerUnit)} / unit"
        holder.lineTotalView.text = Money.format(cartItem.totalPrice)
        holder.quantityInput.setText(cartItem.quantityToSell.toString())

        holder.decreaseButton.setOnClickListener {
            applyQuantity(holder, cartItem, cartItem.quantityToSell - 1)
        }
        holder.increaseButton.setOnClickListener {
            applyQuantity(holder, cartItem, cartItem.quantityToSell + 1)
        }

        holder.quantityInput.setOnFocusChangeListener { _, hasFocus ->
            isEditingQuantity = hasFocus
            if (!hasFocus) commitTypedQuantity(holder, cartItem)
        }
        holder.quantityInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                commitTypedQuantity(holder, cartItem)
                holder.quantityInput.clearFocus()
                true
            } else {
                false
            }
        }

        holder.removeButton.setOnClickListener {
            CartManager.removeFromCart(cartItem.medicineId)
            Toast.makeText(context, "Removed from cart", Toast.LENGTH_SHORT).show()
        }
    }

    fun updateCart(newItems: List<CartItem>) {
        cartItems = newItems
        if (isEditingQuantity) return
        notifyDataSetChanged()
    }

    private fun commitTypedQuantity(holder: CartViewHolder, cartItem: CartItem) {
        val typed = holder.quantityInput.text.toString().trim()
        val quantity = typed.toLongOrNull()
        if (quantity == null) {
            holder.quantityInput.setText(cartItem.quantityToSell.toString())
            return
        }
        applyQuantity(holder, cartItem, quantity)
    }

    private fun applyQuantity(holder: CartViewHolder, cartItem: CartItem, quantity: Long) {
        when {
            quantity <= 0 ->
                Toast.makeText(context, "Quantity must be at least 1", Toast.LENGTH_SHORT).show()

            quantity > cartItem.availableQuantity ->
                Toast.makeText(
                    context,
                    "Only ${cartItem.availableQuantity} in stock",
                    Toast.LENGTH_SHORT
                ).show()

            else -> {
                CartManager.updateQuantity(cartItem.medicineId, quantity)
                holder.lineTotalView.text = Money.format(quantity * cartItem.pricePerUnit)
            }
        }
        holder.quantityInput.setText(cartItem.quantityToSell.toString())
    }
}
