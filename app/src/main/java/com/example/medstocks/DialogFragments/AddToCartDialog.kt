package com.example.medstocks.DialogFragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.example.medstocks.Models.CartItem
import com.example.medstocks.R
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.Money
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class AddToCartDialog : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_add_to_cart_dialog, container, false)

        val args = arguments
        val medicineId = args?.getString("medicineId").orEmpty()
        val medicineName = args?.getString("medicineName").orEmpty()
        val companyName = args?.getString("companyName").orEmpty()
        val expiryDate = args?.getString("expiryDate").orEmpty()
        val availableQuantity = args?.getLong("availableQuantity") ?: 0L
        val pricePerUnit = args?.getDouble("pricePerUnit") ?: 0.0

        view.findViewById<TextView>(R.id.cartMedicineNameView).text =
            if (companyName.isBlank()) medicineName else "$medicineName ($companyName)"
        view.findViewById<TextView>(R.id.cartExpiryDateView).text =
            "Expiry ${DateUtils.normalizeForDisplay(expiryDate)}"
        view.findViewById<TextView>(R.id.cartAvailableQuantityView).text =
            "$availableQuantity in stock"
        view.findViewById<TextView>(R.id.cartPriceView).text =
            "${Money.format(pricePerUnit)} / unit"

        val lineTotalView = view.findViewById<TextView>(R.id.cartLineTotalView)
        val quantityLayout = view.findViewById<TextInputLayout>(R.id.cartQuantityLayout)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.cartQuantityInput)

        lineTotalView.text = Money.format(0.0)
        quantityInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                quantityLayout.error = null
                val quantity = s?.toString()?.trim()?.toLongOrNull() ?: 0L
                lineTotalView.text = Money.format(quantity * pricePerUnit)
            }
        })

        view.findViewById<MaterialButton>(R.id.addToCartButton).setOnClickListener {
            val quantity = quantityInput.text?.toString()?.trim()?.toLongOrNull() ?: 0L

            if (quantity <= 0L) {
                quantityLayout.error = getString(R.string.error_quantity_required)
                return@setOnClickListener
            }
            if (quantity > availableQuantity) {
                quantityLayout.error = getString(R.string.error_stock_limit, availableQuantity)
                return@setOnClickListener
            }

            val added = CartManager.addToCart(
                CartItem(
                    medicineId = medicineId,
                    medicineName = medicineName,
                    companyName = companyName,
                    expiryDate = expiryDate,
                    availableQuantity = availableQuantity,
                    quantityToSell = quantity,
                    pricePerUnit = pricePerUnit
                )
            )

            if (added) {
                Toast.makeText(requireContext(), R.string.added_to_cart, Toast.LENGTH_SHORT).show()
                dismiss()
            } else {
                // The batch is already in the cart and the combined quantity overshoots stock.
                quantityLayout.error = getString(R.string.error_stock_limit, availableQuantity)
            }
        }

        view.findViewById<MaterialButton>(R.id.cancelCartButton).setOnClickListener { dismiss() }

        return view
    }
}
