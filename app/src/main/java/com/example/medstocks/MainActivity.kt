package com.example.medstocks

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ClipDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Adapters.GroupedMedicineListAdapter
import com.example.medstocks.Adapters.MedicineActionHandler
import com.example.medstocks.DialogFragments.AddNewMedicineDialog
import com.example.medstocks.DialogFragments.AddToCartDialog
import com.example.medstocks.DialogFragments.DeleteMedicineDialog
import com.example.medstocks.DialogFragments.PurchaseMedicineFragment
import com.example.medstocks.DialogFragments.SellMedicineFragment
import com.example.medstocks.DialogFragments.SortOptionsSheet
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.InventorySorter
import com.example.medstocks.Utils.SortOption
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar

class MainActivity :
    AppCompatActivity(),
    CartManager.CartUpdateListener,
    MedicineActionHandler {

    private lateinit var medicineList: RecyclerView
    private lateinit var cardAdapter: GroupedMedicineListAdapter
    private lateinit var cartBadge: TextView
    private lateinit var cartFab: FloatingActionButton
    private lateinit var sortButton: MaterialButton
    private lateinit var loaderContainer: View

    private var allMedicines: List<Medicine> = emptyList()
    private var searchQuery: String = ""
    private var sortOption: SortOption = SortOption.DEFAULT

    private var loaderAnimator: ValueAnimator? = null
    private var loaderFillDrawable: ClipDrawable? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sortOption = loadSavedSort()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setUpLoader()
        setUpList()
        setUpSearch()
        setUpControls()

        CartManager.addListener(this)
        updateCartBadge()

        loadMedicines()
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

    // ---------------------------------------------------------------- setup

    private fun setUpLoader() {
        loaderContainer = findViewById(R.id.loaderContainer)
        val loaderFillView = findViewById<ImageView>(R.id.loaderFill)
        loaderFillDrawable = loaderFillView.drawable as? ClipDrawable
        loaderContainer.visibility = View.GONE
    }

    private fun setUpList() {
        medicineList = findViewById(R.id.medicineList)
        cardAdapter = GroupedMedicineListAdapter(this, this)
        medicineList.layoutManager = LinearLayoutManager(this)
        medicineList.adapter = cardAdapter
    }

    private fun setUpSearch() {
        val searchView = findViewById<SearchView>(R.id.search_view)
        searchView.queryHint = getString(R.string.search_hint)
        // Registered once here rather than inside the database callback, which used to
        // re-attach a fresh listener (and reset the sort) on every data change.
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = true

            override fun onQueryTextChange(newText: String?): Boolean {
                searchQuery = newText.orEmpty()
                render()
                return true
            }
        })
    }

    private fun setUpControls() {
        sortButton = findViewById(R.id.sortByExpiryDateButton)
        sortButton.setOnClickListener { showSortSheet() }

        findViewById<MaterialButton>(R.id.newMedicineButton).setOnClickListener {
            AddNewMedicineDialog().show(supportFragmentManager, "AddNewMedicineDialog")
        }

        cartFab = findViewById(R.id.cartFab)
        cartBadge = findViewById(R.id.cartBadge)
        cartFab.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    // ----------------------------------------------------------------- data

    private fun loadMedicines() {
        showLoader()
        GetMedicinesFromDB().getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                mainHandler.post {
                    hideLoader()
                    allMedicines = medicines
                    render()
                }
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                mainHandler.post {
                    hideLoader()
                    Log.e(TAG, "Failed to load medicines: $errorMessage")
                    Snackbar.make(
                        findViewById(R.id.main),
                        "Could not load inventory: $errorMessage",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        })
    }

    /** The one place filtering, sorting and grouping happen. */
    private fun render() {
        val filtered = InventorySorter.filter(allMedicines, searchQuery)
        cardAdapter.submit(InventorySorter.group(filtered, sortOption))
        sortButton.contentDescription =
            getString(R.string.sorted_by, getString(sortOption.labelRes))
    }

    // ----------------------------------------------------------------- sort

    private fun showSortSheet() {
        val sheet = SortOptionsSheet.newInstance(sortOption)
        sheet.onSortSelected = { selected ->
            sortOption = selected
            persistSort(selected)
            render()
            medicineList.scrollToPosition(0)
            Snackbar.make(
                findViewById(R.id.main),
                getString(R.string.sorted_by, getString(selected.labelRes)),
                Snackbar.LENGTH_SHORT
            ).show()
        }
        sheet.show(supportFragmentManager, "SortOptionsSheet")
    }

    private fun loadSavedSort(): SortOption =
        SortOption.fromNameOrDefault(
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SORT, null)
        )

    private fun persistSort(option: SortOption) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SORT, option.name)
            .apply()
    }

    // -------------------------------------------------------------- actions

    override fun onAddToCart(medicine: Medicine) {
        AddToCartDialog().apply {
            arguments = Bundle().apply {
                putString("medicineId", medicine.id)
                putString("medicineName", medicine.name)
                putString("companyName", medicine.companyName)
                putString("expiryDate", medicine.expiryDate)
                putLong("availableQuantity", medicine.quantity)
                putDouble("pricePerUnit", medicine.pricePerUnit)
            }
        }.show(supportFragmentManager, "AddToCartDialog")
    }

    override fun onSell(medicine: Medicine) {
        SellMedicineFragment().apply {
            arguments = Bundle().apply {
                putString("medicineId", medicine.id)
                putString("medicineName", medicine.name)
                putString("companyName", medicine.companyName)
                putString("expiryDate", medicine.expiryDate)
                putString("medicineQuantity", medicine.quantity.toString())
                putDouble("medicinePrice", medicine.pricePerUnit)
            }
        }.show(supportFragmentManager, "SellMedicineDialog")
    }

    override fun onPurchase(medicine: Medicine) {
        PurchaseMedicineFragment().apply {
            arguments = Bundle().apply {
                putString("medicineId", medicine.id)
                putString("medicineQuantity", medicine.quantity.toString())
                putString("medicineName", medicine.name)
                putString("medicineCompanyName", medicine.companyName)
            }
        }.show(supportFragmentManager, "PurchaseMedicineDialog")
    }

    override fun onDelete(medicine: Medicine) {
        DeleteMedicineDialog().apply {
            arguments = Bundle().apply {
                putString("medicineId", medicine.id)
                putString("medicineName", medicine.name)
            }
        }.show(supportFragmentManager, "DeleteMedicineDialog")
    }

    // ----------------------------------------------------------------- cart

    override fun onCartUpdated() {
        mainHandler.post { updateCartBadge() }
    }

    private fun updateCartBadge() {
        val itemCount = CartManager.getCartItemCount()
        cartBadge.visibility = if (itemCount > 0) View.VISIBLE else View.GONE
        cartBadge.text = if (itemCount > 99) "99+" else itemCount.toString()
    }

    // --------------------------------------------------------------- loader

    private fun showLoader() {
        loaderFillDrawable?.level = 0
        loaderContainer.visibility = View.VISIBLE
        startLoaderAnimation()
    }

    private fun hideLoader() {
        stopLoaderAnimation()
        loaderContainer.visibility = View.GONE
    }

    private fun startLoaderAnimation() {
        val clip = loaderFillDrawable ?: return
        loaderAnimator?.cancel()
        loaderAnimator = ValueAnimator.ofInt(0, 10000).apply {
            duration = 1500L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { animation -> clip.level = animation.animatedValue as Int }
            start()
        }
    }

    private fun stopLoaderAnimation() {
        loaderAnimator?.cancel()
        loaderAnimator = null
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val PREFS = "medstocks.prefs"
        private const val KEY_SORT = "inventory.sort"
    }
}
