package com.example.medstocks.DialogFragments

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.medstocks.FirebaseOperations.AddMedicineToDB
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import java.util.Calendar
import java.util.Locale

class AddNewMedicineDialog : DialogFragment() {

    lateinit var medicineExpiryDateInput: EditText
    private var existingMedicines: ArrayList<Medicine> = ArrayList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_add_new_medicine_dialog, container, false)
        val dialog = dialog
        if (dialog != null) {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        loadExistingMedicines()

        val medicineNameInput = view.findViewById<EditText>(R.id.medicineNameInput)
        val medicineCompanyNameInput = view.findViewById<EditText>(R.id.medicineCompanyInput)
        val medicinePriceInput = view.findViewById<EditText>(R.id.medicinePriceInput)
        medicineExpiryDateInput = view.findViewById(R.id.medicineExpiryDateInput)
        val medicineQuantityInput = view.findViewById<EditText>(R.id.medicineQuantityInput)
        val saveNewMedicineButton = view.findViewById<Button>(R.id.saveNewMedicineButton)

        medicineExpiryDateInput.setOnClickListener {
            showDatePickerDialog()
        }

        saveNewMedicineButton.setOnClickListener {
            val medicineName = medicineNameInput.text.toString().trim()
            val medicineCompanyName = medicineCompanyNameInput.text.toString().trim()
            val medicinePriceText = medicinePriceInput.text.toString().trim()
            val medicineExpiryDate = medicineExpiryDateInput.text.toString().trim()
            val medicineQuantityText = medicineQuantityInput.text.toString().trim()

            // Validation
            if (medicineName.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter medicine name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (medicineExpiryDate.isEmpty()) {
                Toast.makeText(requireContext(), "Please select expiry date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (medicineQuantityText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter quantity", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (medicinePriceText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter price per unit", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val medicineQuantity = medicineQuantityText.toLong()
                val medicinePrice = medicinePriceText.toDouble()

                if (medicineQuantity <= 0) {
                    Toast.makeText(requireContext(), "Quantity must be greater than 0", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (medicinePrice < 0.0) {
                    Toast.makeText(requireContext(), "Price cannot be negative", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (checkExactDuplicate(medicineName, medicineExpiryDate, medicineCompanyName)) {
                    Toast.makeText(
                        requireContext(),
                        "This medicine with same expiry date already exists. Use Purchase to add quantity.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                val uniqueId = generateUniqueId()
                val medicine = Medicine(
                    uniqueId,
                    medicineName,
                    medicineQuantity,
                    medicineExpiryDate,
                    medicineCompanyName,
                    medicinePrice
                )

                AddMedicineToDB().addMedicineToDB(medicine)
                Toast.makeText(requireContext(), "Medicine added successfully", Toast.LENGTH_SHORT).show()
                dismiss()

            } catch (e: NumberFormatException) {
                Toast.makeText(requireContext(), "Please enter a valid quantity or price", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }

    private fun loadExistingMedicines() {
        val getMedicinesFromDB = GetMedicinesFromDB()
        getMedicinesFromDB.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                existingMedicines = medicines
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                // Handle failure to fetch medicines gracefully
                Toast.makeText(requireContext(), "Failed to load medicines: $errorMessage", Toast.LENGTH_LONG).show()
                Log.e("GetMedicinesFromDB", "onMedicinesLoadFailed: $errorMessage")
                // existingMedicines remains an empty list so checks relying on it won't crash
            }
        })
    }

    /**
     * Checks if a medicine with the exact same name, expiry date, and company already exists
     * Comparison is case-insensitive and trims whitespace
     */
    private fun checkExactDuplicate(name: String, expiryDate: String, companyName: String): Boolean {
        val normalizedName = normalizeName(name)
        val normalizedCompany = normalizeName(companyName)
        val normalizedExpiry = normalizeDate(expiryDate)

        return existingMedicines.any { medicine ->
            normalizeName(medicine.name) == normalizedName &&
                    normalizeDate(medicine.expiryDate) == normalizedExpiry &&
                    normalizeName(medicine.companyName) == normalizedCompany
        }
    }

    private fun normalizeName(name: String): String {
        return name.trim()
            .lowercase(Locale.getDefault())
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[^a-z0-9\\s]"), "")
    }

    private fun normalizeDate(date: String): String {
        val parts = date.split("/", "-", ".")
        if (parts.size == 3) {
            val day = parts[0].padStart(2, '0')
            val month = parts[1].padStart(2, '0')
            val year = parts[2]
            return "$day$month$year"
        }
        return date.trim()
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

                window.attributes = params
                window.setWindowAnimations(R.style.DialogAnimation)
            }
        }
    }

    private fun showDatePickerDialog() {
        val calendar: Calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = String.format("%02d/%02d/%d", selectedDay, selectedMonth + 1, selectedYear)
                medicineExpiryDateInput.setText(formattedDate)
            },
            year,
            month,
            day
        )

        datePickerDialog.datePicker.minDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    private fun generateUniqueId(): String {
        val random = (1000..9999).random()
        val timestamp = System.currentTimeMillis()
        return "${random}_${timestamp}"
    }
}
