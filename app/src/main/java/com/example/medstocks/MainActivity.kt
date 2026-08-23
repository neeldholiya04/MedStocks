package com.example.medstocks

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ClipDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medstocks.Adapters.GroupedMedicineListAdapter
import com.example.medstocks.Adapters.MedicineActionHandler
import com.example.medstocks.Adapters.MedicineTableAdapter
import com.example.medstocks.DialogFragments.AddNewMedicineDialog
import com.example.medstocks.DialogFragments.AddToCartDialog
import com.example.medstocks.DialogFragments.DeleteMedicineDialog
import com.example.medstocks.DialogFragments.EditBatchSheet
import com.example.medstocks.DialogFragments.MedicineActionsSheet
import com.example.medstocks.DialogFragments.PurchaseMedicineFragment
import com.example.medstocks.DialogFragments.SellMedicineFragment
import com.example.medstocks.DialogFragments.SortOptionsSheet
import com.example.medstocks.FirebaseOperations.GetMedicinesFromDB
import com.example.medstocks.Models.Medicine
import com.example.medstocks.Utils.CartManager
import com.example.medstocks.Utils.InventoryFilter
import com.example.medstocks.Utils.InventoryFilters
import com.example.medstocks.Utils.InventorySorter
import com.example.medstocks.Utils.InventoryStats
import com.example.medstocks.Utils.SortOption
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class MainActivity :
    AppCompatActivity(),
    CartManager.CartUpdateListener,
    MedicineActionHandler {

    /** How the inventory is presented; remembered between launches. */
    private enum class ViewMode { CARDS, TABLE }

    private lateinit var medicineList: RecyclerView
    private lateinit var medicineTable: RecyclerView
    private lateinit var tableScroller: View
    private lateinit var emptyStateView: View
    private lateinit var emptyStateTitle: TextView
    private lateinit var emptyStateBody: TextView
    private lateinit var resultSummary: TextView
    private lateinit var clearFilterButton: TextView
    private lateinit var expiringTile: View
    private lateinit var cardAdapter: GroupedMedicineListAdapter
    private lateinit var tableAdapter: MedicineTableAdapter

    private lateinit var searchInput: EditText
    private lateinit var searchClearButton: ImageView
    private lateinit var sortButton: MaterialButton
    private lateinit var viewModeButton: MaterialButton

    private lateinit var cartBadge: TextView
    private lateinit var loaderContainer: View

    private lateinit var statMedicines: TextView
    private lateinit var statUnits: TextView
    private lateinit var statExpiring: TextView

    private var allMedicines: List<Medicine> = emptyList()
    private var searchQuery: String = ""
    private var sortOption: SortOption = SortOption.DEFAULT
    private var viewMode: ViewMode = ViewMode.CARDS
    private var inventoryFilter: InventoryFilter = InventoryFilter.ALL
    private var hasLoaded: Boolean = false

    private val medicineStream = GetMedicinesFromDB()

    private var loaderAnimator: ValueAnimator? = null
    private var loaderFillDrawable: ClipDrawable? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sortOption = SortOption.fromNameOrDefault(prefs.getString(KEY_SORT, null))
        viewMode = if (prefs.getString(KEY_VIEW_MODE, null) == ViewMode.TABLE.name) {
            ViewMode.TABLE
        } else {
            ViewMode.CARDS
        }

        // Only pad the sides and bottom: the header is meant to run under the status bar.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setUpLoader()
        setUpLists()
        setUpSearch()
        setUpControls()

        CartManager.addListener(this)
        updateCartBadge()
        applyViewMode()

        loadMedicines()
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(this)
        medicineStream.stop()
        stopLoaderAnimation()
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
    }

    // ---------------------------------------------------------------- setup

    private fun setUpLoader() {
        loaderContainer = findViewById(R.id.loaderContainer)
        loaderFillDrawable = findViewById<ImageView>(R.id.loaderFill).drawable as? ClipDrawable
        loaderContainer.visibility = View.GONE
    }

    private fun setUpLists() {
        medicineList = findViewById(R.id.medicineList)
        cardAdapter = GroupedMedicineListAdapter(this, this)
        medicineList.layoutManager = LinearLayoutManager(this)
        medicineList.adapter = cardAdapter

        medicineTable = findViewById(R.id.medicineTable)
        tableAdapter = MedicineTableAdapter(this) { medicine -> onShowActions(medicine) }
        medicineTable.layoutManager = LinearLayoutManager(this)
        medicineTable.adapter = tableAdapter

        tableScroller = findViewById(R.id.tableScroller)
        emptyStateView = findViewById(R.id.emptyStateView)
        emptyStateTitle = findViewById(R.id.emptyStateTitle)
        emptyStateBody = findViewById(R.id.emptyStateBody)
        resultSummary = findViewById(R.id.resultSummary)
        clearFilterButton = findViewById(R.id.clearFilterButton)

        statMedicines = findViewById(R.id.statMedicinesValue)
        statUnits = findViewById(R.id.statUnitsValue)
        statExpiring = findViewById(R.id.statExpiringValue)
        expiringTile = findViewById(R.id.statExpiringTile)
    }

    private fun setUpSearch() {
        searchInput = findViewById(R.id.searchInput)
        searchClearButton = findViewById(R.id.searchClearButton)

        // Registered once here. It used to be attached inside the database callback,
        // so every realtime update re-created it and dropped the active sort.
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty()
                searchClearButton.visibility =
                    if (searchQuery.isEmpty()) View.GONE else View.VISIBLE
                render()
            }
        })

        searchClearButton.setOnClickListener { searchInput.setText("") }
    }

    private fun setUpControls() {
        sortButton = findViewById(R.id.sortByExpiryDateButton)
        sortButton.setOnClickListener { showSortSheet() }

        viewModeButton = findViewById(R.id.viewModeButton)
        viewModeButton.setOnClickListener {
            viewMode = if (viewMode == ViewMode.CARDS) ViewMode.TABLE else ViewMode.CARDS
            savePreference(KEY_VIEW_MODE, viewMode.name)
            applyViewMode()
            render()
        }

        findViewById<MaterialButton>(R.id.newMedicineButton).setOnClickListener {
            AddNewMedicineDialog().show(supportFragmentManager, "AddNewMedicineDialog")
        }

        // The Expiring tile doubles as a filter: tap to see only what is
        // approaching expiry, tap again (or "Show all") to go back.
        expiringTile.setOnClickListener {
            inventoryFilter = if (inventoryFilter == InventoryFilter.EXPIRING) {
                InventoryFilter.ALL
            } else {
                InventoryFilter.EXPIRING
            }
            render()
            medicineList.scrollToPosition(0)
            medicineTable.scrollToPosition(0)
        }
        clearFilterButton.setOnClickListener {
            inventoryFilter = InventoryFilter.ALL
            render()
        }

        cartBadge = findViewById(R.id.cartBadge)
        findViewById<ImageView>(R.id.cartFab).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        findViewById<ImageView>(R.id.historyButton).setOnClickListener {
            startActivity(Intent(this, SalesHistoryActivity::class.java))
        }
    }

    // ----------------------------------------------------------------- data

    private fun loadMedicines() {
        showLoader()
        medicineStream.getMedicinesFromDB(object : GetMedicinesFromDB.onMedicinesLoadedListener {
            override fun onMedicinesLoaded(medicines: ArrayList<Medicine>) {
                mainHandler.post {
                    hideLoader()
                    hasLoaded = true
                    allMedicines = medicines
                    render()
                }
            }

            override fun onMedicinesLoadFailed(errorMessage: String) {
                mainHandler.post {
                    hideLoader()
                    hasLoaded = true
                    Log.e(TAG, "Failed to load medicines: $errorMessage")
                    render()
                    Snackbar.make(
                        findViewById(R.id.main),
                        "Could not load inventory: $errorMessage",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        })
    }

    /** The single place where filtering, sorting, grouping and stats happen. */
    private fun render() {
        // Expired batches with no stock left never reach the list or the counts.
        val stocked = InventoryFilters.stocked(allMedicines)
        val scoped = InventoryFilters.apply(stocked, inventoryFilter)
        val filtered = InventorySorter.filter(scoped, searchQuery)

        cardAdapter.submit(InventorySorter.group(filtered, sortOption))
        tableAdapter.submit(InventorySorter.sortBatches(filtered, sortOption))

        renderStats(InventoryStats.from(stocked))
        renderSummary(filtered.size, stocked.size)
        renderEmptyState(filtered.isEmpty())
    }

    private fun renderStats(stats: InventoryStats) {
        statMedicines.text = stats.distinctMedicines.toString()
        statUnits.text = stats.units.toString()
        // Approaching expiry only, matching what tapping the tile filters to.
        statExpiring.text = stats.expiringSoon.toString()
        expiringTile.isSelected = inventoryFilter == InventoryFilter.EXPIRING
        expiringTile.setBackgroundResource(
            if (inventoryFilter == InventoryFilter.EXPIRING) R.drawable.bg_header_tile_active
            else R.drawable.bg_header_tile
        )
    }

    private fun renderSummary(matchCount: Int, totalCount: Int) {
        val order = getString(sortOption.labelRes)
        val scopeLabel = if (inventoryFilter == InventoryFilter.EXPIRING) {
            getString(R.string.filter_expiring_label)
        } else {
            getString(R.string.filter_all_label)
        }
        val showingEverything = searchQuery.isBlank() && inventoryFilter == InventoryFilter.ALL
        resultSummary.text = if (showingEverything) {
            "$totalCount $scopeLabel  •  $order"
        } else {
            "$matchCount of $totalCount $scopeLabel  •  $order"
        }
        clearFilterButton.visibility =
            if (inventoryFilter == InventoryFilter.ALL) View.GONE else View.VISIBLE
    }

    private fun renderEmptyState(isEmpty: Boolean) {
        val showEmpty = isEmpty && hasLoaded
        emptyStateView.visibility = if (showEmpty) View.VISIBLE else View.GONE
        if (showEmpty) {
            when {
                inventoryFilter == InventoryFilter.EXPIRING -> {
                    emptyStateTitle.setText(R.string.empty_expiring_title)
                    emptyStateBody.setText(R.string.empty_expiring_body)
                }
                searchQuery.isNotBlank() -> {
                    emptyStateTitle.setText(R.string.empty_search_title)
                    emptyStateBody.setText(R.string.empty_search_body)
                }
                else -> {
                    emptyStateTitle.setText(R.string.empty_inventory_title)
                    emptyStateBody.setText(R.string.empty_inventory_body)
                }
            }
        }
        applyViewMode(hideContent = showEmpty)
    }

    // ------------------------------------------------------------ view mode

    private fun applyViewMode(hideContent: Boolean = false) {
        val showTable = viewMode == ViewMode.TABLE && !hideContent
        val showCards = viewMode == ViewMode.CARDS && !hideContent

        tableScroller.visibility = if (showTable) View.VISIBLE else View.GONE
        medicineList.visibility = if (showCards) View.VISIBLE else View.GONE

        // The icon advertises the mode you would switch *to*.
        viewModeButton.setIconResource(
            if (viewMode == ViewMode.TABLE) R.drawable.ic_grid_view else R.drawable.ic_table_rows
        )
        viewModeButton.contentDescription = getString(
            if (viewMode == ViewMode.TABLE) R.string.view_cards else R.string.view_table
        )
    }

    // ----------------------------------------------------------------- sort

    private fun showSortSheet() {
        val sheet = SortOptionsSheet.newInstance(sortOption)
        sheet.onSortSelected = { selected ->
            sortOption = selected
            savePreference(KEY_SORT, selected.name)
            render()
            medicineList.scrollToPosition(0)
            medicineTable.scrollToPosition(0)
        }
        sheet.show(supportFragmentManager, "SortOptionsSheet")
    }

    private fun savePreference(key: String, value: String) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, value).apply()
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

    override fun onEdit(medicine: Medicine) {
        EditBatchSheet.newInstance(medicine).show(supportFragmentManager, "EditBatchSheet")
    }

    override fun onShowActions(medicine: Medicine) {
        MedicineActionsSheet.newInstance(medicine).show(supportFragmentManager, "MedicineActionsSheet")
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
        private const val KEY_VIEW_MODE = "inventory.viewMode"
    }
}
