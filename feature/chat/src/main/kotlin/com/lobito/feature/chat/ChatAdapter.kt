@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.lobito.feature.chat
import com.lobito.core.ui.R as CoreR

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.speech.tts.TextToSpeech
import android.text.method.LinkMovementMethod
import android.util.Base64
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.lobito.core.database.ChatMessage
import com.lobito.core.ui.theme.LobitoTheme
import com.lobito.core.utils.IntelligenceParser
import io.noties.markwon.Markwon

class ChatAdapter(
    private val markwon: Markwon,
    var tts: TextToSpeech?,
    private var userProfileUri: String?,
    private val onRetry: () -> Unit,
    private val onLongClick: (ChatMessage, Int) -> Unit
) : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DiffCallback()) {
    private var profileCacheKey: Long = System.currentTimeMillis()
    // estado observable para avatar
    private val perfilState = mutableStateOf<Pair<String?, Long>>(userProfileUri to profileCacheKey)

    fun updateUserProfileUri(newUri: String?) {
        if (this.userProfileUri == newUri) return
        this.userProfileUri = newUri
        profileCacheKey = System.currentTimeMillis()
        perfilState.value = newUri to profileCacheKey
    }

    override fun getItemViewType(position: Int) = if (getItem(position).isUser) 1 else 2

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val compose = ComposeView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        val holder = Holder(compose)
        compose.setContent {
            LobitoTheme(darkTheme=true) {
                val msg = holder.msg ?: return@LobitoTheme
                if (viewType == 1) UserItem(msg, perfilState.value) { onLongClick(msg, holder.bindingAdapterPosition) }
                else BotItem(msg, markwon, tts)
            }
        }
        return holder
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        (holder as Holder).msg = getItem(position)
    }

    class Holder(val compose: ComposeView) : RecyclerView.ViewHolder(compose) {
        var msg by mutableStateOf<ChatMessage?>(null)
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(a: ChatMessage, b: ChatMessage) = a.id == b.id
        override fun areContentsTheSame(a: ChatMessage, b: ChatMessage) = a == b
    }
}

@Composable
private fun BotItem(msg: ChatMessage, markwon: Markwon, tts: TextToSpeech?) {
    val ctx = LocalContext.current
    val chartData = remember(msg.text) { LobitoChartParser.parse(msg.text) }
    val plainText = remember(msg.text) {
        if (chartData != null) LobitoChartParser.stripChartBlock(msg.text) else msg.text
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
            Box(Modifier.size(36.dp).background(Color(0xFFEDE7FF), CircleShape), contentAlignment = Alignment.Center) { Image(painterResource(CoreR.drawable.lobito_logo_final), null, Modifier.size(28.dp).clip(CircleShape), contentScale = ContentScale.Crop) }
            Text("LOBITO AI", color = Color(0xFF6A3DF0), fontSize = 11.sp, letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
        }
        if (plainText.isNotBlank()) {
            AndroidView(factory = { c ->
                TextView(c).apply {
                    textSize = 15.5f
                    setLineSpacing(4f, 1.18f)
                    movementMethod = LinkMovementMethod.getInstance()
                    highlightColor = AndroidColor.parseColor("#33BB86FC")
                }
            }, update = { tv ->
                val night = (tv.context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                tv.setTextColor(if (night) AndroidColor.parseColor("#F2F2F2") else AndroidColor.parseColor("#1C1C1E"))
                if (tv.tag != plainText) { tv.tag = plainText; markwon.setMarkdown(tv, plainText) }
            }, modifier = Modifier.fillMaxWidth())
        }
        if (chartData != null) {
            AndroidView(factory = { c -> PieChart(c) }, update = { chart ->
                if (chart.tag != msg.text) { chart.tag = msg.text; renderPieChart(chart, chartData) }
            }, modifier = Modifier.fillMaxWidth().height(260.dp).padding(top = 12.dp))
        }
        FileCards(msg.text)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Start) {
            IconButton(onClick = {
                if (tts?.isSpeaking == true) tts.stop()
                else tts?.speak(IntelligenceParser.cleanForSpeech(plainText), TextToSpeech.QUEUE_FLUSH, null, "LOBITO_TTS_ID")
            }, Modifier.size(44.dp).background(Color(0xFFF1EFF7), CircleShape)) {
                Icon(painterResource(CoreR.drawable.ic_volume_up), null, tint = Color(0xFF7A6AA0), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Lobito", plainText))
                Toast.makeText(ctx, "Copiado", Toast.LENGTH_SHORT).show()
            }, Modifier.size(44.dp).background(Color(0xFFF1EFF7), CircleShape)) {
                Icon(painterResource(CoreR.drawable.ic_copy), null, tint = Color(0xFF7A6AA0), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = {
                ctx.startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, plainText) }, "Compartir"))
            }, Modifier.size(44.dp).background(Color(0xFFF1EFF7), CircleShape)) {
                Icon(painterResource(CoreR.drawable.ic_share), null, tint = Color(0xFF7A6AA0), modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun renderPieChart(chart: PieChart, data: PieChartData) {
    val entries = data.entries.map { (label, value) -> PieEntry(value, label) }
    val dataSet = PieDataSet(entries, "").apply {
        colors = data.colors
        valueTextColor = AndroidColor.WHITE
        valueTextSize = 12f
        valueFormatter = PercentFormatter(chart)
        sliceSpace = 3f
        selectionShift = 8f
    }
    chart.apply {
        this.data = PieData(dataSet)
        description.isEnabled = false
        isDrawHoleEnabled = true
        holeRadius = 40f
        transparentCircleRadius = 45f
        setHoleColor(AndroidColor.TRANSPARENT)
        setTransparentCircleColor(AndroidColor.parseColor("#22FFFFFF"))
        setUsePercentValues(true)
        isRotationEnabled = true
        legend.apply {
            textColor = AndroidColor.parseColor("#DDDDDD")
            textSize = 11f
            isWordWrapEnabled = true
        }
        if (data.title.isNotBlank()) {
            centerText = data.title
            setCenterTextColor(AndroidColor.WHITE)
            setCenterTextSize(13f)
        }
        setBackgroundColor(AndroidColor.TRANSPARENT)
        animateY(800)
        invalidate()
    }
}

@Composable
private fun UserItem(msg: ChatMessage, perfil: Pair<String?, Long>, onLong: () -> Unit) {
    val displayText = remember(msg.text) { msg.text.removePrefix("[WEB_RESULT]:").trim() }
    val bitmaps = remember(msg.base64Image) {
        val b64 = msg.base64Image
        if (b64.isNullOrBlank()) emptyList()
        else b64.split(",").filter { it.isNotBlank() }.mapNotNull { encoded ->
            try {
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }
        }
    }
    var zoomIndex by remember { mutableStateOf<Int?>(null) }

    Row(Modifier.fillMaxWidth().padding(start = 64.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Top) {
        Column(
            Modifier.weight(1f, fill = false).padding(end = 10.dp)
                .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)).background(Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFF9D6BFF))))
                .combinedClickable(onClick = {}, onLongClick = onLong)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            val fileName = msg.fileName
            val mime = msg.fileMimeType ?: ""
            if (!fileName.isNullOrBlank() && !mime.startsWith("image")) {
                Row(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0x33FFFFFF))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(emojiForMime(mime, fileName), fontSize = 20.sp)
                    Text(fileName, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
                }
                Spacer(Modifier.height(6.dp))
            }
            if (bitmaps.isNotEmpty()) {
                // grid 3 columnas como GridLayout original
                bitmaps.chunked(3).forEach { fila ->
                    Row {
                        fila.forEach { bmp ->
                            val idx = bitmaps.indexOf(bmp)
                            Image(bmp.asImageBitmap(), null,
                                Modifier.size(82.dp).padding(1.dp).clip(RoundedCornerShape(8.dp))
                                    .clickable { zoomIndex = idx },
                                contentScale = ContentScale.Crop)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (displayText.isNotBlank())
                Text(displayText, color = Color.White, fontSize = 15.5.sp, lineHeight = 22.sp)
        }
        AndroidView(factory = { c -> ImageView(c).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
            update = { iv ->
                val (uri, key) = perfil
                if (uri != null) Glide.with(iv.context).load(android.net.Uri.parse(uri))
                    .signature(ObjectKey(key)).skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .placeholder(R.drawable.ic_user).error(R.drawable.ic_user)
                    .circleCrop().into(iv)
                else iv.setImageResource(R.drawable.ic_user)
            },
            modifier = Modifier.size(36.dp).offset(y = (-12).dp).clip(CircleShape))
    }

    zoomIndex?.let { start ->
        ZoomDialog(bitmaps, start) { zoomIndex = null }
    }
}

@Composable
private fun ZoomDialog(bitmaps: List<Bitmap>, start: Int, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(initialPage = start) { bitmaps.size }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                var scale by remember(page) { mutableStateOf(1f) }
                var offset by remember(page) { mutableStateOf(Offset.Zero) }
                val state = rememberTransformableState { zoom, pan, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    offset += pan
                }
                Image(bitmaps[page].asImageBitmap(), null,
                    Modifier.fillMaxSize()
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y)
                        .transformable(state),
                    contentScale = ContentScale.Fit)
            }
            Text("${pager.currentPage + 1} / ${bitmaps.size}", color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp))
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                Icon(painterResource(android.R.drawable.ic_menu_close_clear_cancel), null, tint = Color.White)
            }
        }
    }
}

private fun emojiForMime(mime: String, name: String) = when {
    mime.contains("pdf") -> "📄"
    mime.contains("excel") || mime.contains("spreadsheet") || name.endsWith(".xls") || name.endsWith(".xlsx") -> "📊"
    mime.contains("word") || mime.contains("document") || name.endsWith(".doc") || name.endsWith(".docx") -> "📝"
    mime.contains("xml") || name.endsWith(".xml") -> "🗂️"
    mime.contains("text") || name.endsWith(".txt") -> "📃"
    mime.contains("zip") || mime.contains("rar") -> "🗜️"
    mime.contains("audio") -> "🎵"
    mime.contains("video") -> "🎬"
    else -> "📎"
}

@Composable
private fun FileCard(emoji: String, title: String, subtitle: String, color: Color, onDownload: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1EFF7)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(color, CircleShape), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 20.sp) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = Color(0xFF1C1C1E), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Color(0xFF8A8A93), fontSize = 12.sp)
        }
        IconButton(onClick = onDownload, Modifier.size(44.dp).background(color, CircleShape)) {
            Icon(painterResource(CoreR.drawable.ic_download), null, tint = Color.White, modifier = Modifier.padding(6.dp))
        }
    }
}

@Composable
private fun FileCards(text: String) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as android.app.Application
    fun toast(name: String?) { Toast.makeText(ctx, if (name != null) "Guardado en Descargas: $name" else "No se pudo guardar", Toast.LENGTH_LONG).show() }
    if (text.contains("```csv")) FileCard("📗", "Excel", "Tabla lista para descargar", Color(0xFF1D7A3A)) { toast(XlsxWriter.saveFromResponse(app, text)) }
    if (Regex("```(documento|document|doc|docx|word|pdf|markdown|md|texto)").containsMatchIn(text)) {
        FileCard("📘", "Word", "Documento editable .docx", Color(0xFF2B579A)) { toast(DocWriter.saveOne(app, text, false)) }
        FileCard("📕", "PDF", "Documento listo para compartir", Color(0xFFC62828)) { toast(DocWriter.saveOne(app, text, true)) }
    }
    val zipCount = Regex("```archivo:").findAll(text).count()
    if (zipCount > 0) FileCard("🗜", "ZIP", "$zipCount archivo(s) en un paquete", Color(0xFF8E6D00)) { toast(ZipWriter.saveFromResponse(app, text)) }
}
