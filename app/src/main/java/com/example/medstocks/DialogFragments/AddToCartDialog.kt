package com.example.medstocks.DialogFragments

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.medstocks.Models.CartItem
import com.example.medstocks.R
import com.example.medstocks.Utils.CartManager

class AddToCartDialog : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_add_to_cart_dialog, container, false)
        val dialog = getDialog()
        if (dialog != null) {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        val bundle = arguments
        val medicineId = bundle?.getString("medicineId") ?: ""
        val medicineName = bundle?.getString("medicineName") ?: ""
        val companyName = bundle?.getString("companyName") ?: ""
        val expiryDate = bundle?.getString("expiryDate") ?: ""
        val availableQuantity = bundle?.getLong("availableQuantity") ?: 0L
        val pricePerUnit = bundle?.getDouble("pricePerUnit") ?: 0.0

        // Setup UI
        val medicineNameView = view.findViewById<TextView>(R.id.cartMedicineNameView)
        val expiryDateView = view.findViewById<TextView>(R.id.cartExpiryDateView)
        val availableQuantityView = view.findViewById<TextView>(R.id.cartAvailableQuantityView)
        val quantityInput = view.findViewById<EditText>(R.id.cartQuantityInput)
        val addToCartButton = view.findViewById<Button>(R.id.addToCartButton)
        val cancelButton = view.findViewById<Button>(R.id.cancelCartButton)
        val priceView = view.findViewById<TextView?>(R.id.cartPriceView)

        medicineNameView.text = "$medicineName ($companyName)"
        expiryDateView.text = "Expiry: $expiryDate"
        availableQuantityView.text = "Available: $availableQuantity"
        priceView?.text = "Price: ₹${String.format("%.2f", pricePerUnit)}"

        addToCartButton.setOnClickListener {
            val quantityText = quantityInput.text.toString().trim()

            if (quantityText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter quantity", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val quantity = quantityText.toLong()

                if (quantity <= 0) {
                    Toast.makeText(requireContext(), "Quantity must be greater than 0", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (quantity > availableQuantity) {
                    Toast.makeText(requireContext(), "Not enough stock available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val cartItem = CartItem(
                    medicineId = medicineId,
                    medicineName = medicineName,
                    companyName = companyName,
                    expiryDate = expiryDate,
                    availableQuantity = availableQuantity,
                    quantityToSell = quantity,
                    pricePerUnit = pricePerUnit
                )

                val success = CartManager.addToCart(cartItem)
                if (success) {
                    Toast.makeText(requireContext(), "Added to cart", Toast.LENGTH_SHORT).show()
                    dismiss()
                } else {
                    Toast.makeText(requireContext(), "Could not add to cart (stock limit)", Toast.LENGTH_SHORT).show()
                }

            } catch (e: NumberFormatException) {
                Toast.makeText(requireContext(), "Please enter a valid quantity", Toast.LENGTH_SHORT).show()
            }
        }

        cancelButton.setOnClickListener {
            dismiss()
        }

        return view
    }

    override fun onStart() {
        super.onStart()

        val dialog: Dialog? = dialog

        if (dialog != null) {
            val window = dialog.window
            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                window.setGravity(Gravity.CENTER)

                val params = window.attributes
                params.width = WindowManager.LayoutParams.MATCH_PARENT
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                params.horizontalMargin = 0f
                params.verticalMargin = 0f

                window.setWindowAnimations(R.style.DialogAnimation)
            }
        }
    }
}