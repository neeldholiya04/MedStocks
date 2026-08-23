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
import com.example.medstocks.Utils.Money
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

    private lateinit var revenueValue: TextView
    private lateinit var salesValue: TextView
    private lateinit var patientsValue: TextView

    private var allSales: List<SaleRecord> = emptyList()
    private var searchQuery: String = ""
    private var hasLoaded: Boolean = false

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

        setUpSearch()
        loadSales()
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
        val needle = InventorySorter.normalize(searchQuery)
        val visible = if (needle.isEmpty()) {
            allSales
        } else {
            allSales.filter { InventorySorter.normalize(it.patientName).contains(needle) }
        }

        adapter.submit(visible)

        // Headline figures always describe the whole history, not the filtered slice.
        revenueValue.text = Money.compact(allSales.sumOf { it.total })
        salesValue.text = allSales.size.toString()
        patientsValue.text = allSales
            .map { InventorySorter.normalize(it.patientName) }
            .filter { it.isNotEmpty() }
            .toSet()
            .size
            .toString()

        val showEmpty = visible.isEmpty() && hasLoaded
        emptyView.visibility = if (showEmpty) View.VISIBLE else View.GONE
        salesRecyclerView.visibility = if (showEmpty) View.GONE else View.VISIBLE
        if (showEmpty) {
            val searching = searchQuery.isNotBlank()
            emptyTitle.setText(
                if (searching) R.string.empty_history_search_title else R.string.empty_history_title
            )
            emptyBody.setText(
                if (searching) R.string.empty_history_search_body else R.string.empty_history_body
            )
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
