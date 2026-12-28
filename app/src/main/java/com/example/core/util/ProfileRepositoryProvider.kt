package com.example.core.util

import com.example.data.repository.ProfileRepository
import com.example.data.repository.ProfileRepositoryImpl
import com.google.firebase.firestore.FirebaseFirestore

object ProfileRepositoryProvider {
    val instance: ProfileRepository by lazy {
        ProfileRepositoryImpl(
            firestore = FirebaseFirestore.getInstance()
        )
    }
}
