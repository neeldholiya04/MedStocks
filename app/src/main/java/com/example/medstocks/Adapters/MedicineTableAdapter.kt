package com.example.medstocks.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Models.Medicine
import com.example.medstocks.R
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.ExpiryStyler
import com.example.medstocks.Utils.Money
import com.google.android.material.button.MaterialButton

/**
 * Spreadsheet view of the inventory: one row per batch. Column widths come from
 * dimens.xml so the rows stay aligned with the fixed header in activity_main.
 */
class MedicineTableAdapter(
    private val context: Context,
    private val onRowSelected: (Medicine) -> Unit
) : RecyclerView.Adapter<MedicineTableAdapter.RowViewHolder>() {

    private var rows: List<Medicine> = emptyList()

    class RowViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val statusStripe: View = itemView.findViewById(R.id.rowStatusStripe)
        val name: TextView = itemView.findViewById(R.id.rowMedicineName)
        val company: TextView = itemView.findViewById(R.id.rowCompany)
        val expiry: TextView = itemView.findViewById(R.id.rowExpiry)
        val quantity: TextView = itemView.findViewById(R.id.rowQuantity)
        val price: TextView = itemView.findViewById(R.id.rowPrice)
        val value: TextView = itemView.findViewById(R.id.rowValue)
        val actions: MaterialButton = itemView.findViewById(R.id.rowActionsButton)
    }

    fun submit(newRows: List<Medicine>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_medicine_row, parent, false)
        return RowViewHolder(itemView)
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) {
        val medicine = rows[position]
        val status = DateUtils.statusOf(medicine.expiryDate)

        holder.name.text = medicine.name
        holder.company.text = medicine.companyName.ifBlank { "—" }
        holder.expiry.text = DateUtils.normalizeForDisplay(medicine.expiryDate)
        holder.expiry.setTextColor(
            ContextCompat.getColor(context, ExpiryStyler.textColorFor(status))
        )
        holder.quantity.text = medicine.quantity.toString()
        holder.price.text = Money.format(medicine.pricePerUnit)
        holder.value.text = Money.compact(medicine.quantity * medicine.pricePerUnit)

        holder.statusStripe.setBackgroundColor(
            ContextCompat.getColor(context, stripeColorFor(status))
        )

        // Zebra striping keeps long rows readable while scrolling sideways.
        holder.itemView.setBackgroundColor(
            ContextCompat.getColor(
                context,
                if (position % 2 == 0) R.color.cardBackground else R.color.tableRowAlt
            )
        )

        val open = View.OnClickListener { onRowSelected(medicine) }
        holder.itemView.setOnClickListener(open)
        holder.actions.setOnClickListener(open)
    }

    private fun stripeColorFor(status: DateUtils.ExpiryStatus): Int = when (status) {
        DateUtils.ExpiryStatus.EXPIRED -> R.color.danger
        DateUtils.ExpiryStatus.CRITICAL -> R.color.danger
        DateUtils.ExpiryStatus.SOON -> R.color.warning
        DateUtils.ExpiryStatus.OK -> R.color.success
        DateUtils.ExpiryStatus.UNKNOWN -> R.color.outline
    }
}
