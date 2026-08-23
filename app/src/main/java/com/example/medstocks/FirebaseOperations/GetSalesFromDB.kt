package com.example.medstocks.FirebaseOperations

import com.example.medstocks.Models.SaleRecord
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class GetSalesFromDB {
    constructor()

    fun getSalesFromDB(callback: OnSalesLoadedListener) {
        val dbRef = FirebaseDatabase.getInstance().getReference("Sales")
        dbRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val sales = ArrayList<SaleRecord>()
                for (saleSnapshot in snapshot.children) {
                    saleSnapshot.getValue(SaleRecord::class.java)?.let(sales::add)
                }
                // Most recent sale first.
                sales.sortByDescending { it.timestamp }
                callback.onSalesLoaded(sales)
            }

            override fun onCancelled(error: DatabaseError) {
                callback.onSalesLoadFailed(error.message)
            }
        })
    }

    interface OnSalesLoadedListener {
        fun onSalesLoaded(sales: ArrayList<SaleRecord>)
        fun onSalesLoadFailed(errorMessage: String)
    }
}
