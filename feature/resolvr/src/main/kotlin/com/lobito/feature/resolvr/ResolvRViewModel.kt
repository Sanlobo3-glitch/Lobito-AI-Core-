package com.lobito.feature.resolvr

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lobito.core.database.CaseDao
import com.lobito.core.database.XpDao
import com.lobito.core.database.XpEventEntity
import com.lobito.core.database.CaseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ResolvRViewModel @Inject constructor(
    application: Application,
    private val caseDao: CaseDao,
    private val xpDao: XpDao
) : AndroidViewModel(application) {

    private val _casesState = MutableStateFlow<List<CaseEntity>>(emptyList())
    val casesState: StateFlow<List<CaseEntity>> = _casesState.asStateFlow()

    private val _totalXP = MutableStateFlow(0)
    val totalXP: StateFlow<Int> = _totalXP.asStateFlow()

    private val _levelInfo = MutableStateFlow(LevelSystem.calculate(0))
    val levelInfo: StateFlow<LevelSystem.LevelInfo> = _levelInfo.asStateFlow()

    private val _levelUpEvent = MutableStateFlow<Int?>(null)
    val levelUpEvent: StateFlow<Int?> = _levelUpEvent.asStateFlow()

    private val _isDemoInserted = MutableStateFlow(false)

    fun loadCasesForSession(sessionId: String) {
        viewModelScope.launch {
            caseDao.getCasesBySession(sessionId).collect { list ->
                _casesState.value = list
                val newXP = list.sumOf { LevelSystem.xpForRisk(it.riskLevel) }
                val oldLevel = _levelInfo.value.level
                _totalXP.value = newXP
                val newLevelInfo = LevelSystem.calculate(newXP)
                _levelInfo.value = newLevelInfo
                if (newLevelInfo.level > oldLevel && oldLevel > 0) {
                    _levelUpEvent.value = newLevelInfo.level
                }
                // Insertar casos demo solo si la sesión está vacía — una sola vez
                if (list.isEmpty() && !_isDemoInserted.value) {
                    _isDemoInserted.value = true
                    insertDemoCases(sessionId)
                }
            }
        }
    }

    // xpForRisk delegado a LevelSystem.xpForRisk()

    private suspend fun insertDemoCases(sessionId: String) {
        caseDao.insertCase(CaseEntity(
            sessionId = sessionId,
            title = "Mi casero se niega a devolver el depósito",
            diagnosis = "Retención indebida de fondos contractuales sin justificación de daños ni reparaciones en los tiempos estipulados por la ley de arrendamientos.",
            recommendation = "1. Emitir carta notarial de requerimiento formal.\n2. Compilar bitácora fotográfica de entrega del inmueble con testigos.\n3. Escalar a conciliación civil si no hay respuesta en 7 días.",
            riskLevel = "Alto"
        ))
        caseDao.insertCase(CaseEntity(
            sessionId = sessionId,
            title = "Deuda en tarjeta de crédito al 45% interés",
            diagnosis = "Análisis de riesgo financiero por interés compuesto usurario cercano a la tasa de usura del mercado, impactando el flujo de caja operativo.",
            recommendation = "1. Aplicar método Avalancha pagando el mínimo en otras y el máximo en esta.\n2. Solicitar compra de cartera con banco competidor a tasa menor del 22%.\n3. Suspender transacciones de consumo corriente.",
            riskLevel = "Crítico"
        ))
    }

    fun insertNewCase(
        title: String,
        diagnosis: String,
        recommendation: String,
        riskLevel: String,
        sessionId: String
    ) {
        viewModelScope.launch {
            val newCase = CaseEntity(
                sessionId = sessionId,
                title = title,
                diagnosis = diagnosis,
                recommendation = recommendation,
                riskLevel = riskLevel
            )
            caseDao.insertCase(newCase)
        }
    }

    fun registerCaseXp(riskLevel: String, sessionId: String) {
        viewModelScope.launch {
            xpDao.insertXpEvent(XpEventEntity(
                sessionId = sessionId,
                xpAmount = LevelSystem.xpForRisk(riskLevel),
                reason = "case_resolved"
            ))
        }
    }

    fun clearLevelUpEvent() { _levelUpEvent.value = null }

    fun deleteCase(caseId: Long) {
        viewModelScope.launch {
            caseDao.deleteCaseById(caseId)
        }
    }
}
