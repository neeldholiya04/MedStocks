package com.example.medstocks.DialogFragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.FirebaseOperations.UpdateMedicineInDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.InventorySorter
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Calendar
import java.util.Locale

/**
 * Corrects an existing batch in place: name, company, expiry, quantity and price.
 * Editing the name or company moves the batch to a different card, which is the
 * point when a batch was filed under the wrong medicine.
 */
class EditBatchSheet : BottomSheetDialogFragment() {

    private lateinit var expiryInput: TextInputEditText
    private val medicineStream = GetMedicinesFromDB()
    private var existingMedicines: List<Medicine> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.sheet_edit_batch, container, false)
        val original = medicineFromArguments()
        loadExistingMedicines()

        val nameLayout = view.findViewById<TextInputLayout>(R.id.editNameLayout)
        val expiryLayout = view.findViewById<TextInputLayout>(R.id.editExpiryLayout)
        val quantityLayout = view.findViewById<TextInputLayout>(R.id.editQuantityLayout)
        val priceLayout = view.findViewById<TextInputLayout>(R.id.editPriceLayout)

        val nameInput = view.findViewById<TextInputEditText>(R.id.editNameInput)
        val companyInput = view.findViewById<TextInputEditText>(R.id.editCompanyInput)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.editQuantityInput)
        val priceInput = view.findViewById<TextInputEditText>(R.id.editPriceInput)
        expiryInput = view.findViewById(R.id.editExpiryInput)

        nameInput.setText(original.name)
        companyInput.setText(original.companyName)
        expiryInput.setText(DateUtils.normalizeForDisplay(original.expiryDate))
        quantityInput.setText(original.quantity.toString())
        priceInput.setText(String.format(Locale.getDefault(), "%.2f", original.pricePerUnit))

        expiryInput.setOnClickListener { showDatePicker(expiryLayout) }
        expiryLayout.setStartIconOnClickListener { showDatePicker(expiryLayout) }

        view.findViewById<MaterialButton>(R.id.saveBatchButton).setOnClickListener {
            val name = nameInput.text?.toString()?.trim().orEmpty()
            val company = companyInput.text?.toString()?.trim().orEmpty()
            val expiry = expiryInput.text?.toString()?.trim().orEmpty()
            val quantity = quantityInput.text?.toString()?.trim()?.toLongOrNull()
            val price = priceInput.text?.toString()?.trim()?.toDoubleOrNull()

            listOf(nameLayout, expiryLayout, quantityLayout, priceLayout).forEach { it.error = null }

            if (name.isEmpty()) {
                nameLayout.error = getString(R.string.error_name_required)
                return@setOnClickListener
            }
            if (expiry.isEmpty()) {
                expiryLayout.error = getString(R.string.error_expiry_required)
                return@setOnClickListener
            }
            // Zero is allowed here: an edit is how you correct a batch down to empty.
            if (quantity == null || quantity < 0L) {
                quantityLayout.error = getString(R.string.error_quantity_not_negative)
                return@setOnClickListener
            }
            if (price == null || price < 0.0) {
                priceLayout.error = getString(R.string.error_price_required)
                return@setOnClickListener
            }
            if (collidesWithAnotherBatch(original.id, name, expiry, company)) {
                expiryLayout.error = getString(R.string.error_duplicate_batch)
                return@setOnClickListener
            }

            UpdateMedicineInDB().updateMedicineInDB(
                Medicine(original.id, name, quantity, expiry, company, price)
            )
            Toast.makeText(requireContext(), R.string.batch_updated, Toast.LENGTH_SHORT).show()
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelEditButton).setOnClickListener { dismiss() }

        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        medicineStream.stop()
    }

    private fun loadExistingMedicines() {
        medicineStream.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                existingMedicines = medicines
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                Log.e("EditBatchSheet", "Could not load medicines: $errorMessage")
            }
        })
    }

    /** A different batch must not already hold this medicine + company + expiry. */
    private fun collidesWithAnotherBatch(
        ownId: String,
        name: String,
        expiryDate: String,
        companyName: String
    ): Boolean {
        val targetName = InventorySorter.normalize(name)
        val targetCompany = InventorySorter.normalize(companyName)
        val targetExpiry = normalizeDate(expiryDate)

        return existingMedicines.any { medicine ->
            medicine.id != ownId &&
                InventorySorter.normalize(medicine.name) == targetName &&
                InventorySorter.normalize(medicine.companyName) == targetCompany &&
                normalizeDate(medicine.expiryDate) == targetExpiry
        }
    }

    private fun normalizeDate(date: String): String {
        val parts = date.split("/", "-", ".")
        if (parts.size == 3) {
            return parts[0].padStart(2, '0') + parts[1].padStart(2, '0') + parts[2]
        }
        return date.trim()
    }

    private fun showDatePicker(expiryLayout: TextInputLayout) {
        val calendar = Calendar.getInstance()
        // Start the picker on the batch's current expiry when it can be parsed.
        DateUtils.parseExpiry(expiryInput.text?.toString())?.let { calendar.timeInMillis = it }

        // No minDate here: an already-expired batch has to stay editable.
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                expiryLayout.error = null
                expiryInput.setText(
                    String.format(Locale.getDefault(), "%02d/%02d/%d", day, month + 1, year)
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun medicineFromArguments(): Medicine {
        val args = arguments ?: Bundle()
        return Medicine(
            args.getString(ARG_ID).orEmpty(),
            args.getString(ARG_NAME).orEmpty(),
            args.getLong(ARG_QUANTITY),
            args.getString(ARG_EXPIRY).orEmpty(),
            args.getString(ARG_COMPANY).orEmpty(),
            args.getDouble(ARG_PRICE)
        )
    }

    companion object {
        private const val ARG_ID = "id"
        private const val ARG_NAME = "name"
        private const val ARG_QUANTITY = "quantity"
        private const val ARG_EXPIRY = "expiryDate"
        private const val ARG_COMPANY = "companyName"
        private const val ARG_PRICE = "pricePerUnit"

        fun newInstance(medicine: Medicine): EditBatchSheet = EditBatchSheet().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, medicine.id)
                putString(ARG_NAME, medicine.name)
                putLong(ARG_QUANTITY, medicine.quantity)
                putString(ARG_EXPIRY, medicine.expiryDate)
                putString(ARG_COMPANY, medicine.companyName)
                putDouble(ARG_PRICE, medicine.pricePerUnit)
            }
        }
    }
}
