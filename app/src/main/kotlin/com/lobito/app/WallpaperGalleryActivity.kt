package com.lobito.app

import com.lobito.core.ui.theme.LobitoColors

import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.ui.R as CoreR

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lobito.core.ui.BaseActivity

class WallpaperGalleryActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val wallpapers = listOf(
            CoreR.drawable.bg_bosque_profundo,
            CoreR.drawable.bg_bosque_lobito,
            CoreR.drawable.bg_bosque_lago,
            CoreR.drawable.bg_bottom_sheet_dark,
            CoreR.drawable.welcome_gradient
        )

        setContent {
            LobitoTheme(darkTheme = true) {
            WallpaperGallery(wallpapers) { selectedRes ->
                getSharedPreferences("lobito_prefs", Context.MODE_PRIVATE).edit()
                    .putString("fondo_pantalla", "custom")
                    .putInt("saved_custom_res", selectedRes)
                    .apply()

                Toast.makeText(this, "Fondo aplicado", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(intent)
                finish()
            }
                    }
        }
    }
}

@Composable
private fun WallpaperGallery(wallpapers: List<Int>, onSelected: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(8.dp)
    ) {
        items(wallpapers) { resId ->
            Card(
                modifier = Modifier
                    .padding(8.dp)
                    .height(150.dp)
                    .clickable { onSelected(resId) },
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Image(
                    painter = painterResource(resId),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LobitoColors.Gray222),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
