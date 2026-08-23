package com.example.medstocks.FirebaseOperations

import com.example.medstocks.Models.Medicine
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Streams the Medicines node. Callers keep the instance around and call [stop]
 * when their screen goes away, otherwise the realtime listener outlives it.
 */
class GetMedicinesFromDB {

    private var dbRef: DatabaseReference? = null
    private var listener: ValueEventListener? = null

    constructor()

    fun getMedicinesFromDB(callback: onMedicinesLoadedListener) {
        stop()

        val reference = FirebaseDatabase.getInstance().getReference("Medicines")
        val valueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val medicines = ArrayList<Medicine>()
                for (medicineSnapshot in snapshot.children) {
                    medicineSnapshot.getValue(Medicine::class.java)?.let(medicines::add)
                }
                callback.onMedicinesLoaded(medicines)
            }

            override fun onCancelled(error: DatabaseError) {
                callback.onMedicinesLoadFailed(error.message)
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

    interface onMedicinesLoadedListener {
        fun onMedicinesLoaded(medicines: ArrayList<Medicine>)
        fun onMedicinesLoadFailed(errorMessage: String)
    }
}
