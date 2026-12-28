package com.example.core.util

import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthRepositoryImpl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object AuthRepositoryProvider {
    val instance: AuthRepository by lazy {
        AuthRepositoryImpl(
            firebaseAuth = FirebaseAuth.getInstance(),
            firestore = FirebaseFirestore.getInstance()
        )
    }
}
