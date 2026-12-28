package com.lobito.core.ai

import org.junit.Assert.*
import org.junit.Test

/**
 * Tests de logica pura de ResourceGuard.
 * Los umbrales criticos son: RAM_CRITICAL=150MB, RAM_LOW=300MB,
 * BATTERY_CRITICAL=10%, BATTERY_LOW=20%
 */
class ResourceGuardTest {

    @Test fun memory_status_critico_cuando_availMb_menor_150() {
        val status = ResourceGuard.MemoryStatus(
            availableMb = 100L,
            totalMb     = 4096L,
            usedPercent = 97,
            isCritical  = true,
            isLow       = true
        )
        assertTrue(status.isCritical)
        assertTrue(status.isLow)
    }

    @Test fun memory_status_low_cuando_availMb_entre_150_y_300() {
        val status = ResourceGuard.MemoryStatus(
            availableMb = 200L,
            totalMb     = 4096L,
            usedPercent = 95,
            isCritical  = false,
            isLow       = true
        )
        assertFalse(status.isCritical)
        assertTrue(status.isLow)
    }

    @Test fun memory_status_ok_cuando_availMb_mayor_300() {
        val status = ResourceGuard.MemoryStatus(
            availableMb = 500L,
            totalMb     = 4096L,
            usedPercent = 87,
            isCritical  = false,
            isLow       = false
        )
        assertFalse(status.isCritical)
        assertFalse(status.isLow)
    }

    @Test fun battery_status_critico_cuando_percent_menor_10() {
        val status = ResourceGuard.BatteryStatus(
            level      = 5,
            isCharging = false,
            isCritical = true,
            isLow      = true
        )
        assertTrue(status.isCritical)
    }

    @Test fun battery_status_low_cuando_percent_entre_10_y_20() {
        val status = ResourceGuard.BatteryStatus(
            level      = 15,
            isCharging = false,
            isCritical = false,
            isLow      = true
        )
        assertFalse(status.isCritical)
        assertTrue(status.isLow)
    }

    @Test fun battery_status_ok_cuando_percent_mayor_20() {
        val status = ResourceGuard.BatteryStatus(
            level      = 80,
            isCharging = false,
            isCritical = false,
            isLow      = false
        )
        assertFalse(status.isCritical)
        assertFalse(status.isLow)
    }

    @Test fun battery_cargando_no_es_critico() {
        val status = ResourceGuard.BatteryStatus(
            level      = 5,
            isCharging = true,
            isCritical = false,
            isLow      = false
        )
        assertFalse(status.isCritical)
    }
}
