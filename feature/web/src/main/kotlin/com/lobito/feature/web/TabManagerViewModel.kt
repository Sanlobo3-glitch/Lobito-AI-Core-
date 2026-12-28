package com.lobito.feature.web

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.*
import kotlinx.coroutines.*
import android.util.Log

@HiltViewModel
class TabManagerViewModel @Inject constructor(application: Application) : AndroidViewModel(application) {

    private val _liveTabs = MutableLiveData<MutableList<TabState>>(mutableListOf())
    val liveTabs: LiveData<MutableList<TabState>> = _liveTabs

    private val _activeTab = MutableLiveData<TabState?>()
    val activeTab: LiveData<TabState?> = _activeTab

    init {
        loadTabsState()
    }

    fun saveTabsState() {
        val tabsToSave = _liveTabs.value ?: return
        val activeId = _activeTab.value?.id
        viewModelScope.launch(Dispatchers.IO) {
            TabPersistenceManager.saveTabsState(getApplication(), tabsToSave, activeId)
        }
    }

    fun addNewTab(url: String, isIncognito: Boolean) {
        val newTab = TabState(
            id = "tab_${System.currentTimeMillis()}",
            url = url,
            title = "Cargando...",
            isIncognito = isIncognito,
            lastAccessed = System.currentTimeMillis()
        )
        val currentList = _liveTabs.value ?: mutableListOf()
        currentList.add(newTab)
        _liveTabs.value = currentList
        _activeTab.value = newTab
        saveTabsState()
    }

    fun removeTab(tabId: String) {
        val list = _liveTabs.value ?: return
        val wasActive = _activeTab.value?.id == tabId
        val newList = list.filter { it.id != tabId }.toMutableList()
        _liveTabs.value = newList
        if (wasActive) {
            _activeTab.value = newList.lastOrNull()
        }
        if (newList.isEmpty()) {
            addNewTab("https://www.google.com", false)
        } else {
            saveTabsState()
        }
    }

    fun setActiveTab(tabId: String) {
        val list = _liveTabs.value ?: return
        val index = list.indexOfFirst { it.id == tabId }
        if (index != -1) {
            val updatedTab = list[index].copy(lastAccessed = System.currentTimeMillis())
            list[index] = updatedTab
            if (_activeTab.value?.id != tabId) {
                _activeTab.value = updatedTab
                saveTabsState()
            }
        }
    }

    fun autoCleanupTabs(hoursThreshold: Int = 48) {
        val list = _liveTabs.value ?: return
        val thresholdMillis = hoursThreshold * 60 * 60 * 1000L
        val currentTime = System.currentTimeMillis()
        val newList = list.filter { tab ->
            val isOld = (currentTime - tab.lastAccessed) > thresholdMillis
            !isOld || tab.id == _activeTab.value?.id
        }.toMutableList()
        if (newList.size < list.size) {
            _liveTabs.value = newList
            saveTabsState()
            Log.d("LobitoAI", "Limpieza: Se cerraron ${list.size - newList.size} pestañas.")
        }
    }

    fun groupTabsByDomain() {
        val list = _liveTabs.value ?: return
        list.forEach { tab ->
            val domain = tab.url.removePrefix("https://").removePrefix("http://").split("/").firstOrNull()
            tab.groupTag = domain
        }
        _liveTabs.postValue(list)
        saveTabsState()
    }

    fun updateTabState(tabId: String, update: TabState.() -> TabState) {
        val list = _liveTabs.value?.toMutableList() ?: return
        val index = list.indexOfFirst { it.id == tabId }
        if (index != -1) {
            val updatedTab = list[index].update()
            list[index] = updatedTab
            _liveTabs.postValue(list)
            if (_activeTab.value?.id == tabId) {
                _activeTab.postValue(updatedTab)
            }
            saveTabsState()
        }
    }

    private fun loadTabsState() {
        viewModelScope.launch(Dispatchers.IO) {
            val (loadedList, activeTabId) = TabPersistenceManager.loadTabsState(getApplication())
            withContext(Dispatchers.Main) {
                if (loadedList.isNotEmpty()) {
                    val filteredList = loadedList.toMutableList()
                    _liveTabs.value = filteredList
                    _activeTab.value = filteredList.find { it.id == activeTabId } ?: filteredList.lastOrNull()
                } else {
                    addNewTab("https://www.google.com", false)
                }
            }
        }
    }
}
