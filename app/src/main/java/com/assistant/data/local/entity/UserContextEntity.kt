package com.assistant.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing user context data (notes, custom data)
 */
@Entity(tableName = "user_context")
data class UserContextEntity(
    @PrimaryKey
    val id: String,
    val type: String, // NOTE, CUSTOM, etc.
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis(),
    val metadata: String? = null,
    val tags: String? = null // Comma-separated tags
)

