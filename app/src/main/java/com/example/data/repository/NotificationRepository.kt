package com.example.data.repository

import com.example.domain.model.Notification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun observeNotifications(limit: Int = 30): Flow<List<Notification>>
    fun observeUnreadCount(): Flow<Int>
    suspend fun markAsRead(notificationId: String): Result<Unit>
    suspend fun markAllAsRead(): Result<Unit>
    suspend fun createNotification(notification: Notification): Result<Unit>
    suspend fun loadOlderNotifications(beforeCreatedAt: Long, limit: Int = 30): Result<List<Notification>>
}
