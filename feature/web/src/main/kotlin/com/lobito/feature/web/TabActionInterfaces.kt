package com.lobito.feature.web
                                                                            
/**
 * Interfaces usadas para comunicar eventos de la cuadrícula de pestañas (RecyclerView) 
 * a la actividad principal (WebViewActivity o TabManagerActivity).
 */
                                                                            
interface TabManagerActionListener {
    fun onTabSelected(tabState: TabState)
    fun onTabClosed(tabState: TabState)
}
                                                                            
interface TabOldActionListener {
    fun onTabClicked(tabId: String)
    fun onCloseClicked(tabId: String)
    fun onAddNewTabClicked()
}
