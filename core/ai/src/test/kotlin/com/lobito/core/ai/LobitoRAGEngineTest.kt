package com.lobito.core.ai

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.lobito.core.database.LobitoFact
import com.lobito.core.database.LobitoFactDao
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

// ── FakeLobitoFactDao ────────────────────────────────────────────────────────
// Implementación en memoria — sustituye Room sin necesitar SQLite nativo.
// clearAll() en @Before garantiza aislamiento total entre tests.
class FakeLobitoFactDao : LobitoFactDao {

    private val store = mutableListOf<LobitoFact>()

    override suspend fun insert(fact: LobitoFact) {
        store.add(fact)
    }

    // Simula FTS4 MATCH: divide por " OR " y busca substring en content
    override suspend fun search(query: String): List<LobitoFact> {
        val terms = query.split(" OR ").map { it.trim().lowercase() }
        return store.filter { fact ->
            terms.any { term -> fact.content.lowercase().contains(term) }
        }
    }

    override suspend fun getRecent(): List<LobitoFact> =
        store.reversed()

    override suspend fun getByTag(tag: String): List<LobitoFact> =
        store.filter { it.tags.contains(tag) }

    override suspend fun count(): Int = store.size

    override suspend fun clearAll() = store.clear()
}

// ── LobitoRAGEngineTest ──────────────────────────────────────────────────────
class LobitoRAGEngineTest {

    private lateinit var fakeDao: FakeLobitoFactDao
    private lateinit var engine: LobitoRAGEngine

    @Before
    fun setup() {
        // Context mockeado — nunca se usa porque testDao intercepta antes de db.factDao()
        val mockContext = mockk<Context>(relaxed = true)
        fakeDao = FakeLobitoFactDao()
        engine = LobitoRAGEngine(context = mockContext, testDao = fakeDao)
    }

    // ── Test 1 ────────────────────────────────────────────────────
    @Test
    fun `saveFact - incrementa el contador de hechos`() = runTest {
        assertThat(engine.getCount()).isEqualTo(0)
        engine.saveFact("Estoy construyendo Lobito AI Core en Kotlin")
        assertThat(engine.getCount()).isEqualTo(1)
    }

    // ── Test 2 ────────────────────────────────────────────────────
    @Test
    fun `getRecentFacts - devuelve hechos en orden inverso al guardado`() = runTest {
        engine.saveFact("Hecho A", source = "user")
        engine.saveFact("Hecho B", source = "user")
        val recents = engine.getRecentFacts(limit = 2)
        // getRecent devuelve reversed → B primero
        assertThat(recents.first().content).isEqualTo("Hecho B")
    }

    // ── Test 3 ────────────────────────────────────────────────────
    @Test
    fun `extractAndSave - patron explicito guarda con source=explicit y tag recordatorio`() = runTest {
        engine.extractAndSave("Recuerda que mi API key expira en diciembre")
        assertThat(fakeDao.count()).isEqualTo(1)
        val fact = fakeDao.getRecent().first()
        assertThat(fact.source).isEqualTo("explicit")
        assertThat(fact.tags).contains("recordatorio")
    }

    // ── Test 4 ────────────────────────────────────────────────────
    @Test
    fun `extractAndSave - patron me llamo guarda con tag identidad`() = runTest {
        engine.extractAndSave("Me llamo Richard y soy de Venezuela")
        assertThat(fakeDao.count()).isEqualTo(1)
        assertThat(fakeDao.getRecent().first().tags).isEqualTo("identidad")
    }

    // ── Test 5 ────────────────────────────────────────────────────
    @Test
    fun `extractAndSave - patron mi proyecto guarda con tag proyecto`() = runTest {
        engine.extractAndSave("Mi proyecto se llama LobitoAI y tiene SICP integrado")
        assertThat(fakeDao.count()).isEqualTo(1)
        assertThat(fakeDao.getRecent().first().tags).isEqualTo("proyecto")
    }

    // ── Test 6 ────────────────────────────────────────────────────
    @Test
    fun `extractAndSave - texto sin patron conocido no guarda nada`() = runTest {
        engine.extractAndSave("¿Qué temperatura hace en Caracas hoy?")
        assertThat(fakeDao.count()).isEqualTo(0)
    }

    // ── Test 7 ────────────────────────────────────────────────────
    @Test
    fun `buildMemoryContext - con hechos devuelve bloque MEMORIA SEMANTICA`() = runTest {
        engine.saveFact("trabajo en inteligencia artificial", tags = "trabajo")
        val ctx = engine.buildMemoryContext("trabajo inteligencia")
        assertThat(ctx).contains("MEMORIA SEMÁNTICA")
        assertThat(ctx).contains("•")
    }

    // ── Test 8 ────────────────────────────────────────────────────
    @Test
    fun `buildMemoryContext - sin hechos devuelve cadena vacia`() = runTest {
        // DB vacía + query sin keywords largas → retorna ""
        val ctx = engine.buildMemoryContext("a")
        assertThat(ctx).isEmpty()
    }

    // ── Test 9 ────────────────────────────────────────────────────
    @Test
    fun `tryDirectRecall - consulta de memoria devuelve texto con hechos`() = runTest {
        engine.saveFact("Me llamo Richard, desarrollador Android", tags = "identidad")
        val result = engine.tryDirectRecall("¿cómo me llamo?")
        assertThat(result).isNotNull()
        assertThat(result).contains("recuerdo")
    }

    // ── Test 10 ───────────────────────────────────────────────────
    @Test
    fun `tryDirectRecall - pregunta tecnica devuelve null`() = runTest {
        engine.saveFact("dato irrelevante")
        val result = engine.tryDirectRecall("¿Cómo implemento un ViewModel con Hilt?")
        assertThat(result).isNull()
    }
}
