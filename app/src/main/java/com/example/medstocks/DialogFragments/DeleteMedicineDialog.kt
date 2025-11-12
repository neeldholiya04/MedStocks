package com.example.medstocks.DialogFragments

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.example.medstocks.FirebaseOperations.DeleteMedicineFromDB
import com.example.medstocks.R

class DeleteMedicineDialog : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_delete_medicine_dialog, container, false)
        val dialog = getDialog()
        if (dialog != null) {
            dialog.getWindow()?.setBackgroundDrawableResource(android.R.color.transparent)
        }

        val bundle = arguments
        val medicineId = bundle?.getString("medicineId")
        val medicineName = bundle?.getString("medicineName")

        // Display medicine name in confirmation message
        val confirmationText = view.findViewById<TextView>(R.id.confirmationText)
        confirmationText.text = "Are you sure you want to delete $medicineName?"

        val deleteButton = view.findViewById<Button>(R.id.deleteMedicineButton)
        val cancelButton = view.findViewById<Button>(R.id.cancelButton)

        deleteButton.setOnClickListener {
            if (medicineId != null) {
                DeleteMedicineFromDB().deleteMedicineFromDB(medicineId)
                Toast.makeText(requireContext(), "Medicine deleted", Toast.LENGTH_SHORT).show()
                dismiss()
            } else {
                Toast.makeText(requireContext(), "Error deleting medicine", Toast.LENGTH_SHORT).show()
            }
        }

        cancelButton.setOnClickListener {
            dismiss()
        }

        return view
    }

    override fun onStart() {
        super.onStart()

        val dialog: Dialog? = getDialog()

        if (dialog != null) {
            val window = dialog.getWindow()
            if (window != null) {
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