package com.lobito.feature.web

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.lobito.core.ui.BaseActivity
import com.lobito.core.utils.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HistoryActivity : BaseActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val repo = HistoryRepository(this)
        setContent {
            var reload by remember { mutableIntStateOf(0) }
            var entries by remember { mutableStateOf<List<HistoryRepository.HistoryRow>>(emptyList()) }
            fun clearHistory() {
                lifecycleScope.launch(Dispatchers.IO) {
                    repo.clearAll()
                    withContext(Dispatchers.Main) {
                        reload++
                        Toast.makeText(this@HistoryActivity, "Historial limpio", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            LaunchedEffect(reload) {
                entries = withContext(Dispatchers.IO) { repo.getRecentHistory(100) }
            }
            val grouped = entries.groupBy { entry ->
                val cal = Calendar.getInstance().apply { timeInMillis = entry.timestamp }
                val today = Calendar.getInstance()
                val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                when {
                    cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) && cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "Hoy"
                    cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) && cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Ayer"
                    else -> SimpleDateFormat("d 'de' MMMM", Locale.getDefault()).format(Date(entry.timestamp))
                }
            }
            Column(Modifier.fillMaxSize().background(Color(0xFF0D1117)).systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("\u2190", color = Color.White, fontSize = 24.sp, modifier = Modifier.clickable { finish() }.padding(end = 16.dp))
                    Text("Historial", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                LazyColumn(Modifier.weight(1f)) {
                    grouped.forEach { (header, itemsInGroup) ->
                        item {
                            Text(header, color = Color(0xFF58A6FF), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                        items(itemsInGroup) { entry ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    setResult(RESULT_OK, intent.putExtra("url", entry.url))
                                    finish()
                                }.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Favicon(entry.faviconBytes)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.title.ifBlank { entry.url }, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.url, color = Color(0xFF8B949E), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(entry.timestamp)), color = Color.Gray, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Button(
                    onClick = { clearHistory() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) { Text("Limpiar Historial", color = Color.White) }
            }
        }
    }
}

@Composable
fun Favicon(bytes: ByteArray?) {
    val bitmap = remember(bytes) {
        if (bytes != null && bytes.isNotEmpty()) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(36.dp))
    } else {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Text("\uD83C\uDF10", fontSize = 20.sp)
        }
    }
}

@Composable
fun Favicon(url: String, bytes: ByteArray? = null) {
    Favicon(bytes)
}
