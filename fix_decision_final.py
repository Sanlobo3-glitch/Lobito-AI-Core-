path = "app/src/main/kotlin/com/lobito/core/system/Decision.kt"
code = """package com.lobito.core.system

enum class DecisionType { EXECUTE, ASK_USER, IGNORE, LOG_ONLY }
enum class AgentType { SECURITY, NAVIGATION, ASSISTANT, AUTOMATION, LEARNING, SOVEREIGNTY, NONE }

data class Decision(
    val type: DecisionType,
    val agentTarget: AgentType,
    val reason: String,
    val payload: Map<String, Any> = emptyMap()
)
"""
with open(path, "w") as f: f.write(code)
print("[OK] Decision.kt restaurado y corregido.")
