package com.example.core.util

import com.example.data.repository.PostRepository
import com.example.data.repository.PostRepositoryImpl
import com.google.firebase.firestore.FirebaseFirestore

object PostRepositoryProvider {
    val instance: PostRepository by lazy {
        PostRepositoryImpl(FirebaseFirestore.getInstance())
    }
}
