package com.example.medstocks.Adapters

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.DialogFragments.AddToCartDialog
import com.example.medstocks.DialogFragments.DeleteMedicineDialog
import com.example.medstocks.DialogFragments.PurchaseMedicineFragment
import com.example.medstocks.DialogFragments.SellMedicineFragment
import com.example.medstocks.MainActivity
import com.example.medstocks.Models.GroupedMedicine
import com.example.medstocks.R
import com.google.android.material.button.MaterialButton

class GroupedMedicineListAdapter(
    private val context: Context,
    private val groupedMedicineList: ArrayList<GroupedMedicine>
) : RecyclerView.Adapter<GroupedMedicineListAdapter.GroupedMedicineViewHolder>() {

    class GroupedMedicineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val medicineNameView: TextView = itemView.findViewById(R.id.medicineNameView)
        val companyNameView: TextView = itemView.findViewById(R.id.companyName)
        val totalQuantityView: TextView = itemView.findViewById(R.id.quantityView)
        val expandIcon: ImageView = itemView.findViewById(R.id.expandIcon)
        val expandedLayout: LinearLayout = itemView.findViewById(R.id.expandedLayout)
        val batchContainer: LinearLayout = itemView.findViewById(R.id.batchContainer)
        val headerLayout: LinearLayout = itemView.findViewById(R.id.headerLayout)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupedMedicineViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_item_grouped_medicine, parent, false)
        return GroupedMedicineViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: GroupedMedicineViewHolder, position: Int) {
        val groupedMedicine = groupedMedicineList[position]

        holder.medicineNameView.text = groupedMedicine.name
        holder.companyNameView.text = groupedMedicine.companyName
        holder.totalQuantityView.text = "Total Quantity: ${groupedMedicine.totalQuantity}"

        // Set expand/collapse icon
        if (groupedMedicine.isExpanded) {
            holder.expandIcon.setImageResource(R.drawable.ic_expand_less)
            holder.expandedLayout.visibility = View.VISIBLE
        } else {
            holder.expandIcon.setImageResource(R.drawable.ic_expand_more)
            holder.expandedLayout.visibility = View.GONE
        }

        // Handle click to expand/collapse
        // Use the header layout and expand icon for toggling expansion to avoid conflicting clickable parents
        val toggleExpansion = View.OnClickListener {
            groupedMedicine.isExpanded = !groupedMedicine.isExpanded
            notifyItemChanged(position)
        }

        holder.headerLayout.setOnClickListener(toggleExpansion)
        holder.expandIcon.setOnClickListener(toggleExpansion)

        // Clear previous batch items
        holder.batchContainer.removeAllViews()

        // Add batch items (individual medicines with different expiry dates)
        if (groupedMedicine.isExpanded) {
            for (medicine in groupedMedicine.medicines) {
                val batchView = LayoutInflater.from(context)
                    .inflate(R.layout.list_item_medicine_batch, holder.batchContainer, false)

                val expiryDateView = batchView.findViewById<TextView>(R.id.batchExpiryDate)
                val quantityView = batchView.findViewById<TextView>(R.id.batchQuantity)
                val addToCartButton = batchView.findViewById<Button>(R.id.batchAddToCartButton)
                val sellButton = batchView.findViewById<Button>(R.id.batchSellButton)
                val purchaseButton = batchView.findViewById<Button>(R.id.batchPurchaseButton)
                val deleteButton = batchView.findViewById<MaterialButton>(R.id.batchDeleteButton)

                expiryDateView.text = "Expiry: ${medicine.expiryDate}"
                quantityView.text = "Qty: ${medicine.quantity}"

                // Add to Cart button
                addToCartButton.setOnClickListener {
                    val addToCartDialog = AddToCartDialog()
                    val bundle = Bundle()
                    bundle.putString("medicineId", medicine.id)
                    bundle.putString("medicineName", medicine.name)
                    bundle.putString("companyName", medicine.companyName)
                    bundle.putString("expiryDate", medicine.expiryDate)
                    bundle.putLong("availableQuantity", medicine.quantity)
                    bundle.putDouble("pricePerUnit", medicine.pricePerUnit)
                    addToCartDialog.arguments = bundle
                    addToCartDialog.show((context as MainActivity).supportFragmentManager, "AddToCartDialog")
                }

                sellButton.setOnClickListener {
                    val sellMedicineDialog = SellMedicineFragment()
                    val bundle = Bundle()
                    bundle.putString("medicineId", medicine.id)
                    bundle.putString("medicineQuantity", medicine.quantity.toString())
                    bundle.putDouble("medicinePrice", medicine.pricePerUnit)
                    sellMedicineDialog.arguments = bundle
                    sellMedicineDialog.show((context as MainActivity).supportFragmentManager, "SellMedicineDialog")
                }

                purchaseButton.setOnClickListener {
                    val purchaseMedicineDialog = PurchaseMedicineFragment()
                    val bundle = Bundle()
                    bundle.putString("medicineId", medicine.id)
                    bundle.putString("medicineQuantity", medicine.quantity.toString())
                    bundle.putString("medicineName", medicine.name)
                    bundle.putString("medicineCompanyName", medicine.companyName)
                    purchaseMedicineDialog.arguments = bundle
                    purchaseMedicineDialog.show((context as MainActivity).supportFragmentManager, "PurchaseMedicineDialog")
                }

                deleteButton.setOnClickListener {
                    val deleteMedicineDialog = DeleteMedicineDialog()
                    val bundle = Bundle()
                    bundle.putString("medicineId", medicine.id)
                    bundle.putString("medicineName", medicine.name)
                    deleteMedicineDialog.arguments = bundle
                    deleteMedicineDialog.show((context as MainActivity).supportFragmentManager, "DeleteMedicineDialog")
                }

                holder.batchContainer.addView(batchView)
            }
        }
    }

    override fun getItemCount(): Int = groupedMedicineList.size
}