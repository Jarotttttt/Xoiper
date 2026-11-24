package com.xoiper.android.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.data.repository.CallHistoryRepository
import com.xoiper.android.core.database.CallRecordEntity
import com.xoiper.android.core.database.CallType
import com.xoiper.android.core.database.XoiperDatabase
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
    ALL("ALL"),
    MISSED("MISSED"),
    INCOMING("INCOMING"),
    OUTGOING("OUTGOING");

    fun filter(calls: List<CallRecordEntity>): List<CallRecordEntity> {
        return when (this) {
            ALL -> calls
            MISSED -> calls.filter { it.type == CallType.MISSED }
            INCOMING -> calls.filter { it.type == CallType.INCOMING }
            OUTGOING -> calls.filter { it.type == CallType.OUTGOING }
        }
    }
}

data class HistoryUiState(
    val calls: List<CallRecordEntity> = emptyList(),
    val selectedFilter: HistoryFilter = HistoryFilter.ALL
) {
    val filteredCalls: List<CallRecordEntity>
        get() = selectedFilter.filter(calls)
}

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CallHistoryRepository(
        XoiperDatabase.getInstance(application).callDao()
    )

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        observeHistory()
    }

    private fun observeHistory() {
        viewModelScope.launch {
            repository.getAllCalls().collect { records ->
                _uiState.update { it.copy(calls = records) }
            }
        }
    }

    fun setFilter(filter: HistoryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun redial(number: String) {
        if (number.isNotBlank()) {
            SipForegroundService.instance?.sipManager?.makeCall(number)
        }
    }

    fun deleteCall(id: Long) {
        viewModelScope.launch {
            repository.deleteCall(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
