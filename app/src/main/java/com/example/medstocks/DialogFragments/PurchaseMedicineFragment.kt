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
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import java.util.Calendar
import java.util.Locale

class PurchaseMedicineFragment : DialogFragment() {

    private lateinit var medicineExpiryDateInput: EditText
    private var existingMedicines: ArrayList<Medicine> = ArrayList()
    private var currentMedicine: Medicine? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_purchase_medicine, container, false)
        val dialog = dialog
        if (dialog != null) {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        val bundle = arguments
        val medicineId = bundle?.getString("medicineId")
        val medicineName = bundle?.getString("medicineName")
        val medicineCompanyName = bundle?.getString("medicineCompanyName")

        val medicineQuantityInput = view.findViewById<EditText>(R.id.medicineQuantityInput)
        val medicinePriceInput = view.findViewById<EditText>(R.id.medicinePriceInput)
        medicineExpiryDateInput = view.findViewById<EditText>(R.id.medicineExpiryDateInput)
        val purchaseMedicineButton = view.findViewById<Button>(R.id.purchaseMedicineButton)

        // Load existing medicines to check for duplicate batches
        loadExistingMedicines(medicineId)

        // Set up date picker
        medicineExpiryDateInput.setOnClickListener {
            showDatePickerDialog()
        }

        purchaseMedicineButton.setOnClickListener {
            val medicineQuantityText = medicineQuantityInput.text.toString().trim()
            val medicinePriceText = medicinePriceInput.text.toString().trim()
            val medicineExpiryDate = medicineExpiryDateInput.text.toString().trim()

            // Validation
            if (medicineQuantityText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter quantity", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (medicineExpiryDate.isEmpty()) {
                Toast.makeText(requireContext(), "Please select expiry date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            try {
                val medicineQuantityNew = medicineQuantityText.toLong()

                if (medicineQuantityNew <= 0) {
                    Toast.makeText(requireContext(), "Quantity must be greater than 0", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // Check if a batch with the same expiry date exists
                val existingBatch = findExistingBatch(
                    medicineName ?: "",
                    medicineExpiryDate,
                    medicineCompanyName ?: ""
                )

                if (existingBatch != null) {
                    // Update existing batch
                    val newQuantity = existingBatch.quantity + medicineQuantityNew
                    UpdateMedicineQuantityInDB().updateMedicineQuantityInDB(
                        existingBatch.id,
                        newQuantity
                    )
                    Toast.makeText(
                        requireContext(),
                        "Added to existing batch. New quantity: $newQuantity",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    // Create new batch
                    if (currentMedicine != null) {
                        val uniqueId = generateUniqueId()

                        val priceToUse = try {
                            if (medicinePriceText.isNotEmpty()) medicinePriceText.toDouble() else currentMedicine!!.pricePerUnit
                        } catch (e: NumberFormatException) {
                            currentMedicine!!.pricePerUnit
                        }

                        val newMedicine = Medicine(
                            uniqueId,
                            currentMedicine!!.name,
                            medicineQuantityNew,
                            medicineExpiryDate,
                            currentMedicine!!.companyName,
                            priceToUse
                        )
                        AddMedicineToDB().addMedicineToDB(newMedicine)
                        Toast.makeText(
                            requireContext(),
                            "New batch created with quantity: $medicineQuantityNew",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            requireContext(),
                            "Error: Medicine information not found",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setOnClickListener
                    }
                }

                dismiss()

            } catch (e: NumberFormatException) {
                Toast.makeText(requireContext(), "Please enter a valid quantity", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }

    private fun loadExistingMedicines(currentMedicineId: String?) {
        val getMedicinesFromDB = GetMedicinesFromDB()
        getMedicinesFromDB.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                existingMedicines = medicines
                // Find the current medicine
                currentMedicine = medicines.find { it.id == currentMedicineId }
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                Toast.makeText(requireContext(), "Failed to load medicines: $errorMessage", Toast.LENGTH_LONG).show()
                Log.e("GetMedicinesFromDB", "onMedicinesLoadFailed: $errorMessage")
                // existingMedicines remains empty and currentMedicine stays null
            }
        })
    }

    private fun findExistingBatch(name: String, expiryDate: String, companyName: String): Medicine? {
        val normalizedName = normalizeName(name)
        val normalizedCompany = normalizeName(companyName)
        val normalizedExpiry = normalizeDate(expiryDate)

        return existingMedicines.find { medicine ->
            normalizeName(medicine.name) == normalizedName &&
                    normalizeDate(medicine.expiryDate) == normalizedExpiry &&
                    normalizeName(medicine.companyName) == normalizedCompany
        }
    }

    private fun normalizeName(name: String): String {
        return name.trim()
            .lowercase(Locale.getDefault())
            .replace(Regex("\\s+"), " ")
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

    private fun showDatePickerDialog() {
        val calendar: Calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->
                // Format date consistently as dd/MM/yyyy
                val formattedDate = String.format("%02d/%02d/%d", selectedDay, selectedMonth + 1, selectedYear)
                medicineExpiryDateInput.setText(formattedDate)
            },
            year,
            month,
            day
        )

        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    private fun generateUniqueId(): String {
        val random = (1000..9999).random()
        val timestamp = System.currentTimeMillis()
        return "${random}_${timestamp}"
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
}
