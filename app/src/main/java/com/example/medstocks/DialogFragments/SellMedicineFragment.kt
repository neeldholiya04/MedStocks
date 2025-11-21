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
import androidx.appcompat.app.AlertDialog
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.R
import java.util.Locale

class SellMedicineFragment : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_sell_medicine, container, false)
        val dialog = getDialog()
        if (dialog != null) {
            dialog.getWindow()?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        val bundle = arguments
        val medicineId = bundle?.getString("medicineId")
        val medicineQuantity = bundle?.getString("medicineQuantity")
        val medicinePrice = bundle?.getDouble("medicinePrice") ?: 0.0

        val medicineQuantityInput = view.findViewById<EditText>(R.id.medicineQuantityInput)
        val sellAvailableQuantityView = view.findViewById<TextView>(R.id.sellAvailableQuantityView)
        val sellPriceView = view.findViewById<TextView>(R.id.sellPriceView)
        val sellTotalView = view.findViewById<TextView>(R.id.sellTotalView)
        val sellDiscountView = view.findViewById<TextView>(R.id.sellDiscountView)
        val sellFinalTotalView = view.findViewById<TextView>(R.id.sellFinalTotalView)

        sellAvailableQuantityView.text = "Available: ${medicineQuantity ?: "0"}"
        sellPriceView.text = "Price: ₹${String.format(Locale.getDefault(), "%.2f", medicinePrice)}"

        fun updateBreakdown(qty: Long) {
            val subtotal = qty * medicinePrice
            val discount = subtotal * 0.10
            val finalTotal = subtotal - discount
            sellTotalView.text = "Subtotal: ₹${String.format(Locale.getDefault(), "%.2f", subtotal)}"
            sellDiscountView.text = "Discount (10%): - ₹${String.format(Locale.getDefault(), "%.2f", discount)}"
            sellFinalTotalView.text = "Final Total: ₹${String.format(Locale.getDefault(), "%.2f", finalTotal)}"
        }

        // initialize breakdown with 0
        updateBreakdown(0)

        // update total when user enters quantity
        medicineQuantityInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val qtyText = s?.toString()?.trim()
                val qty = try { qtyText?.toLong() ?: 0L } catch (_: NumberFormatException) { 0L }
                updateBreakdown(qty)
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        val sellMedicineButton = view.findViewById<Button>(R.id.sellMedicineButton)
        sellMedicineButton.setOnClickListener{
            val enteredText = medicineQuantityInput.text.toString().trim()
            if (enteredText.isEmpty()){
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val medicineQuantityNew = try { enteredText.toLong() } catch (_: NumberFormatException) { -1L }
            val available = try { medicineQuantity?.toLong() ?: 0L } catch (_: NumberFormatException) { 0L }

            if (medicineQuantityNew <= 0){
                Toast.makeText(requireContext(), "Please enter a valid quantity to sell", Toast.LENGTH_SHORT).show()
            } else if (medicineQuantityNew > available){
                Toast.makeText(requireContext(), "Not enough medicine in stock", Toast.LENGTH_SHORT).show()
            }
            else{
                // compute amounts again for confirmation
                val subtotal = medicineQuantityNew * medicinePrice
                val discount = subtotal * 0.10
                val finalTotal = subtotal - discount

                // Show confirmation dialog with discounted final total
                AlertDialog.Builder(requireContext())
                    .setTitle("Confirm Sale")
                    .setMessage("Sell $medicineQuantityNew unit(s) for ₹${String.format(Locale.getDefault(), "%.2f", finalTotal)}? (Subtotal: ₹${String.format(Locale.getDefault(), "%.2f", subtotal)}, Discount: -₹${String.format(Locale.getDefault(), "%.2f", discount)})")
                    .setPositiveButton("Confirm") { _, _ ->
                        val newQuantity = available - medicineQuantityNew
                        UpdateMedicineQuantityInDB().updateMedicineQuantityInDB(medicineId.toString(), newQuantity)
                        Toast.makeText(requireContext(), "Medicine sold. Received: ₹${String.format(Locale.getDefault(), "%.2f", finalTotal)}", Toast.LENGTH_SHORT).show()
                        dismiss()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }


        return view
    }

    override fun onStart() {
        super.onStart()

        val dialog: Dialog? = getDialog()

        if (dialog != null){
            val window = dialog.getWindow()
            if (window != null){
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                window.setGravity(Gravity.CENTER)

                val params = window.getAttributes()
                params.width = WindowManager.LayoutParams.MATCH_PARENT
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                params.horizontalMargin = 0f
                params.verticalMargin = 0f

                window.setWindowAnimations(R.style.DialogAnimation)
            }
        }
    }
}