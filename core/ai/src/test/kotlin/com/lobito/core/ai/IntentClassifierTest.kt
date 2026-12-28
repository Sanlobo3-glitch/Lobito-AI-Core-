package com.lobito.core.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class IntentClassifierTest {

    @Test fun busca_en_internet_es_WEB_SEARCH() =
        assertEquals(IntentType.WEB_SEARCH, IntentClassifier.classify("busca en internet sobre kotlin"))

    @Test fun investiga_es_WEB_SEARCH() =
        assertEquals(IntentType.WEB_SEARCH, IntentClassifier.classify("investiga este tema"))

    @Test fun search_es_WEB_SEARCH() =
        assertEquals(IntentType.WEB_SEARCH, IntentClassifier.classify("search en google"))

    @Test fun clima_es_CLIMATE() =
        assertEquals(IntentType.CLIMATE, IntentClassifier.classify("clima en el municipio"))

    @Test fun lluvia_es_CLIMATE() =
        assertEquals(IntentType.CLIMATE, IntentClassifier.classify("hay lluvia en mi zona"))

    @Test fun sicp_es_CLIMATE() =
        assertEquals(IntentType.CLIMATE, IntentClassifier.classify("datos sicp del municipio"))

    @Test fun implementa_es_CODE() =
        assertEquals(IntentType.CODE, IntentClassifier.classify("implementa esto en kotlin"))

    @Test fun gradle_es_CODE() =
        assertEquals(IntentType.CODE, IntentClassifier.classify("error en gradle al compilar"))

    @Test fun activity_es_CODE() =
        assertEquals(IntentType.CODE, IntentClassifier.classify("activity con viewmodel"))

    @Test fun explica_es_EXPLAIN() =
        assertEquals(IntentType.EXPLAIN, IntentClassifier.classify("explica el ciclo de vida"))

    @Test fun diferencia_entre_es_EXPLAIN() =
        assertEquals(IntentType.EXPLAIN, IntentClassifier.classify("diferencia entre flow y livedata"))

    @Test fun analiza_es_ANALYZE() =
        assertEquals(IntentType.ANALYZE, IntentClassifier.classify("analiza este texto"))

    @Test fun compara_es_ANALYZE() =
        assertEquals(IntentType.ANALYZE, IntentClassifier.classify("compara estas dos opciones"))

    @Test fun redacta_es_WRITE() =
        assertEquals(IntentType.WRITE, IntentClassifier.classify("redacta un informe"))

    @Test fun dispositivo_es_SYSTEM_STATUS() =
        assertEquals(IntentType.SYSTEM_STATUS, IntentClassifier.classify("estado del dispositivo"))

    @Test fun amenaza_es_SECURITY() =
        assertEquals(IntentType.SECURITY, IntentClassifier.classify("hay una amenaza de malware"))

    @Test fun phishing_es_SECURITY() =
        assertEquals(IntentType.SECURITY, IntentClassifier.classify("posible phishing detectado"))

    @Test fun abre_url_es_NAVIGATION() =
        assertEquals(IntentType.NAVIGATION, IntentClassifier.classify("abre la url de google"))

    @Test fun texto_generico_es_GENERAL() =
        assertEquals(IntentType.GENERAL, IntentClassifier.classify("hola como estas"))

    @Test fun texto_vacio_es_GENERAL() =
        assertEquals(IntentType.GENERAL, IntentClassifier.classify(""))
}
