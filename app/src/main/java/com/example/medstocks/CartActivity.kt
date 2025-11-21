package com.example.medstocks

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Adapters.CartAdapter
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.Utils.CartManager

class CartActivity : AppCompatActivity(), CartManager.CartUpdateListener {

    private lateinit var cartRecyclerView: RecyclerView
    private lateinit var cartAdapter: CartAdapter
    private lateinit var emptyCartView: LinearLayout
    private lateinit var cartItemCountView: TextView
    private lateinit var totalQuantityView: TextView
    private lateinit var totalPriceView: TextView
    private lateinit var checkoutButton: Button
    private lateinit var clearCartButton: Button

    // New views for price breakdown
    private lateinit var subtotalView: TextView
    private lateinit var discountView: TextView
    private lateinit var finalTotalView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        // Initialize views
        cartRecyclerView = findViewById(R.id.cartRecyclerView)
        // emptyCartView is a LinearLayout in the layout XML
        emptyCartView = findViewById(R.id.emptyCartView)
        cartItemCountView = findViewById(R.id.cartItemCountView)
        totalQuantityView = findViewById(R.id.totalQuantityView)
        totalPriceView = findViewById(R.id.totalPriceView)
        checkoutButton = findViewById(R.id.checkoutButton)
        clearCartButton = findViewById(R.id.clearCartButton)

        // Initialize new price breakdown views
        subtotalView = findViewById(R.id.subtotalView)
        discountView = findViewById(R.id.discountView)
        finalTotalView = findViewById(R.id.finalTotalView)

        // Setup RecyclerView
        cartRecyclerView.layoutManager = LinearLayoutManager(this)
        cartAdapter = CartAdapter(this, CartManager.getCartItems())
        cartRecyclerView.adapter = cartAdapter

        // Register as cart listener
        CartManager.addListener(this)

        // Update UI
        updateCartUI()

        // Setup buttons
        checkoutButton.setOnClickListener {
            showCheckoutConfirmation()
        }

        clearCartButton.setOnClickListener {
            showClearCartConfirmation()
        }

        // Toolbar back/navigation button
        val toolbar = findViewById<Toolbar>(R.id.toolbar_cart)
        toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(this)
    }

    override fun onCartUpdated() {
        runOnUiThread {
            updateCartUI()
        }
    }

    private fun updateCartUI() {
        val cartItems = CartManager.getCartItems()

        if (cartItems.isEmpty()) {
            emptyCartView.visibility = View.VISIBLE
            cartRecyclerView.visibility = View.GONE
            checkoutButton.isEnabled = false
            clearCartButton.isEnabled = false
        } else {
            emptyCartView.visibility = View.GONE
            cartRecyclerView.visibility = View.VISIBLE
            checkoutButton.isEnabled = true
            clearCartButton.isEnabled = true
        }

        cartItemCountView.text = "Items in Cart: ${CartManager.getCartItemCount()}"
        totalQuantityView.text = "Total Quantity: ${CartManager.getTotalCartQuantity()}"

        // Price breakdown calculations
        val subtotal = CartManager.getTotalPrice()
        val discount = subtotal * 0.10 // 10% discount
        val finalTotal = subtotal - discount

        // Update top summary and new breakdown views
        totalPriceView.text = "Total Price: ₹${String.format("%.2f", subtotal)}"
        subtotalView.text = "₹${String.format("%.2f", subtotal)}"
        // display discount as negative number with 2 decimals
        discountView.text = "- ₹${String.format("%.2f", discount)}"
        finalTotalView.text = "₹${String.format("%.2f", finalTotal)}"

        cartAdapter.updateCart(cartItems)
    }

    private fun showCheckoutConfirmation() {
        val cartItems = CartManager.getCartItems()
        val itemCount = cartItems.size
        val totalQuantity = CartManager.getTotalCartQuantity()
        // Calculate subtotal, discount and final total (10% discount)
        val subtotal = CartManager.getTotalPrice()
        val discount = subtotal * 0.10
        val finalTotal = subtotal - discount

        // Show final (discounted) price in confirmation
        AlertDialog.Builder(this)
            .setTitle("Confirm Checkout")
            .setMessage("Complete sale of $itemCount item(s) with total quantity of $totalQuantity for ₹${String.format("%.2f", finalTotal)}? (Subtotal: ₹${String.format("%.2f", subtotal)}, Discount: -₹${String.format("%.2f", discount)})")
            .setPositiveButton("Confirm") { _, _ ->
                processCheckout()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun processCheckout() {
        val cartItems = CartManager.getCartItems()

        // Update quantities in database
        for (item in cartItems) {
            val newQuantity = item.availableQuantity - item.quantityToSell
            UpdateMedicineQuantityInDB().updateMedicineQuantityInDB(item.medicineId, newQuantity)
        }

        // Clear cart
        CartManager.clearCart()

        Toast.makeText(this, "Sale completed successfully", Toast.LENGTH_LONG).show()
        finish()
    }

    private fun showClearCartConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Clear Cart")
            .setMessage("Are you sure you want to remove all items from cart?")
            .setPositiveButton("Clear") { _, _ ->
                CartManager.clearCart()
                Toast.makeText(this, "Cart cleared", Toast.LENGTH_SHORT). show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
