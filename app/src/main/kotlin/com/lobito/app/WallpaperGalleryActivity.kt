package com.lobito.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.ui.BaseActivity

class WallpaperGalleryActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wallpaper_gallery)

        val wallpapers = listOf(
            R.drawable.bg_bosque_profundo,
            R.drawable.bg_bosque_lobito,
            R.drawable.bg_bosque_lago,
            R.drawable.bg_bottom_sheet_dark,
            R.drawable.welcome_gradient
        )

        val recyclerView = findViewById<RecyclerView>(R.id.rv_wallpapers)
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        
        // Se asume que el adapter está en el mismo paquete o importado
        recyclerView.adapter = WallpaperAdapter(wallpapers) { selectedRes ->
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
