package com.example.medstocks.DialogFragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.medstocks.Adapters.MedicineActionHandler
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.ExpiryStyler
import com.example.medstocks.Utils.Money
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton

/**
 * Actions for a single batch, opened by tapping a row in the table view where
 * there is no room for four inline buttons. Delegates to the host activity's
 * [MedicineActionHandler] so behaviour matches the card view exactly.
 */
class MedicineActionsSheet : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.sheet_medicine_actions, container, false)
        val medicine = medicineFromArguments()

        view.findViewById<TextView>(R.id.actionsMedicineName).text = medicine.name
        view.findViewById<TextView>(R.id.actionsMedicineCompany).text =
            medicine.companyName.ifBlank { "Unbranded" }
        view.findViewById<TextView>(R.id.actionsExpiry).text =
            DateUtils.normalizeForDisplay(medicine.expiryDate)
        view.findViewById<TextView>(R.id.actionsQuantity).text = medicine.quantity.toString()
        view.findViewById<TextView>(R.id.actionsPrice).text = Money.format(medicine.pricePerUnit)
        ExpiryStyler.applyTo(view.findViewById(R.id.actionsStatusPill), medicine.expiryDate)

        val handler = activity as? MedicineActionHandler

        view.findViewById<MaterialButton>(R.id.actionAddToCart).setOnClickListener {
            handler?.onAddToCart(medicine); dismiss()
        }
        view.findViewById<MaterialButton>(R.id.actionSell).setOnClickListener {
            handler?.onSell(medicine); dismiss()
        }
        view.findViewById<MaterialButton>(R.id.actionPurchase).setOnClickListener {
            handler?.onPurchase(medicine); dismiss()
        }
        view.findViewById<MaterialButton>(R.id.actionEdit).setOnClickListener {
            handler?.onEdit(medicine); dismiss()
        }
        view.findViewById<MaterialButton>(R.id.actionDelete).setOnClickListener {
            handler?.onDelete(medicine); dismiss()
        }

        return view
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

        fun newInstance(medicine: Medicine): MedicineActionsSheet = MedicineActionsSheet().apply {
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
