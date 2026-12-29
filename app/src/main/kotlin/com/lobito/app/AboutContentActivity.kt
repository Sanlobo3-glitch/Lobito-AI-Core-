package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AboutContentActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val contentType = intent.getStringExtra("CONTENT_TYPE") ?: ""
        var title = "Documento"
        var body = "Cargando..."

        when (contentType) {

            "AGREEMENT" -> {
                title = "Acuerdo de Usuario"
                body = """
LOBITO AI CORE — ACUERDO DE USUARIO FINAL
Versión 2.0.1 | Arquitectura Semicolumnar
Fecha de vigencia: Mayo 2025

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

Al compilar, instalar o ejecutar Lobito AI Core usted acepta
íntegramente los presentes términos. Si no los acepta, no
utilice esta aplicación.

1. NATURALEZA Y LICENCIA
────────────────────────
Lobito AI Core es un Hub de Inteligencia Artificial modular
para Android, desarrollado individualmente con fines
comerciales y de investigación. Se otorga una licencia
personal, privada y no transferible para uso en el
dispositivo donde fue compilado. Queda expresamente prohibida
su redistribución, sublicencia, ingeniería inversa con
propósitos maliciosos o comercialización no autorizada.

2. CAPACIDADES DEL SISTEMA
────────────────────────────
Al aceptar este acuerdo, usted conoce y consiente que
Lobito AI Core incluye los siguientes módulos activos:

  2.1 MÓDULO DE CHAT IA (feature:chat)
      Procesamiento de conversaciones mediante modelos
      Gemini 2.5 Flash y Gemini 3. Los mensajes se envían
      a los servidores de Google Generative Language API.

  2.2 MÓDULO SICP — SISTEMA INTELIGENTE CLIMA-PRODUCCIÓN
      Motor de monitoreo climático-agrícola con cobertura
      de 335 municipios en Venezuela y Colombia. Incluye:
      • SicpWatchdogService: servicio en primer plano.
      • SicpGeofence: zonas de riesgo basadas en GPS.
      • ClimaActivity: geocodificación y elevación.
      • Notificaciones push de alerta de riesgo climático.
      • Integración con Puter.js como motor IA secundario.

  2.3 MÓDULO NAVEGADOR (feature:web)
      Navegador web completo con bloqueador de anuncios
      y rastreadores, Modo Fantasma, inyector de modo
      oscuro, lector de páginas web, descarga de archivos
      y Modo Cinema.

  2.4 SENSORES DEL SISTEMA (system:sensors)
      La aplicación opera sensores internos mientras está
      activa:
      • ClipboardSensor: detecta cambios en el portapapeles
        y procesa el contenido para el motor cognitivo local.
      • AppUsageSensor: monitorea apps en primer plano via
        UsageStatsManager.
      • NetworkSensor: supervisa el estado de red.
      • ScreenSensor: detecta encendido/apagado de pantalla.
      • WebPageSensor: captura texto de páginas web abiertas
        en el navegador integrado.

  2.5 MÓDULO COGNITIVO (core:ai)
      Motor de análisis de comportamiento, memoria de usuario,
      planificador de agentes, ciclo cognitivo y motor de
      decisiones que operan localmente.

  2.6 MÓDULO RESOLVR (feature:resolvr)
      Sistema de análisis de casos con historial persistente
      en base de datos Room local.

  2.7 ANÁLISIS DE IMÁGENES
      Procesamiento multimodal de imágenes via Gemini API.

  2.8 VOZ Y TTS
      Síntesis y reconocimiento de voz configurable.

3. REQUISITOS DEL SISTEMA
──────────────────────────
  • Android SDK mínimo: 26 | Target SDK: 34
  • Compilación con Gradle 8.9 y Kotlin
  • Entorno de compilación: Termux sobre Android
  • Modelos autorizados: gemini-2.5-flash,
    gemini-3-flash-preview (no modificar sin autorización)

4. PERMISOS REQUERIDOS
───────────────────────
  INTERNET, ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION,
  FOREGROUND_SERVICE, READ_EXTERNAL_STORAGE,
  WRITE_EXTERNAL_STORAGE, CAMERA, RECORD_AUDIO,
  PACKAGE_USAGE_STATS, RECEIVE_BOOT_COMPLETED,
  POST_NOTIFICATIONS

5. RESTRICCIONES DE USO
────────────────────────
El usuario se compromete a no usar la aplicación para
actividades ilegales, extraer credenciales internas,
modificar el sistema de agentes con fines maliciosos, ni
distribuir versiones que eliminen estas políticas.

6. ACTUALIZACIONES
───────────────────
El desarrollador puede modificar estos términos en futuras
versiones. El uso continuado implica aceptación.
                """.trimIndent()
            }

            "PRIVACY" -> {
                title = "Política de Privacidad"
                body = """
POLÍTICA DE PRIVACIDAD — LOBITO AI CORE
Versión 2.0.1 | Fecha de vigencia: Mayo 2025

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

1. DATOS PROCESADOS LOCALMENTE (sin envío externo)
────────────────────────────────────────────────────
Los siguientes datos se procesan SOLO en el dispositivo y
NO se transmiten a servidores del desarrollador:
  • Historial de chat (base de datos Room local)
  • Perfil de usuario: nombre, foto, biografía
  • Bookmarks, historial de navegación, sitios favoritos
  • Configuraciones SICP: parámetros climáticos, zonas
  • Memoria conductual y cognitiva del agente local
  • Proyectos y sesiones de ResolvR
  • Contenido del ClipboardSensor (procesado en memoria,
    no almacenado de forma persistente)
  • Estadísticas de uso de apps (AppUsageSensor, en memoria)

2. DATOS ENVIADOS A SERVICIOS EXTERNOS
────────────────────────────────────────
  2.1 GOOGLE GENERATIVE LANGUAGE API (Gemini)
      Datos: prompts de chat, imágenes, contexto de sesión.
      Política: https://policies.google.com/privacy

  2.2 PUTER.JS (motor IA secundario en SICP)
      Datos: consultas de análisis climático-agrícola.
      CDN: https://js.puter.com/v2/

  2.3 OPEN-METEO API (datos climáticos SICP)
      Datos: coordenadas GPS para consulta de clima.

  2.4 NOMINATIM / OPENSTREETMAP (geocodificación)
      Datos: coordenadas para geocodificación inversa.

3. ALMACENAMIENTO Y SEGURIDAD
──────────────────────────────
  • Base de datos Room: almacenamiento interno privado
    (MODE_PRIVATE).
  • Preferencias: SharedPreferences con MODE_PRIVATE.
  • Las claves de API del usuario se guardan en
    SharedPreferences cifrado del dispositivo.
  NOTA: La base de datos Room utiliza cifrado solo si
  SQLCipher está integrado. Se recomienda no almacenar
  datos extremadamente sensibles en el historial de chat.

4. SENSORES Y MONITOREO — INFORMACIÓN DETALLADA
─────────────────────────────────────────────────
  • ClipboardSensor: Lee cambios en el portapapeles para
    contextualizar respuestas del motor cognitivo. El
    contenido NO se almacena de forma persistente ni se
    envía a servidores externos.

  • AppUsageSensor: Consulta estadísticas de uso de apps
    (UsageStatsManager) para contextualización del asistente.
    Requiere permiso PACKAGE_USAGE_STATS.

  • WebPageSensor: Captura el contenido textual de páginas
    web abiertas en el navegador integrado para respuestas
    IA contextuales. El contenido no se transmite fuera
    del dispositivo.

5. RETENCIÓN Y ELIMINACIÓN
────────────────────────────
  • El usuario puede eliminar sesiones y mensajes desde
    la interfaz de chat.
  • La desinstalación elimina todos los datos locales.
  • Los datos enviados a Google Gemini API están sujetos
    a la política de retención de Google AI.

6. MENORES DE EDAD
───────────────────
Esta aplicación no está destinada a menores de 13 años.
No se recopilan intencionalmente datos de menores.
                """.trimIndent()
            }

            "DISCLAIMER" -> {
                title = "Descargo de Responsabilidad"
                body = """
DESCARGO DE RESPONSABILIDAD — LOBITO AI CORE
Versión 2.0.1 | Fecha de vigencia: Mayo 2025

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

LÉALO COMPLETAMENTE ANTES DE USAR LA APLICACIÓN.

1. ⚠️  ADVERTENCIA SOBRE RESPUESTAS DE IA
───────────────────────────────────────────
Todas las respuestas generadas por los motores de IA
integrados (Gemini, Puter.js, motor cognitivo local) son:

  • ESTIMACIONES PROBABILÍSTICAS, no verdades absolutas.
  • Susceptibles de errores, sesgos o información
    desactualizada (alucinaciones de IA).
  • No validadas por profesionales certificados.

⚠️  EL USUARIO DEBE REVISAR, VERIFICAR Y CONTRASTAR
TODA RESPUESTA DE IA CON FUENTES AUTORIZADAS ANTES
DE TOMAR CUALQUIER DECISIÓN.

2. MÓDULO SICP — ANÁLISIS CLIMÁTICO Y AGRÍCOLA
────────────────────────────────────────────────
Las estimaciones de riesgo del SICP son ORIENTATIVAS.

  • No reemplazan el criterio de ingenieros agrónomos,
    meteorólogos certificados ni organismos oficiales
    como el INAMEH (Venezuela) o el IDEAM (Colombia).
  • Las predicciones dependen de servicios de terceros
    y pueden contener inexactitudes.
  • Las alertas automáticas pueden producir falsos
    positivos o negativos.
  • El desarrollador NO se hace responsable de pérdidas
    agrícolas tomadas con base exclusiva en el SICP.

3. MÓDULO DE CHAT IA
─────────────────────
  • No use el asistente para decisiones médicas, legales,
    financieras o de emergencia.
  • En emergencias, contacte siempre a servicios oficiales.
  • El desarrollador no se responsabiliza por daños
    derivados del uso de las respuestas generadas por IA.

4. MÓDULO NAVEGADOR WEB
────────────────────────
  • El contenido de los sitios visitados es responsabilidad
    de sus autores, no del desarrollador.
  • El bloqueador de rastreadores puede no ser 100% efectivo.
  • El modo fantasma no garantiza anonimato a nivel de red.

5. SENSORES DEL SISTEMA
────────────────────────
  • El ClipboardSensor lee el portapapeles activamente.
    No copie contraseñas o datos sensibles mientras la
    app esté activa si prefiere máxima confidencialidad.
  • Los sensores pueden aumentar el consumo de batería.

6. DISPONIBILIDAD DEL SERVICIO
────────────────────────────────
  • El funcionamiento de los módulos IA depende de la
    disponibilidad de Google Generative Language API
    y Puter.js. El desarrollador no garantiza disponibilidad
    continua del servicio.

7. ⚠️  CLAVES DE API
─────────────────────
Las claves de API integradas tienen cuotas limitadas.
Se recomienda configurar su propia clave de Gemini API
en Configuración para uso estable. El desarrollador
no se responsabiliza del agotamiento de cuotas.

8. EXENCIÓN GENERAL
────────────────────
ESTE SOFTWARE SE PROPORCIONA "TAL CUAL", SIN GARANTÍA
DE NINGÚN TIPO. EN NINGÚN CASO EL DESARROLLADOR SERÁ
RESPONSABLE POR DAÑOS DIRECTOS O CONSECUENTES DERIVADOS
DEL USO DE ESTA APLICACIÓN.
                """.trimIndent()
            }

            "UPDATES" -> {
                title = "Control de Actualizaciones"
                body = """
SISTEMA DE ACTUALIZACIONES — LOBITO AI CORE
Versión del Ecosistema: 2.0.1 Semicolumnar
Versión del Código Base: 2

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

[ESTADO DEL SISTEMA]
  Arquitectura: Semicolumnar Core (multi-módulo Gradle)
  Módulos: :app, :core:utils, :core:ui, :core:network,
  :core:database, :core:ai, :feature:chat, :feature:web,
  :feature:clima (SICP), :feature:resolvr
  Estado: BUILD SUCCESSFUL
  Entorno: Termux / Android SDK 34 / Gradle 8.9

[CAMBIOS EN VERSIÓN 2.0.1]
  ✓ Interfaz oscura premium nativa integrada
  ✓ Logo oficial con aura de luna actualizado
  ✓ Enrutamiento dinámico para documentos legales
  ✓ Remoción de módulo de alertas emergentes heredadas
  ✓ Motor híbrido SICP: Puter.js + Gemini (paralelo,
    cascada y solo-Gemini)
  ✓ SicpWatchdogService con 4 canales de notificación
  ✓ Geocodificación Nominatim con fallback de elevación
  ✓ Fix: geocoding hardcodeado "Bogotá" eliminado
  ✓ Fix: URL duplicada /v1beta/ en Gemini corregida
  ✓ Fix: locale TTS lee configuración del usuario
  ✓ Políticas expandidas con cobertura real de módulos

[MODELOS DE IA AUTORIZADOS]
  gemini-2.5-flash  — Chat principal y análisis
  gemini-3-flash-preview — Consultas avanzadas SICP
  NOTA: No modificar sin autorización del desarrollador.

[VERIFICACIÓN DE INTEGRIDAD]
  Sistema sincronizado con rama estable de producción.
  No se requieren parches adicionales.
  Sistema protegido y al día.

[MEJORAS PLANIFICADAS]
  • Cifrado SQLCipher para base de datos Room
  • Migración API_KEY a secrets.properties / Keystore
  • Panel de control de sensores (on/off individual)
  • Soporte offline extendido para análisis SICP
                """.trimIndent()
            }

        }

        setContent {
            LobitoTheme(darkTheme = true) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    IconButton(onClick = { finish() }, modifier = Modifier.align(Alignment.CenterStart)) {
                        Icon(
                            painter = painterResource(android.R.drawable.ic_menu_revert),
                            contentDescription = "Regresar",
                            tint = Color.White
                        )
                    }
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LobitoColors.BlackSoft)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Text(body, color = LobitoColors.GrayEEE, fontSize = 16.sp, lineHeight = 21.sp)
                }
            }
                    }
        }
    }
}
