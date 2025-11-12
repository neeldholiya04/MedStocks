package com.example.medstocks

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Adapters.GroupedMedicineListAdapter
import com.example.medstocks.DialogFragments.AddNewMedicineDialog
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.Models.GroupedMedicine
import com.example.medstocks.Models.Medicine
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var medicineList: RecyclerView
    private var allMedicines: ArrayList<Medicine> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val addNewMedicineButton: Button = findViewById(R.id.newMedicineButton)
        addNewMedicineButton.setOnClickListener {
            val dialog = AddNewMedicineDialog()
            dialog.show(supportFragmentManager, "AddNewMedicineDialog")
        }

        medicineList = findViewById(R.id.medicineList)

        val getMedicinesFromDB = GetMedicinesFromDB()
        getMedicinesFromDB.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                allMedicines = medicines
                val groupedMedicines = groupMedicinesByName(medicines)

                medicineList.layoutManager = LinearLayoutManager(this@MainActivity)
                medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, groupedMedicines)
                medicineList.adapter?.notifyDataSetChanged()

                val sortByExpiryDateButton: ExtendedFloatingActionButton = findViewById(R.id.sortByExpiryDateButton)
                sortByExpiryDateButton.setOnClickListener {
                    if (sortByExpiryDateButton.text == "Sort by Expiry") {
                        val sortedGrouped = groupMedicinesByName(medicines, sortByExpiry = true)
                        medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, sortedGrouped)
                        medicineList.adapter?.notifyDataSetChanged()
                        sortByExpiryDateButton.text = "Sort by Name"
                    } else {
                        val sortedGrouped = groupMedicinesByName(medicines, sortByExpiry = false)
                        medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, sortedGrouped)
                        medicineList.adapter?.notifyDataSetChanged()
                        sortByExpiryDateButton.text = "Sort by Expiry"
                    }
                }

                val medicineSearchView = findViewById<SearchView>(R.id.search_view)
                medicineSearchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String?): Boolean {
                        return true
                    }

                    override fun onQueryTextChange(newText: String?): Boolean {
                        if (newText.isNullOrBlank()) {
                            val groupedAll = groupMedicinesByName(medicines)
                            medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, groupedAll)
                        } else {
                            val filteredMedicines = filterMedicines(medicines, newText)
                            val groupedFiltered = groupMedicinesByName(filteredMedicines)
                            medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, groupedFiltered)
                        }
                        medicineList.adapter?.notifyDataSetChanged()
                        return true
                    }
                })
            }
        })
    }

    /**
     * Filters medicines by name (case-insensitive)
     */
    private fun filterMedicines(medicines: ArrayList<Medicine>, query: String): ArrayList<Medicine> {
        val normalizedQuery = query.trim().toLowerCase(Locale.getDefault())
        return ArrayList(medicines.filter { medicine ->
            medicine.name.toLowerCase(Locale.getDefault()).contains(normalizedQuery)
        })
    }

    /**
     * Groups medicines by normalized name (case-insensitive)
     * Medicines with same name (ignoring case and extra spaces) are grouped together
     */
    private fun groupMedicinesByName(
        medicines: ArrayList<Medicine>,
        sortByExpiry: Boolean = false
    ): ArrayList<GroupedMedicine> {
        // Group by normalized name (case-insensitive, trimmed)
        val grouped = medicines.groupBy {
            normalizeMedicineName(it.name)
        }

        val groupedList = ArrayList<GroupedMedicine>()

        for ((normalizedName, medicineGroup) in grouped) {
            if (medicineGroup.isNotEmpty()) {
                val sortedGroup = if (sortByExpiry) {
                    ArrayList(normalizeAndSortMedicines(medicineGroup))
                } else {
                    ArrayList(medicineGroup)
                }

                // Use the original name from the first medicine (preserves original casing)
                groupedList.add(
                    GroupedMedicine(
                        name = medicineGroup.first().name,
                        companyName = medicineGroup.first().companyName,
                        medicines = sortedGroup
                    )
                )
            }
        }

        // Sort grouped list by name (case-insensitive)
        groupedList.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

        return groupedList
    }

    /**
     * Normalizes medicine name for grouping
     * - Converts to lowercase
     * - Trims whitespace
     * - Replaces multiple spaces with single space
     */
    private fun normalizeMedicineName(name: String): String {
        return name.trim()
            .toLowerCase(Locale.getDefault())
            .replace(Regex("\\s+"), " ")
    }

    /**
     * Sorts medicines by expiry date
     */
    private fun normalizeAndSortMedicines(medicines: List<Medicine>): List<Medicine> {
        val possibleFormats = listOf(
            SimpleDateFormat("d/M/yyyy", Locale.getDefault()),
            SimpleDateFormat("dd/M/yyyy", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
            SimpleDateFormat("d/MM/yyyy", Locale.getDefault())
        )

        fun parseExpiryDate(date: String): Date? {
            for (format in possibleFormats) {
                try {
                    return format.parse(date)
                } catch (e: Exception) {
                    // Ignore and try next format
                }
            }
            return null
        }

        return medicines.sortedBy { medicine ->
            val expiryDate = parseExpiryDate(medicine.expiryDate)
            expiryDate?.time ?: Long.MAX_VALUE
        }
    }
}