package com.example.medstocks.DialogFragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.medstocks.R
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.Money
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Final step of a cart sale: captures who the medicines are for before the stock
 * is deducted. The patient name is mandatory because it is the key the sales
 * history is browsed by.
 */
class CheckoutSheet : BottomSheetDialogFragment() {

    /** Invoked with the trimmed patient name and note once the sale is confirmed. */
    var onConfirmed: ((patientName: String, note: String) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.sheet_checkout, container, false)

        val subtotal = CartManager.getTotalPrice()
        val discount = Money.discountOn(subtotal)
        val total = subtotal - discount

        view.findViewById<TextView>(R.id.checkoutItemsValue).text =
            "${CartManager.getCartItemCount()} (${CartManager.getTotalCartQuantity()} units)"
        view.findViewById<TextView>(R.id.checkoutSubtotalValue).text = Money.format(subtotal)
        view.findViewById<TextView>(R.id.checkoutDiscountValue).text = Money.formatDeduction(discount)
        view.findViewById<TextView>(R.id.checkoutTotalValue).text = Money.format(total)

        val nameLayout = view.findViewById<TextInputLayout>(R.id.patientNameLayout)
        val nameInput = view.findViewById<TextInputEditText>(R.id.patientNameInput)
        val noteInput = view.findViewById<TextInputEditText>(R.id.patientNoteInput)

        nameInput.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) nameLayout.error = null }

        view.findViewById<MaterialButton>(R.id.confirmCheckoutButton).setOnClickListener {
            val patientName = nameInput.text?.toString()?.trim().orEmpty()
            if (patientName.isEmpty()) {
                nameLayout.error = getString(R.string.patient_name_required)
                nameInput.requestFocus()
                return@setOnClickListener
            }
            nameLayout.error = null
            onConfirmed?.invoke(patientName, noteInput.text?.toString()?.trim().orEmpty())
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelCheckoutButton).setOnClickListener { dismiss() }

        return view
    }
}
