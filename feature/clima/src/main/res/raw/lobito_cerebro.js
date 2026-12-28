// ═══════════════════════════════════════════════════════════════
// LOBITO CEREBRO JS — Motor Puter.js
// Se inyecta en un WebView oculto desde PuterBridge.kt
// ═══════════════════════════════════════════════════════════════

const LobitoCerebro = {

    // ── Memoria a corto plazo (sesión) ──────────────────────
    memoria: [],
    MAX_MEMORIA: 8,

    // ── Agregar contexto de conversación ───────────────────
    recordar(rol, texto) {
        this.memoria.push({ role: rol, content: texto });
        if (this.memoria.length > this.MAX_MEMORIA) {
            this.memoria.shift(); // FIFO: descartar el más antiguo
        }
    },

    // ── Generar prompt enriquecido con contexto SICP ───────
    generarPrompt(input, telemetria) {
        const ctx = telemetria
            ? `[CONTEXTO SICP] ${telemetria}`
            : "";
        return `${ctx}\n\n${input}`.trim();
    },

    // ── Consulta rápida a Puter.js ─────────────────────────
    async consultarRapido(input, telemetria, requestId) {
        try {
            const prompt = this.generarPrompt(input, telemetria);
            this.recordar("user", prompt);

            // System prompt conciso para respuestas cortas
            const mensajes = [
                {
                    role: "system",
                    content: "Eres Lobito, copiloto agrícola. Responde en máximo 2 oraciones. " +
                             "Técnico, directo, accionable. Sin saludos."
                },
                ...this.memoria
            ];

            const respuesta = await puter.ai.chat(mensajes);
            const texto = respuesta?.message?.content || respuesta?.toString() || "Sin respuesta";

            this.recordar("assistant", texto);

            // Enviar resultado de vuelta a Kotlin
            LobitoAndroid.onPuterResponse(requestId, texto, false);

        } catch (error) {
            console.error("Puter error:", error);
            LobitoAndroid.onPuterResponse(requestId, "", true);
        }
    },

    // ── Análisis de pantalla / contexto UI ─────────────────
    async analizarContexto(textoUI, requestId) {
        try {
            const prompt = `Analiza este contexto de app Android y devuelve JSON válido:
"${textoUI.substring(0, 800)}"

Formato requerido (solo JSON, sin markdown):
{"app":"nombre","intencion":"que quiere el usuario","accion":"sugerida","riesgo":"ninguno|bajo|alto"}`;

            const respuesta = await puter.ai.chat(prompt);
            const texto = respuesta?.message?.content || "{}";

            // Limpiar posibles bloques markdown del JSON
            const jsonLimpio = texto.replace(/```json|```/g, "").trim();
            LobitoAndroid.onPuterContexto(requestId, jsonLimpio);

        } catch (error) {
            LobitoAndroid.onPuterContexto(requestId, "{}");
        }
    },

    // ── Fusionar respuesta rápida + profunda ────────────────
    async fusionar(rapida, profunda, requestId) {
        try {
            if (!rapida || rapida.length < 10) {
                LobitoAndroid.onPuterFusion(requestId, profunda);
                return;
            }
            if (!profunda || profunda.length < 10) {
                LobitoAndroid.onPuterFusion(requestId, rapida);
                return;
            }

            const prompt = `Tienes dos análisis del mismo terreno agrícola.
Análisis 1 (rápido): "${rapida}"
Análisis 2 (profundo): "${profunda}"

Crea UNA respuesta final de máximo 3 oraciones que combine lo mejor de ambos.
Sin repetir datos. Directo y accionable.`;

            const fusion = await puter.ai.chat(prompt);
            const texto = fusion?.message?.content || profunda;
            LobitoAndroid.onPuterFusion(requestId, texto);

        } catch (error) {
            LobitoAndroid.onPuterFusion(requestId, profunda || rapida);
        }
    },

    // ── Aprendizaje: analizar error y mejorar ───────────────
    async aprender(input, resultado, requestId) {
        try {
            const prompt = `El sistema SICP procesó esto:
Entrada: "${input}"
Resultado: "${resultado}"

¿Fue útil esta respuesta para un productor agrícola latinoamericano?
Devuelve JSON: {"util":true/false,"mejora":"texto de mejora si aplica","categoria":"clima|elevacion|cultivo|general"}`;

            const analisis = await puter.ai.chat(prompt);
            const texto = analisis?.message?.content || "{}";
            const jsonLimpio = texto.replace(/```json|```/g, "").trim();
            LobitoAndroid.onPuterAprendizaje(requestId, jsonLimpio);

        } catch (error) {
            LobitoAndroid.onPuterAprendizaje(requestId, "{}");
        }
    }
};

// ── Función global llamada desde Kotlin vía evaluateJavascript ──
function llamarCerebro(tipo, input, telemetria, requestId) {
    switch(tipo) {
        case "rapido":
            LobitoCerebro.consultarRapido(input, telemetria, requestId);
            break;
        case "contexto":
            LobitoCerebro.analizarContexto(input, requestId);
            break;
        case "fusionar":
            // input = respuestaRapida, telemetria = respuestaProfunda
            LobitoCerebro.fusionar(input, telemetria, requestId);
            break;
        case "aprender":
            LobitoCerebro.aprender(input, telemetria, requestId);
            break;
        default:
            LobitoAndroid.onPuterResponse(requestId, "Tipo desconocido", true);
    }
}

console.log("✅ Lobito Cerebro JS cargado — Puter.js listo");
