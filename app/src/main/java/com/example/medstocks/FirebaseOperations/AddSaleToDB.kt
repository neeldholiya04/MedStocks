package com.example.medstocks.FirebaseOperations

import com.example.medstocks.Models.SaleRecord
import com.google.firebase.database.FirebaseDatabase

class AddSaleToDB {
    constructor()

    fun addSaleToDB(sale: SaleRecord) {
        val dbRef = FirebaseDatabase.getInstance().getReference("Sales")
        dbRef.child(sale.id).setValue(sale)
    }
}
