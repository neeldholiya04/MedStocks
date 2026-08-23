package com.example.medstocks.DialogFragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.R
import com.example.medstocks.Utils.Money
import com.example.medstocks.Utils.SaleRecorder
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Sells straight from one batch without going through the cart. Like cart
 * checkout it records the patient, so the sales history covers every sale.
 */
class SellMedicineFragment : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_sell_medicine, container, false)

        val args = arguments
        val medicineId = args?.getString("medicineId").orEmpty()
        val medicineName = args?.getString("medicineName").orEmpty()
        val companyName = args?.getString("companyName").orEmpty()
        val expiryDate = args?.getString("expiryDate").orEmpty()
        val available = args?.getString("medicineQuantity")?.toLongOrNull() ?: 0L
        val pricePerUnit = args?.getDouble("medicinePrice") ?: 0.0

        val titleView = view.findViewById<TextView>(R.id.sellMedicineTitle)
        val availableView = view.findViewById<TextView>(R.id.sellAvailableQuantityView)
        val priceView = view.findViewById<TextView>(R.id.sellPriceView)
        val subtotalView = view.findViewById<TextView>(R.id.sellTotalView)
        val discountView = view.findViewById<TextView>(R.id.sellDiscountView)
        val payableView = view.findViewById<TextView>(R.id.sellFinalTotalView)

        val nameLayout = view.findViewById<TextInputLayout>(R.id.sellPatientNameLayout)
        val nameInput = view.findViewById<TextInputEditText>(R.id.sellPatientNameInput)
        val quantityLayout = view.findViewById<TextInputLayout>(R.id.sellQuantityLayout)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.medicineQuantityInput)

        titleView.text = if (companyName.isBlank()) medicineName else "$medicineName ($companyName)"
        availableView.text = "$available units"
        priceView.text = Money.format(pricePerUnit)

        fun renderBreakdown(quantity: Long) {
            val subtotal = quantity * pricePerUnit
            val discount = Money.discountOn(subtotal)
            subtotalView.text = Money.format(subtotal)
            discountView.text = Money.formatDeduction(discount)
            payableView.text = Money.format(subtotal - discount)
        }
        renderBreakdown(0)

        quantityInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                quantityLayout.error = null
                renderBreakdown(s?.toString()?.trim()?.toLongOrNull() ?: 0L)
            }
        })

        nameInput.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) nameLayout.error = null }

        view.findViewById<MaterialButton>(R.id.sellMedicineButton).setOnClickListener {
            val patientName = nameInput.text?.toString()?.trim().orEmpty()
            val quantity = quantityInput.text?.toString()?.trim()?.toLongOrNull() ?: 0L

            if (patientName.isEmpty()) {
                nameLayout.error = getString(R.string.patient_name_required)
                nameInput.requestFocus()
                return@setOnClickListener
            }
            if (quantity <= 0L) {
                quantityLayout.error = "Enter a quantity of at least 1"
                return@setOnClickListener
            }
            if (quantity > available) {
                quantityLayout.error = "Only $available in stock"
                return@setOnClickListener
            }

            UpdateMedicineQuantityInDB()
                .updateMedicineQuantityInDB(medicineId, available - quantity)

            SaleRecorder.recordQuickSale(
                patientName = patientName,
                note = "",
                medicineId = medicineId,
                medicineName = medicineName,
                companyName = companyName,
                expiryDate = expiryDate,
                quantity = quantity,
                pricePerUnit = pricePerUnit
            )

            Toast.makeText(
                requireContext(),
                getString(R.string.sold_to, patientName),
                Toast.LENGTH_LONG
            ).show()
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelSellButton).setOnClickListener { dismiss() }

        return view
    }
}
