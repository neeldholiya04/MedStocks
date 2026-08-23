package com.example.medstocks.FirebaseOperations

import com.example.medstocks.Models.SaleRecord
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/** Streams the Sales node, newest sale first. Call [stop] when the screen closes. */
class GetSalesFromDB {

    private var dbRef: DatabaseReference? = null
    private var listener: ValueEventListener? = null

    constructor()

    fun getSalesFromDB(callback: OnSalesLoadedListener) {
        stop()

        val reference = FirebaseDatabase.getInstance().getReference("Sales")
        val valueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val sales = ArrayList<SaleRecord>()
                for (saleSnapshot in snapshot.children) {
                    saleSnapshot.getValue(SaleRecord::class.java)?.let(sales::add)
                }
                sales.sortByDescending { it.timestamp }
                callback.onSalesLoaded(sales)
            }

            override fun onCancelled(error: DatabaseError) {
                callback.onSalesLoadFailed(error.message)
            }
        }

        reference.addValueEventListener(valueListener)
        dbRef = reference
        listener = valueListener
    }

    fun stop() {
        listener?.let { dbRef?.removeEventListener(it) }
        listener = null
        dbRef = null
    }

    interface OnSalesLoadedListener {
        fun onSalesLoaded(sales: ArrayList<SaleRecord>)
        fun onSalesLoadFailed(errorMessage: String)
    }
}
