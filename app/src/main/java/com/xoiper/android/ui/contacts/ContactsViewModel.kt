package com.xoiper.android.ui.contacts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xoiper.android.core.contacts.ContactModel
import com.xoiper.android.core.contacts.ContactsRepository
import com.xoiper.android.core.sip.service.SipForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContactsUiState(
    val contacts: List<ContactModel> = emptyList(),
    val searchQuery: String = "",
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false
)

class ContactsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ContactsRepository(application)

    private val _uiState = MutableStateFlow(ContactsUiState(hasPermission = repository.hasPermission()))
    val uiState: StateFlow<ContactsUiState> = _uiState.asStateFlow()

    init {
        loadContacts()
    }

    fun onPermissionResult(isGranted: Boolean) {
        _uiState.update { it.copy(hasPermission = isGranted) }
        if (isGranted) {
            loadContacts()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadContacts(query)
    }

    fun loadContacts(query: String = _uiState.value.searchQuery) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val list = repository.getContacts(query)
            _uiState.update { it.copy(contacts = list, isLoading = false) }
        }
    }

    fun callContact(number: String) {
        if (number.isNotBlank()) {
            SipForegroundService.instance?.sipManager?.makeCall(number)
        }
    }
}
