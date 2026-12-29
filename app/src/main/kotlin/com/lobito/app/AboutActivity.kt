package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.ui.R as CoreR

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LobitoTheme(darkTheme = true) {
            AboutScreen(
                onBack = { finish() },
                onOption = { enviarAlVisor(it) }
            )
                    }
        }
    }

    private fun enviarAlVisor(documentType: String) {
        val intent = Intent(this, AboutContentActivity::class.java)
        intent.putExtra("CONTENT_TYPE", documentType)
        startActivity(intent)
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit, onOption: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LobitoColors.Gray121212)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(
                    painter = painterResource(android.R.drawable.ic_menu_revert),
                    contentDescription = "Regresar",
                    tint = Color.White
                )
            }
            Text(
                "Información del Sistema",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(CoreR.drawable.lobitoai_con_luna),
                contentDescription = "Lobito AI Icono Oficial con Luna",
                modifier = Modifier.size(120.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text("Lobito AI Core", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Versión Semicolumnar 2.0.1", color = LobitoColors.GrayMid, fontSize = 14.sp)
        }

        Spacer(Modifier.height(40.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(LobitoColors.Gray1E)
                .padding(4.dp)
        ) {
            AboutOption("📋  Acuerdo de Usuario", Color.White, false) { onOption("AGREEMENT") }
            HorizontalDivider(color = LobitoColors.GrayDark, thickness = 1.dp)
            AboutOption("👤  Política de Privacidad", Color.White, false) { onOption("PRIVACY") }
            HorizontalDivider(color = LobitoColors.GrayDark, thickness = 1.dp)
            AboutOption("📝  Descargo de Responsabilidad", Color.White, false) { onOption("DISCLAIMER") }
            HorizontalDivider(color = LobitoColors.GrayDark, thickness = 1.dp)
            AboutOption("📅  Buscar Actualizaciones", LobitoColors.BlueBootstrap, true) { onOption("UPDATES") }
        }
    }
}

@Composable
private fun AboutOption(text: String, color: Color, bold: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text,
            color = color,
            fontSize = 16.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}
