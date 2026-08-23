package com.example.medstocks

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
import com.example.medstocks.Adapters.SaleHistoryAdapter
import com.example.medstocks.FirebaseOperations.GetSalesFromDB
import com.example.medstocks.Models.SaleRecord
import com.example.medstocks.Utils.InventorySorter
import com.example.medstocks.Utils.DateRange
import com.example.medstocks.Utils.Money
import com.example.medstocks.Utils.SalesPeriod
import com.example.medstocks.Utils.SalesPeriods
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar

/** Every completed sale, newest first, searchable by the patient it was billed to. */
class SalesHistoryActivity : AppCompatActivity() {

    private lateinit var salesRecyclerView: RecyclerView
    private lateinit var adapter: SaleHistoryAdapter
    private lateinit var emptyView: View
    private lateinit var emptyTitle: TextView
    private lateinit var emptyBody: TextView
    private lateinit var searchInput: EditText
    private lateinit var searchClear: ImageView

    private lateinit var periodChipGroup: ChipGroup
    private lateinit var periodSummary: TextView

    private lateinit var revenueValue: TextView
    private lateinit var salesValue: TextView
    private lateinit var patientsValue: TextView

    private var allSales: List<SaleRecord> = emptyList()
    private var searchQuery: String = ""
    private var hasLoaded: Boolean = false

    private var period: SalesPeriod = SalesPeriod.DEFAULT
    private var customStart: Long? = null
    private var customEnd: Long? = null

    private val salesStream = GetSalesFromDB()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sales_history)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.historyRoot)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        salesRecyclerView = findViewById(R.id.salesRecyclerView)
        adapter = SaleHistoryAdapter(this)
        salesRecyclerView.layoutManager = LinearLayoutManager(this)
        salesRecyclerView.adapter = adapter

        emptyView = findViewById(R.id.historyEmptyView)
        emptyTitle = findViewById(R.id.historyEmptyTitle)
        emptyBody = findViewById(R.id.historyEmptyBody)
        revenueValue = findViewById(R.id.historyRevenueValue)
        salesValue = findViewById(R.id.historySalesValue)
        patientsValue = findViewById(R.id.historyPatientsValue)

        findViewById<ImageView>(R.id.historyBackButton).setOnClickListener { finish() }

        setUpPeriods()
        setUpSearch()
        loadSales()
    }

    private fun setUpPeriods() {
        periodChipGroup = findViewById(R.id.periodChipGroup)
        periodSummary = findViewById(R.id.periodSummary)

        periodChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipToday -> selectPeriod(SalesPeriod.TODAY)
                R.id.chipWeek -> selectPeriod(SalesPeriod.WEEK)
                R.id.chipMonth -> selectPeriod(SalesPeriod.MONTH)
                R.id.chipAll -> selectPeriod(SalesPeriod.ALL)
                R.id.chipCustom -> showRangePicker()
            }
        }
    }

    private fun selectPeriod(selected: SalesPeriod) {
        period = selected
        render()
        salesRecyclerView.scrollToPosition(0)
    }

    private fun showRangePicker() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(R.string.pick_date_range)
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val startUtc = selection.first
            val endUtc = selection.second
            if (startUtc == null || endUtc == null) {
                restoreChipFor(period)
                return@addOnPositiveButtonClickListener
            }
            customStart = SalesPeriods.localDayFromPickerSelection(startUtc)
            customEnd = SalesPeriods.localDayFromPickerSelection(endUtc)
            selectPeriod(SalesPeriod.CUSTOM)
        }
        // Backing out must not leave Custom checked with no range behind it.
        picker.addOnNegativeButtonClickListener { restoreChipFor(period) }
        picker.addOnCancelListener { restoreChipFor(period) }

        picker.show(supportFragmentManager, "SalesRangePicker")
    }

    /** Re-checks the chip matching the period that is actually in effect. */
    private fun restoreChipFor(current: SalesPeriod) {
        if (current == SalesPeriod.CUSTOM && customStart != null) return
        val chipId = when (current) {
            SalesPeriod.TODAY -> R.id.chipToday
            SalesPeriod.WEEK -> R.id.chipWeek
            SalesPeriod.MONTH -> R.id.chipMonth
            SalesPeriod.CUSTOM -> R.id.chipCustom
            SalesPeriod.ALL -> R.id.chipAll
        }
        findViewById<Chip>(chipId).isChecked = true
    }

    private fun setUpSearch() {
        searchInput = findViewById(R.id.historySearchInput)
        searchClear = findViewById(R.id.historySearchClear)

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty()
                searchClear.visibility = if (searchQuery.isEmpty()) View.GONE else View.VISIBLE
                render()
            }
        })

        searchClear.setOnClickListener { searchInput.setText("") }
    }

    private fun loadSales() {
        salesStream.getSalesFromDB(object : GetSalesFromDB.OnSalesLoadedListener {
            override fun onSalesLoaded(sales: ArrayList<SaleRecord>) {
                mainHandler.post {
                    hasLoaded = true
                    allSales = sales
                    render()
                }
            }

            override fun onSalesLoadFailed(errorMessage: String) {
                mainHandler.post {
                    hasLoaded = true
                    Log.e(TAG, "Failed to load sales: $errorMessage")
                    render()
                    Snackbar.make(
                        findViewById(R.id.historyRoot),
                        "Could not load sales history: $errorMessage",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        })
    }

    private fun render() {
        val range = SalesPeriods.rangeFor(period, customStart, customEnd)
        val inPeriod = allSales.filter { it.timestamp in range }

        val needle = InventorySorter.normalize(searchQuery)
        val visible = if (needle.isEmpty()) {
            inPeriod
        } else {
            inPeriod.filter { InventorySorter.normalize(it.patientName).contains(needle) }
        }

        adapter.submit(visible)
        renderHeadline(inPeriod)
        renderPeriodSummary(range, inPeriod.size, visible.size)
        renderEmptyState(visible.isEmpty(), inPeriod.isEmpty())
    }

    /** Headline figures describe the selected period, not the whole history. */
    private fun renderHeadline(inPeriod: List<SaleRecord>) {
        revenueValue.text = Money.compact(inPeriod.sumOf { it.total })
        salesValue.text = inPeriod.size.toString()
        patientsValue.text = inPeriod
            .map { InventorySorter.normalize(it.patientName) }
            .filter { it.isNotEmpty() }
            .toSet()
            .size
            .toString()
    }

    private fun renderPeriodSummary(range: DateRange, periodCount: Int, visibleCount: Int) {
        val window = SalesPeriods.describe(period, range)
        val sales = if (periodCount == 1) "sale" else "sales"
        periodSummary.text = if (searchQuery.isBlank()) {
            "$window  \u2022  $periodCount $sales"
        } else {
            "$window  \u2022  $visibleCount of $periodCount $sales"
        }
    }

    private fun renderEmptyState(nothingVisible: Boolean, periodIsEmpty: Boolean) {
        val showEmpty = nothingVisible && hasLoaded
        emptyView.visibility = if (showEmpty) View.VISIBLE else View.GONE
        salesRecyclerView.visibility = if (showEmpty) View.GONE else View.VISIBLE
        if (!showEmpty) return

        when {
            searchQuery.isNotBlank() -> {
                emptyTitle.setText(R.string.empty_history_search_title)
                emptyBody.setText(R.string.empty_history_search_body)
            }
            periodIsEmpty && period != SalesPeriod.ALL -> {
                emptyTitle.setText(R.string.empty_history_period_title)
                emptyBody.setText(R.string.empty_history_period_body)
            }
            else -> {
                emptyTitle.setText(R.string.empty_history_title)
                emptyBody.setText(R.string.empty_history_body)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        salesStream.stop()
    }

    companion object {
        private const val TAG = "SalesHistoryActivity"
    }
}
