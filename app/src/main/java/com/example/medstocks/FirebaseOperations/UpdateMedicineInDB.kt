package com.example.medstocks.FirebaseOperations

import com.example.medstocks.Models.Medicine
import com.google.firebase.database.FirebaseDatabase

/** Overwrites a whole batch, used when a batch is edited. */
class UpdateMedicineInDB {
    constructor()

    fun updateMedicineInDB(medicine: Medicine) {
        val dbRef = FirebaseDatabase.getInstance().getReference("Medicines")
        dbRef.child(medicine.id).setValue(medicine)
    }
}
