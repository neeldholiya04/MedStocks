package com.example.medstocks

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.ImageView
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
import com.example.medstocks.Utils.CartManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.collections.ArrayList

class MainActivity : AppCompatActivity(), CartManager.CartUpdateListener {

    private lateinit var medicineList: RecyclerView
    private var allMedicines: ArrayList<Medicine> = ArrayList()
    private lateinit var cartBadge: TextView
    private lateinit var cartFab: FloatingActionButton
    private var currentGroupedMedicines: ArrayList<GroupedMedicine> = ArrayList()
    private lateinit var sortButton: MaterialButton
    private var loaderAnimator: ValueAnimator? = null
    private var loaderFillDrawable: ClipDrawable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // new bottle loader views (FrameLayout + ImageView + ClipDrawable)
        val loaderContainer = findViewById<android.view.View>(R.id.loaderContainer)
        val loaderFillView = findViewById<ImageView>(R.id.loaderFill)
        // get the clip drawable from the loaderFill ImageView
        val drawableForFill: Drawable? = loaderFillView.drawable
        if (drawableForFill is ClipDrawable) {
            loaderFillDrawable = drawableForFill
        } else {
            // try background or drawable level conversion (safe fallback)
            loaderFillDrawable = null
        }
        // hide container by default
        loaderContainer.visibility = View.GONE

        // respect system insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Register cart listener
        CartManager.addListener(this)

        // Early findViewById for controls that should always be clickable
        sortButton = findViewById(R.id.sortByExpiryDateButton)
        // initially disabled until we have data
        sortButton.isEnabled = false
        sortButton.isClickable = true

        // Safe click listener that uses the latest allMedicines list
        sortButton.setOnClickListener { view ->
            // Debug - confirm click reached
            Log.d("MainActivity", "sort button clicked, allMedicines size=${allMedicines.size}")
            showSortMenu(view, allMedicines)
        }

        // Add New Medicine button
        val addNewMedicineButton: MaterialButton = findViewById(R.id.newMedicineButton)
        addNewMedicineButton.setOnClickListener {
            val dialog = AddNewMedicineDialog()
            dialog.show(supportFragmentManager, "AddNewMedicineDialog")
        }

        // Cart FAB and badge
        cartFab = findViewById(R.id.cartFab)
        cartBadge = findViewById(R.id.cartBadge)

        // Use the final centered drawable for the FAB and keep regular click behavior
        cartFab.setImageResource(R.drawable.ic_add_shopping_cart_centered_adjusted)
        cartFab.setOnClickListener {
            val intent = Intent(this, CartActivity::class.java)
            startActivity(intent)
        }

        updateCartBadge()

        medicineList = findViewById(R.id.medicineList)

        // Get medicines from DB (async)
        // Show loader while fetching medicines
        // show our bottle loader container and start animating
        loaderFillDrawable?.level = 0
        loaderContainer.visibility = View.VISIBLE
        startLoaderAnimation()
         val getMedicinesFromDB = GetMedicinesFromDB()
         getMedicinesFromDB.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
             override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                 // Ensure all UI updates happen on the UI thread
                 runOnUiThread {
                    // hide loader when data is available (or empty after an error)
                    stopLoaderAnimation()
                    loaderContainer.visibility = View.GONE
                     allMedicines = medicines
                    val groupedMedicines = groupMedicinesByName(medicines)
                    currentGroupedMedicines = groupedMedicines

                    medicineList.layoutManager = LinearLayoutManager(this@MainActivity)
                    medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, groupedMedicines)
                    medicineList.adapter?.notifyDataSetChanged()

                    // Enable sort button now that data is loaded
                    sortButton.isEnabled = true

                    // Search view setup
                    val medicineSearchView = findViewById<SearchView>(R.id.search_view)
                    // Ensure the runtime query hint is set (keeps hint visible even if XML is missed)
                    medicineSearchView.queryHint = getString(R.string.search_hint)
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
             }

             override fun onMedicinesLoadFailed(errorMessage: String) {
                 // Hide loader and log the error; ensure UI updates run on UI thread
                 runOnUiThread {
                    stopLoaderAnimation()
                    loaderContainer.visibility = View.GONE
                    Log.e("MainActivity", "Failed to load medicines: $errorMessage")
                 }
             }
          })
    }

    private fun showSortMenu(anchor: View, medicines: ArrayList<Medicine>) {
        // Ensure menu creation and show on UI thread
        runOnUiThread {
            val popup = android.widget.PopupMenu(this@MainActivity, anchor)
            popup.menu.add(0, 0, 0, "Sort by Expiry")
            popup.menu.add(0, 1, 1, "Sort by Name (A → Z)")
            popup.menu.add(0, 2, 2, "Sort by Name (Z → A)")

            popup.setOnMenuItemClickListener { item: MenuItem ->
                when (item.itemId) {
                    0 -> {
                        val sortedGrouped = groupMedicinesByName(medicines, sortByExpiry = true)
                        currentGroupedMedicines = sortedGrouped
                        medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, sortedGrouped)
                        medicineList.adapter?.notifyDataSetChanged()
                        true
                    }
                    1 -> {
                        // Sort by name ascending (A -> Z)
                        val sortedGrouped = groupMedicinesByName(medicines, sortByExpiry = false, sortByNameDesc = false)
                        currentGroupedMedicines = sortedGrouped
                        medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, sortedGrouped)
                        medicineList.adapter?.notifyDataSetChanged()
                        true
                    }
                    2 -> {
                        // Sort by name descending (Z -> A)
                        val sortedGrouped = groupMedicinesByName(medicines, sortByExpiry = false, sortByNameDesc = true)
                        currentGroupedMedicines = sortedGrouped
                        medicineList.adapter = GroupedMedicineListAdapter(this@MainActivity, sortedGrouped)
                        medicineList.adapter?.notifyDataSetChanged()
                        true
                    }
                    else -> false
                }
            }

            popup.show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(this)
        stopLoaderAnimation()
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
    }

    override fun onCartUpdated() {
        runOnUiThread {
            updateCartBadge()
        }
    }

    private fun updateCartBadge() {
        val itemCount = CartManager.getCartItemCount()
        if (itemCount > 0) {
            cartBadge.visibility = TextView.VISIBLE
            cartBadge.text = if (itemCount > 99) "99+" else itemCount.toString()
        } else {
            cartBadge.visibility = TextView.GONE
        }
    }

    private fun filterMedicines(medicines: ArrayList<Medicine>, query: String): ArrayList<Medicine> {
        val normalizedQuery = query.trim().lowercase(Locale.getDefault())
        return ArrayList(medicines.filter { medicine ->
            medicine.name.lowercase(Locale.getDefault()).contains(normalizedQuery)
        })
    }

    private fun groupMedicinesByName(
        medicines: ArrayList<Medicine>,
        sortByExpiry: Boolean = false,
        sortByNameDesc: Boolean = false
    ): ArrayList<GroupedMedicine> {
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

                groupedList.add(
                    GroupedMedicine(
                        name = medicineGroup.first().name,
                        companyName = medicineGroup.first().companyName,
                        medicines = sortedGroup
                    )
                )
            }
        }

        // Sort groupedList by the display name, either ascending or descending
        if (sortByNameDesc) {
            groupedList.sortWith(Comparator<GroupedMedicine> { a, b ->
                String.CASE_INSENSITIVE_ORDER.compare(b.name, a.name)
            })
        } else {
            groupedList.sortWith(Comparator<GroupedMedicine> { a, b ->
                String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name)
            })
        }

        return groupedList
    }

    private fun normalizeMedicineName(name: String): String {
        return name.trim()
            .lowercase(Locale.getDefault())
            .replace(Regex("\\s+"), " ")
    }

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

    private fun startLoaderAnimation() {
        // animate clip drawable level from 0 to 10000 repeatedly
        val clip = loaderFillDrawable ?: return
        loaderAnimator?.cancel()
        loaderAnimator = ValueAnimator.ofInt(0, 10000).apply {
            duration = 1500L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { anim ->
                val level = anim.animatedValue as Int
                clip.level = level
            }
            start()
        }
    }

    private fun stopLoaderAnimation() {
        loaderAnimator?.cancel()
        loaderAnimator = null
    }
}
