package com.xoiper.android.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

@Entity(tableName = "call_records")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val remoteNumber: String,
    val remoteName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0,
    val type: CallType
) {
    val formattedDuration: String
        get() {
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
}
