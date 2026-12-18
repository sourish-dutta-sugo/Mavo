package com.mavo.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mavo.app.data.AppDatabase
import com.mavo.app.data.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardHeaderState(
    val fyLabel: String = "2025-26",
    val businessName: String = "",
    val gstin: String = ""
)

enum class SearchContext {
    DASHBOARD,
    VOUCHERS,
    PARTIES,
    SETTINGS
}

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    // Lazy: must not open the database before AppViewModel has initialized it.
    private val repository by lazy { AppRepository(AppDatabase.getDatabase(application)) }


    val headerState: StateFlow<DashboardHeaderState> = repository.profile
        .map { profile ->
            DashboardHeaderState(
                fyLabel = profile?.fyLabel?.takeIf { it.isNotBlank() } ?: "2025-26",
                businessName = profile?.businessName.orEmpty(),
                gstin = profile?.gstin.orEmpty()
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardHeaderState()
        )

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchContext = MutableStateFlow(SearchContext.DASHBOARD)
    val searchContext: StateFlow<SearchContext> = _searchContext.asStateFlow()

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) {
            _searchQuery.value = ""
        }
    }

    fun setSearchContext(context: SearchContext) {
        _searchContext.value = context
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }
}
