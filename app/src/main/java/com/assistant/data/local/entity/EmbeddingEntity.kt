package com.assistant.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing vector embeddings for semantic search
 */
@Entity(tableName = "embeddings")
data class EmbeddingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sourceType: String, // CALENDAR, CONTACTS, NOTES, etc.
    val sourceId: String, // ID of the source item
    val content: String, // Original text content
    val embeddingBlob: ByteArray, // Serialized float array
    val timestamp: Long = System.currentTimeMillis(),
    val metadata: String? = null // JSON metadata
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EmbeddingEntity

        if (id != other.id) return false
        if (sourceType != other.sourceType) return false
        if (sourceId != other.sourceId) return false
        if (content != other.content) return false
        if (!embeddingBlob.contentEquals(other.embeddingBlob)) return false
        if (timestamp != other.timestamp) return false
        if (metadata != other.metadata) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + sourceType.hashCode()
        result = 31 * result + sourceId.hashCode()
        result = 31 * result + content.hashCode()
        result = 31 * result + embeddingBlob.contentHashCode()
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + (metadata?.hashCode() ?: 0)
        return result
    }
}

/**
 * Helper to convert float array to byte array
 */
fun FloatArray.toByteArray(): ByteArray {
    val bytes = ByteArray(this.size * 4)
    for (i in this.indices) {
        val bits = this[i].toBits()
        bytes[i * 4] = (bits shr 24).toByte()
        bytes[i * 4 + 1] = (bits shr 16).toByte()
        bytes[i * 4 + 2] = (bits shr 8).toByte()
        bytes[i * 4 + 3] = bits.toByte()
    }
    return bytes
}

/**
 * Helper to convert byte array back to float array
 */
fun ByteArray.toFloatArray(): FloatArray {
    val floats = FloatArray(this.size / 4)
    for (i in floats.indices) {
        val bits = ((this[i * 4].toInt() and 0xFF) shl 24) or
                ((this[i * 4 + 1].toInt() and 0xFF) shl 16) or
                ((this[i * 4 + 2].toInt() and 0xFF) shl 8) or
                (this[i * 4 + 3].toInt() and 0xFF)
        floats[i] = Float.fromBits(bits)
    }
    return floats
}

