package com.example.medstocks

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Adapters.CartAdapter
import com.example.medstocks.DialogFragments.CheckoutSheet
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.Money
import com.example.medstocks.Utils.SaleRecorder
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class CartActivity : AppCompatActivity(), CartManager.CartUpdateListener {

    private lateinit var cartRecyclerView: RecyclerView
    private lateinit var cartAdapter: CartAdapter
    private lateinit var emptyCartView: View
    private lateinit var cartItemCountView: TextView
    private lateinit var totalQuantityView: TextView
    private lateinit var checkoutButton: MaterialButton
    private lateinit var clearCartButton: MaterialButton

    private lateinit var subtotalView: TextView
    private lateinit var discountView: TextView
    private lateinit var finalTotalView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cartRoot)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        cartRecyclerView = findViewById(R.id.cartRecyclerView)
        emptyCartView = findViewById(R.id.emptyCartView)
        cartItemCountView = findViewById(R.id.cartItemCountView)
        totalQuantityView = findViewById(R.id.totalQuantityView)
        checkoutButton = findViewById(R.id.checkoutButton)
        clearCartButton = findViewById(R.id.clearCartButton)
        subtotalView = findViewById(R.id.subtotalView)
        discountView = findViewById(R.id.discountView)
        finalTotalView = findViewById(R.id.finalTotalView)

        cartRecyclerView.layoutManager = LinearLayoutManager(this)
        cartAdapter = CartAdapter(this, CartManager.getCartItems())
        cartRecyclerView.adapter = cartAdapter

        CartManager.addListener(this)
        updateCartUI()

        checkoutButton.setOnClickListener { showCheckoutSheet() }
        clearCartButton.setOnClickListener { showClearCartConfirmation() }
        findViewById<ImageView>(R.id.cartBackButton).setOnClickListener { finish() }
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(this)
    }

    override fun onCartUpdated() {
        runOnUiThread { updateCartUI() }
    }

    private fun updateCartUI() {
        val cartItems = CartManager.getCartItems()
        val hasItems = cartItems.isNotEmpty()

        emptyCartView.visibility = if (hasItems) View.GONE else View.VISIBLE
        cartRecyclerView.visibility = if (hasItems) View.VISIBLE else View.GONE
        checkoutButton.isEnabled = hasItems
        clearCartButton.isEnabled = hasItems

        val itemCount = CartManager.getCartItemCount()
        cartItemCountView.text =
            if (itemCount == 1) "1 medicine" else "$itemCount medicines"
        totalQuantityView.text = "${CartManager.getTotalCartQuantity()} units"

        val subtotal = CartManager.getTotalPrice()
        val discount = Money.discountOn(subtotal)
        subtotalView.text = Money.format(subtotal)
        discountView.text = Money.formatDeduction(discount)
        finalTotalView.text = Money.format(subtotal - discount)

        cartAdapter.updateCart(cartItems)
    }

    /** Collects the patient name before any stock is deducted. */
    private fun showCheckoutSheet() {
        if (CartManager.getCartItems().isEmpty()) return
        val sheet = CheckoutSheet()
        sheet.onConfirmed = { patientName, note -> processCheckout(patientName, note) }
        sheet.show(supportFragmentManager, "CheckoutSheet")
    }

    private fun processCheckout(patientName: String, note: String) {
        val cartItems = CartManager.getCartItems()
        if (cartItems.isEmpty()) return

        for (item in cartItems) {
            val newQuantity = item.availableQuantity - item.quantityToSell
            UpdateMedicineQuantityInDB().updateMedicineQuantityInDB(item.medicineId, newQuantity)
        }

        SaleRecorder.recordCartSale(patientName, note, cartItems)
        CartManager.clearCart()

        Toast.makeText(
            this,
            getString(R.string.sold_to, patientName),
            Toast.LENGTH_LONG
        ).show()
        finish()
    }

    private fun showClearCartConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.clear_cart)
            .setMessage("Remove all items from the cart?")
            .setPositiveButton(R.string.clear_cart) { _, _ ->
                CartManager.clearCart()
                Toast.makeText(this, "Cart cleared", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
