package com.example.medstocks.FirebaseOperations

import com.google.firebase.database.FirebaseDatabase

class DeleteMedicineFromDB {
    constructor()

    fun deleteMedicineFromDB(medicineId: String) {
        val dbRef = FirebaseDatabase.getInstance().getReference("Medicines")
        dbRef.child(medicineId).removeValue()
    }
}