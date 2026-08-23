package com.example.medstocks.DialogFragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.example.medstocks.FirebaseOperations.DeleteMedicineFromDB
import com.example.medstocks.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton

class DeleteMedicineDialog : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_delete_medicine_dialog, container, false)

        val medicineId = arguments?.getString("medicineId")
        val medicineName = arguments?.getString("medicineName").orEmpty()

        view.findViewById<TextView>(R.id.confirmationText).text =
            getString(R.string.delete_batch_confirm, medicineName)

        view.findViewById<MaterialButton>(R.id.deleteMedicineButton).setOnClickListener {
            if (medicineId.isNullOrBlank()) {
                Toast.makeText(requireContext(), R.string.error_medicine_missing, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            DeleteMedicineFromDB().deleteMedicineFromDB(medicineId)
            Toast.makeText(requireContext(), R.string.medicine_deleted, Toast.LENGTH_SHORT).show()
            dismiss()
        }

        view.findViewById<MaterialButton>(R.id.cancelButton).setOnClickListener { dismiss() }

        return view
    }
}
