package com.example.medstocks.DialogFragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.medstocks.FirebaseOperations.AddMedicineToDB
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import com.example.medstocks.Utils.InventorySorter
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Calendar
import java.util.Locale

class AddNewMedicineDialog : BottomSheetDialogFragment() {

    private lateinit var expiryInput: TextInputEditText
    private val medicineStream = GetMedicinesFromDB()
    private var existingMedicines: List<Medicine> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_add_new_medicine_dialog, container, false)
        loadExistingMedicines()

        val nameLayout = view.findViewById<TextInputLayout>(R.id.medicineNameLayout)
        val expiryLayout = view.findViewById<TextInputLayout>(R.id.medicineExpiryDateLayout)
        val quantityLayout = view.findViewById<TextInputLayout>(R.id.medicineQuantityLayout)
        val priceLayout = view.findViewById<TextInputLayout>(R.id.medicinePriceLayout)

        val nameInput = view.findViewById<TextInputEditText>(R.id.medicineNameInput)
        val companyInput = view.findViewById<TextInputEditText>(R.id.medicineCompanyInput)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.medicineQuantityInput)
        val priceInput = view.findViewById<TextInputEditText>(R.id.medicinePriceInput)
        expiryInput = view.findViewById(R.id.medicineExpiryDateInput)

        expiryInput.setOnClickListener { showDatePickerDialog(expiryLayout) }
        expiryLayout.setStartIconOnClickListener { showDatePickerDialog(expiryLayout) }

        view.findViewById<MaterialButton>(R.id.saveNewMedicineButton).setOnClickListener {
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
            if (quantity == null || quantity <= 0L) {
                quantityLayout.error = getString(R.string.error_quantity_required)
                return@setOnClickListener
            }
            if (price == null || price < 0.0) {
                priceLayout.error = getString(R.string.error_price_required)
                return@setOnClickListener
            }
            if (isDuplicateBatch(name, expiry, company)) {
                expiryLayout.error = getString(R.string.error_duplicate_batch)
                return@setOnClickListener
            }

            AddMedicineToDB().addMedicineToDB(
                Medicine(generateUniqueId(), name, quantity, expiry, company, price)
            )
            Toast.makeText(requireContext(), R.string.medicine_added, Toast.LENGTH_SHORT).show()
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelNewMedicineButton).setOnClickListener { dismiss() }

        return view
    }

    private fun loadExistingMedicines() {
        medicineStream.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                existingMedicines = medicines
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                Log.e("AddNewMedicineDialog", "Could not load medicines: $errorMessage")
                // Leaving the list empty only skips the duplicate check; saving still works.
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        medicineStream.stop()
    }

    /** Same medicine, company and expiry means the user meant "Purchase", not "Add". */
    private fun isDuplicateBatch(name: String, expiryDate: String, companyName: String): Boolean {
        val targetName = InventorySorter.normalize(name)
        val targetCompany = InventorySorter.normalize(companyName)
        val targetExpiry = normalizeDate(expiryDate)

        return existingMedicines.any { medicine ->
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

    private fun showDatePickerDialog(expiryLayout: TextInputLayout) {
        val calendar = Calendar.getInstance()
        val picker = DatePickerDialog(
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
        )
        picker.datePicker.minDate = System.currentTimeMillis()
        picker.show()
    }

    private fun generateUniqueId(): String = "${(1000..9999).random()}_${System.currentTimeMillis()}"
}
