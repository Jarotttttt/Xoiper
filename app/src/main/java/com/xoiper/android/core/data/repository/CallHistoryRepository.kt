package com.xoiper.android.core.data.repository

import com.xoiper.android.core.database.CallDao
import com.xoiper.android.core.database.CallRecordEntity
import com.xoiper.android.core.database.CallType
import kotlinx.coroutines.flow.Flow

class CallHistoryRepository(private val callDao: CallDao) {

    fun getAllCalls(): Flow<List<CallRecordEntity>> = callDao.getAllCalls()

    fun getCallsByType(type: CallType): Flow<List<CallRecordEntity>> = callDao.getCallsByType(type)

    suspend fun logCall(
        remoteNumber: String,
        remoteName: String? = null,
        durationSeconds: Long = 0,
        type: CallType
    ): Long {
        val record = CallRecordEntity(
            remoteNumber = remoteNumber,
            remoteName = remoteName,
            timestamp = System.currentTimeMillis(),
            durationSeconds = durationSeconds,
            type = type
        )
        return callDao.insertCall(record)
    }

    suspend fun deleteCall(id: Long) = callDao.deleteCall(id)

    suspend fun clearHistory() = callDao.clearHistory()
}
