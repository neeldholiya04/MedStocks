package com.example.medstocks.DialogFragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.example.medstocks.FirebaseOperations.AddMedicineToDB
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.FirebaseOperations.UpdateMedicineQuantityInDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import com.example.medstocks.Utils.InventorySorter
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Calendar
import java.util.Locale

/**
 * Restocks a medicine. An expiry that already exists tops up that batch; a new
 * expiry creates a new batch under the same medicine and company.
 */
class PurchaseMedicineFragment : BottomSheetDialogFragment() {

    private lateinit var expiryInput: TextInputEditText
    private val medicineStream = GetMedicinesFromDB()
    private var existingMedicines: List<Medicine> = emptyList()
    private var currentMedicine: Medicine? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_purchase_medicine, container, false)

        val args = arguments
        val medicineId = args?.getString("medicineId").orEmpty()
        val medicineName = args?.getString("medicineName").orEmpty()
        val companyName = args?.getString("medicineCompanyName").orEmpty()

        loadExistingMedicines(medicineId)

        view.findViewById<TextView>(R.id.purchaseMedicineTitle).text =
            if (companyName.isBlank()) medicineName else "$medicineName ($companyName)"

        val expiryLayout = view.findViewById<TextInputLayout>(R.id.medicineExpiryDateLayout)
        val quantityLayout = view.findViewById<TextInputLayout>(R.id.medicineQuantityLayout)
        val quantityInput = view.findViewById<TextInputEditText>(R.id.medicineQuantityInput)
        val priceInput = view.findViewById<TextInputEditText>(R.id.medicinePriceInput)
        expiryInput = view.findViewById(R.id.medicineExpiryDateInput)

        expiryInput.setOnClickListener { showDatePickerDialog(expiryLayout) }
        expiryLayout.setStartIconOnClickListener { showDatePickerDialog(expiryLayout) }

        view.findViewById<MaterialButton>(R.id.purchaseMedicineButton).setOnClickListener {
            val expiry = expiryInput.text?.toString()?.trim().orEmpty()
            val quantity = quantityInput.text?.toString()?.trim()?.toLongOrNull()

            expiryLayout.error = null
            quantityLayout.error = null

            if (quantity == null || quantity <= 0L) {
                quantityLayout.error = getString(R.string.error_quantity_required)
                return@setOnClickListener
            }
            if (expiry.isEmpty()) {
                expiryLayout.error = getString(R.string.error_expiry_required)
                return@setOnClickListener
            }

            val existingBatch = findExistingBatch(medicineName, expiry, companyName)
            if (existingBatch != null) {
                val newQuantity = existingBatch.quantity + quantity
                UpdateMedicineQuantityInDB()
                    .updateMedicineQuantityInDB(existingBatch.id, newQuantity)
                Toast.makeText(
                    requireContext(),
                    getString(R.string.batch_topped_up, newQuantity),
                    Toast.LENGTH_SHORT
                ).show()
                dismiss()
                return@setOnClickListener
            }

            val source = currentMedicine
            if (source == null) {
                Toast.makeText(requireContext(), R.string.error_medicine_missing, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val price = priceInput.text?.toString()?.trim()?.toDoubleOrNull() ?: source.pricePerUnit
            AddMedicineToDB().addMedicineToDB(
                Medicine(generateUniqueId(), source.name, quantity, expiry, source.companyName, price)
            )
            Toast.makeText(
                requireContext(),
                getString(R.string.batch_created, quantity),
                Toast.LENGTH_SHORT
            ).show()
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelPurchaseButton).setOnClickListener { dismiss() }

        return view
    }

    private fun loadExistingMedicines(currentMedicineId: String) {
        medicineStream.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                existingMedicines = medicines
                currentMedicine = medicines.find { it.id == currentMedicineId }
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                Log.e("PurchaseMedicine", "Could not load medicines: $errorMessage")
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        medicineStream.stop()
    }

    private fun findExistingBatch(name: String, expiryDate: String, companyName: String): Medicine? {
        val targetName = InventorySorter.normalize(name)
        val targetCompany = InventorySorter.normalize(companyName)
        val targetExpiry = normalizeDate(expiryDate)

        return existingMedicines.find { medicine ->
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
