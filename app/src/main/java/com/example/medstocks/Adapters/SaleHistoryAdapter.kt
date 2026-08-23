package com.example.medstocks.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Models.SaleRecord
import com.example.medstocks.R
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.Money

/** Sales history: one expandable receipt per sale, headed by the patient's name. */
class SaleHistoryAdapter(
    private val context: Context
) : RecyclerView.Adapter<SaleHistoryAdapter.SaleViewHolder>() {

    private var sales: List<SaleRecord> = emptyList()
    private val expandedSaleIds = mutableSetOf<String>()

    class SaleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val header: LinearLayout = itemView.findViewById(R.id.saleHeader)
        val initial: TextView = itemView.findViewById(R.id.patientInitial)
        val patientName: TextView = itemView.findViewById(R.id.salePatientName)
        val timestamp: TextView = itemView.findViewById(R.id.saleTimestamp)
        val itemsPill: TextView = itemView.findViewById(R.id.saleItemsPill)
        val sourcePill: TextView = itemView.findViewById(R.id.saleSourcePill)
        val total: TextView = itemView.findViewById(R.id.saleTotal)
        val expandIcon: ImageView = itemView.findViewById(R.id.saleExpandIcon)
        val details: LinearLayout = itemView.findViewById(R.id.saleDetails)
        val linesContainer: LinearLayout = itemView.findViewById(R.id.saleLinesContainer)
        val note: TextView = itemView.findViewById(R.id.saleNote)
        val subtotal: TextView = itemView.findViewById(R.id.saleSubtotal)
        val discount: TextView = itemView.findViewById(R.id.saleDiscount)
    }

    fun submit(newSales: List<SaleRecord>) {
        sales = newSales
        expandedSaleIds.retainAll(newSales.map { it.id }.toSet())
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SaleViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_sale_record, parent, false)
        return SaleViewHolder(itemView)
    }

    override fun getItemCount(): Int = sales.size

    override fun onBindViewHolder(holder: SaleViewHolder, position: Int) {
        val sale = sales[position]
        val isExpanded = expandedSaleIds.contains(sale.id)

        val name = sale.patientName.ifBlank { context.getString(R.string.unnamed_patient) }
        holder.patientName.text = name
        holder.initial.text = name.trim().take(1).uppercase()
        holder.timestamp.text = DateUtils.formatTimestamp(sale.timestamp)
        holder.itemsPill.text = "${sale.itemCount} item(s) • ${sale.totalQuantity} units"
        holder.sourcePill.setText(
            if (sale.source == SaleRecord.SOURCE_QUICK_SELL) R.string.source_quick_sell
            else R.string.source_cart
        )
        holder.total.text = Money.format(sale.total)
        holder.subtotal.text = Money.format(sale.subtotal)
        holder.discount.text = Money.formatDeduction(sale.discount)

        if (sale.note.isBlank()) {
            holder.note.visibility = View.GONE
        } else {
            holder.note.visibility = View.VISIBLE
            holder.note.text = context.getString(R.string.note_prefix, sale.note)
        }

        holder.details.visibility = if (isExpanded) View.VISIBLE else View.GONE
        holder.expandIcon.setImageResource(
            if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
        )

        holder.header.setOnClickListener {
            val adapterPosition = holder.bindingAdapterPosition
            if (adapterPosition == RecyclerView.NO_POSITION) return@setOnClickListener
            if (!expandedSaleIds.add(sale.id)) expandedSaleIds.remove(sale.id)
            notifyItemChanged(adapterPosition)
        }

        holder.linesContainer.removeAllViews()
        if (!isExpanded) return

        for (line in sale.items) {
            val lineView = LayoutInflater.from(context)
                .inflate(R.layout.list_item_sale_line, holder.linesContainer, false)
            lineView.findViewById<TextView>(R.id.saleLineName).text = line.medicineName
            lineView.findViewById<TextView>(R.id.saleLineMeta).text = buildString {
                if (line.companyName.isNotBlank()) append(line.companyName).append(" • ")
                append("Exp ").append(DateUtils.normalizeForDisplay(line.expiryDate))
            }
            lineView.findViewById<TextView>(R.id.saleLineQuantity).text =
                "${line.quantity} × ${Money.format(line.pricePerUnit)}"
            lineView.findViewById<TextView>(R.id.saleLineTotal).text = Money.format(line.lineTotal)
            holder.linesContainer.addView(lineView)
        }
    }
}
