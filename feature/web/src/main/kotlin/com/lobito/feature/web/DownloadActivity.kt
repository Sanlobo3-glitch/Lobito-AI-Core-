package com.lobito.feature.web
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
class DownloadActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val bg = Color.parseColor("#0D1117")
        window.statusBarColor = bg; window.navigationBarColor = bg
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#161B22")); setPadding(32, 56, 32, 16)
        }
        val btnBack = TextView(this).apply {
            text = "\u2190"; textSize = 22f; setTextColor(Color.WHITE)
            setPadding(16, 0, 16, 0); setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = "Descargas"; textSize = 20f; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bar.addView(btnBack); bar.addView(title)
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 32) }
        scroll.addView(list); root.addView(bar); root.addView(scroll)
        setContentView(root)
        DownloadHistory.init(this)
        lifecycleScope.launch(Dispatchers.IO) {
            val items = DownloadHistory.getAll()
            withContext(Dispatchers.Main) {
                if (items.isEmpty()) {
                    list.addView(TextView(this@DownloadActivity).apply {
                        text = "No hay descargas"; setTextColor(Color.GRAY)
                        textSize = 16f; setPadding(32, 48, 32, 0)
                    })
                } else {
                    items.forEach { item ->
                        val row = LinearLayout(this@DownloadActivity).apply {
                            orientation = LinearLayout.VERTICAL; setPadding(32, 20, 32, 20)
                        }
                        row.addView(TextView(this@DownloadActivity).apply {
                            text = item.title.ifBlank { item.url }
                            setTextColor(Color.WHITE); textSize = 14f
                            maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                        })
                        row.addView(TextView(this@DownloadActivity).apply {
                            text = item.status.name; setTextColor(Color.parseColor("#58A6FF")); textSize = 12f
                        })
                        list.addView(row)
                    }
                }
            }
        }
    }
}
