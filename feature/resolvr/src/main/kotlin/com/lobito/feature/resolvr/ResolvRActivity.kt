package com.lobito.feature.resolvr

import com.lobito.core.ui.theme.LobitoTheme

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lobito.core.database.CaseEntity
import com.lobito.core.utils.ProfileManager

@AndroidEntryPoint
class ResolvRActivity : ComponentActivity() {
    private val viewModel: ResolvRViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val userFirstName = ProfileManager.getUserFirstName(this)
        val targetSessionId = "SESSION_\${userFirstName.uppercase().trim()}"
        viewModel.loadCasesForSession(targetSessionId)

        setContent {
            LobitoTheme(darkTheme = true) {
            val dbCases   by viewModel.casesState.collectAsState()
            val totalXP   by viewModel.totalXP.collectAsState()
            val levelInfo by viewModel.levelInfo.collectAsState()
            val levelUpEvent by viewModel.levelUpEvent.collectAsState()

            Box(modifier = Modifier.fillMaxSize()) {
                ResolvRScreen(
                    cases    = dbCases,
                    totalXP  = totalXP,
                    onDeleteCase = { id -> viewModel.deleteCase(id) },
                    onLaunchChat = {
                        startActivity(Intent(this@ResolvRActivity, ResolvRChatActivity::class.java))
                    }
                )

                // ── Level Up Overlay ──────────────────────────────────
                AnimatedVisibility(
                    visible = levelUpEvent != null,
                    enter = fadeIn(tween(300)),
                    exit  = fadeOut(tween(400))
                ) {
                    levelUpEvent?.let { level ->
                        LevelUpOverlay(
                            level = level,
                            title = levelInfo.title,
                            onDismiss = { viewModel.clearLevelUpEvent() }
                        )
                    }
                }
            }
                    }
        }
    }
}
