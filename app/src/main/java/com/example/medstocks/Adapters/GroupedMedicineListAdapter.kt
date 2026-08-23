package com.example.medstocks.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Models.GroupedMedicine
import com.example.medstocks.R
import com.example.medstocks.Utils.DateUtils
import com.example.medstocks.Utils.ExpiryStyler
import com.example.medstocks.Utils.InventorySorter
import com.example.medstocks.Utils.Money
import com.google.android.material.button.MaterialButton

/**
 * Card view of the inventory: one expandable card per medicine + company, listing
 * its batches. Expansion survives re-sorting and searching because it is keyed by
 * medicine rather than by adapter position.
 */
class GroupedMedicineListAdapter(
    private val context: Context,
    private val actions: MedicineActionHandler
) : RecyclerView.Adapter<GroupedMedicineListAdapter.GroupedMedicineViewHolder>() {

    private var groups: List<GroupedMedicine> = emptyList()
    private val expandedKeys = mutableSetOf<String>()

    class GroupedMedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val medicineNameView: TextView = itemView.findViewById(R.id.medicineNameView)
        val companyNameView: TextView = itemView.findViewById(R.id.companyName)
        val totalQuantityView: TextView = itemView.findViewById(R.id.quantityView)
        val batchCountView: TextView = itemView.findViewById(R.id.batchCountView)
        val expiryStatusPill: TextView = itemView.findViewById(R.id.expiryStatusPill)
        val expandIcon: ImageView = itemView.findViewById(R.id.expandIcon)
        val expandedLayout: LinearLayout = itemView.findViewById(R.id.expandedLayout)
        val batchContainer: LinearLayout = itemView.findViewById(R.id.batchContainer)
        val headerLayout: LinearLayout = itemView.findViewById(R.id.headerLayout)
    }

    fun submit(newGroups: List<GroupedMedicine>) {
        groups = newGroups
        // Drop remembered expansions for medicines that no longer exist.
        val liveKeys = newGroups.map(::keyOf).toSet()
        expandedKeys.retainAll(liveKeys)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupedMedicineViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_grouped_medicine, parent, false)
        return GroupedMedicineViewHolder(itemView)
    }

    override fun getItemCount(): Int = groups.size

    override fun onBindViewHolder(holder: GroupedMedicineViewHolder, position: Int) {
        val group = groups[position]
        val key = keyOf(group)
        val isExpanded = expandedKeys.contains(key)

        holder.medicineNameView.text = group.name
        holder.companyNameView.text = group.companyName.ifBlank { "Unbranded" }
        holder.totalQuantityView.text = "${group.totalQuantity} units"
        holder.batchCountView.text = if (group.batchCount == 1) "1 batch" else "${group.batchCount} batches"

        val status = group.worstExpiryStatus
        val style = ExpiryStyler.styleFor(status)
        holder.expiryStatusPill.setBackgroundResource(style.backgroundRes)
        holder.expiryStatusPill.setTextColor(ContextCompat.getColor(context, style.textColorRes))
        holder.expiryStatusPill.text = context.getString(style.labelRes)

        holder.expandIcon.setImageResource(
            if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
        )
        holder.expandedLayout.visibility = if (isExpanded) View.VISIBLE else View.GONE

        val toggle = View.OnClickListener {
            val adapterPosition = holder.bindingAdapterPosition
            if (adapterPosition == RecyclerView.NO_POSITION) return@OnClickListener
            if (!expandedKeys.add(key)) expandedKeys.remove(key)
            notifyItemChanged(adapterPosition)
        }
        holder.headerLayout.setOnClickListener(toggle)
        holder.expandIcon.setOnClickListener(toggle)

        holder.batchContainer.removeAllViews()
        if (!isExpanded) return

        for (medicine in group.medicines) {
            val batchView = LayoutInflater.from(context)
                .inflate(R.layout.list_item_medicine_batch, holder.batchContainer, false)

            val expiryDateView = batchView.findViewById<TextView>(R.id.batchExpiryDate)
            val expiryRelativeView = batchView.findViewById<TextView>(R.id.batchExpiryRelative)
            val quantityView = batchView.findViewById<TextView>(R.id.batchQuantity)
            val priceView = batchView.findViewById<TextView>(R.id.batchPrice)
            val statusPill = batchView.findViewById<TextView>(R.id.batchStatusPill)

            expiryDateView.text = DateUtils.normalizeForDisplay(medicine.expiryDate)
            expiryDateView.setTextColor(
                ContextCompat.getColor(
                    context,
                    ExpiryStyler.textColorFor(DateUtils.statusOf(medicine.expiryDate))
                )
            )
            expiryRelativeView.text = DateUtils.expiryLabel(medicine.expiryDate)
            quantityView.text = "${medicine.quantity}"
            priceView.text = "${Money.format(medicine.pricePerUnit)} / unit"
            ExpiryStyler.applyTo(statusPill, medicine.expiryDate)

            batchView.findViewById<MaterialButton>(R.id.batchAddToCartButton)
                .setOnClickListener { actions.onAddToCart(medicine) }
            batchView.findViewById<MaterialButton>(R.id.batchSellButton)
                .setOnClickListener { actions.onSell(medicine) }
            batchView.findViewById<MaterialButton>(R.id.batchPurchaseButton)
                .setOnClickListener { actions.onPurchase(medicine) }
            batchView.findViewById<MaterialButton>(R.id.batchMoreButton)
                .setOnClickListener { actions.onShowActions(medicine) }

            holder.batchContainer.addView(batchView)
        }
    }

    private fun keyOf(group: GroupedMedicine): String =
        InventorySorter.normalize(group.name) + "|" + InventorySorter.normalize(group.companyName)
}
