package com.lobito.feature.web

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.core.database.BlockedDomainDao
import com.lobito.core.database.BlockedDomainEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProtectionManagerViewModel @Inject constructor(
    private val blockedDomainDao: BlockedDomainDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _domains   = MutableStateFlow<List<BlockedDomainEntity>>(emptyList())
    val domains: StateFlow<List<BlockedDomainEntity>> = _domains.asStateFlow()

    private val _preyCount = MutableStateFlow(0)
    val preyCount: StateFlow<Int> = _preyCount.asStateFlow()

    init {
        // Flow reactivo — domains y contador se actualizan juntos
        viewModelScope.launch {
            blockedDomainDao.getAllFlow()
                .catch { _domains.value = emptyList() }
                .collect { list ->
                    _domains.value   = list
                    _preyCount.value = list.sumOf { it.blockCount }
                }
        }
    }

    fun loadDomains() {
        // onResume — el flow ya es reactivo, solo forzamos recolección
        viewModelScope.launch(Dispatchers.IO) {
            val list = blockedDomainDao.getAll()
            _domains.value   = list
            _preyCount.value = list.sumOf { it.blockCount }
        }
    }

    fun deleteDomain(domain: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = blockedDomainDao.getByDomain(domain)
            if (entity != null) blockedDomainDao.delete(entity)
        }
    }

    fun clearAll() {
        viewModelScope.launch(Dispatchers.IO) {
            blockedDomainDao.deleteAll()
        }
    }
}
