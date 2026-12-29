package com.lobito.feature.chat
import com.lobito.core.ui.R as CoreR

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.PointF
import android.speech.tts.TextToSpeech
import android.text.method.LinkMovementMethod
import android.util.Base64
import android.view.*
import android.widget.*
import androidx.gridlayout.widget.GridLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.android.material.imageview.ShapeableImageView
import com.lobito.core.database.ChatMessage
import com.lobito.core.utils.IntelligenceParser
import io.noties.markwon.Markwon

class ChatAdapter(
    private val markwon: Markwon,
    private val tts: TextToSpeech?,
    private var userProfileUri: String?,
    private val onRetry: () -> Unit,
    private val onLongClick: (ChatMessage, Int) -> Unit
) : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DiffCallback()) {

    private var profileCacheKey: Long = System.currentTimeMillis()

    fun updateUserProfileUri(newUri: String?) {
        if (this.userProfileUri == newUri) return
        this.userProfileUri = newUri
        profileCacheKey = System.currentTimeMillis()
        for (i in 0 until itemCount) {
            if (getItem(i).isUser) notifyItemChanged(i, "PROFILE")
        }
    }

    override fun getItemViewType(position: Int) = if (getItem(position).isUser) 1 else 2

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        if (viewType == 1)
            UserViewHolder(LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_user, parent, false))
        else
            BotViewHolder(LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_bot, parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = getItem(position)
        if (holder is UserViewHolder) {
            holder.bind(msg, userProfileUri, profileCacheKey)
            holder.itemView.setOnLongClickListener { onLongClick(msg, position); true }
        } else if (holder is BotViewHolder) {
            holder.bind(msg, markwon, tts)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains("PROFILE") && holder is UserViewHolder)
            holder.refreshAvatar(userProfileUri, profileCacheKey)
        else
            super.onBindViewHolder(holder, position, payloads)
    }

    class BotViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val txtMsg   : TextView    = view.findViewById(R.id.text_message_bot)
        private val btnSpeak : ImageButton = view.findViewById(R.id.btn_speak_bot)
        private val btnCopy  : ImageButton = view.findViewById(R.id.btn_copy_bot)
        private val btnShare : ImageButton = view.findViewById(R.id.btn_share_bot)
        private val botIcon  : ImageView   = view.findViewById(R.id.image_message_bot_icon)
        private val pieChart : PieChart    = view.findViewById(R.id.chat_pie_chart)

        fun bind(msg: ChatMessage, markwon: Markwon, tts: TextToSpeech?) {
            val ctx = itemView.context
            val night = (ctx.resources.configuration.uiMode
                    and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            txtMsg.setTextColor(if (night) Color.parseColor("#F2F2F2") else Color.parseColor("#1C1C1E"))

            botIcon.setImageResource(CoreR.drawable.lobito_logo_final)

            val chartData = LobitoChartParser.parse(msg.text)
            if (chartData != null) {
                val cleanText = LobitoChartParser.stripChartBlock(msg.text)
                if (cleanText.isNotBlank()) {
                    markwon.setMarkdown(txtMsg, cleanText)
                    txtMsg.visibility = View.VISIBLE
                } else {
                    txtMsg.visibility = View.GONE
                }
                pieChart.visibility = View.VISIBLE
                renderPieChart(pieChart, chartData)
            } else {
                pieChart.visibility = View.GONE
                markwon.setMarkdown(txtMsg, msg.text)
                txtMsg.visibility = View.VISIBLE
            }

            txtMsg.movementMethod = LinkMovementMethod.getInstance()
            txtMsg.highlightColor = Color.parseColor("#33BB86FC")

            val plainText = if (chartData != null)
                LobitoChartParser.stripChartBlock(msg.text)
            else msg.text

            btnSpeak.setOnClickListener {
                if (tts?.isSpeaking == true) {
                    tts.stop()
                } else {
                    val cleanForSpeech = IntelligenceParser.cleanForSpeech(plainText)
                    tts?.speak(cleanForSpeech, TextToSpeech.QUEUE_FLUSH, null, "LOBITO_TTS_ID")
                }
            }

            btnCopy.setOnClickListener {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Lobito", plainText))
                Toast.makeText(ctx, "Copiado", Toast.LENGTH_SHORT).show()
            }
            btnShare.setOnClickListener {
                ctx.startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, plainText)
                    }, "Compartir"
                ))
            }
        }

        private fun renderPieChart(chart: PieChart, data: PieChartData) {
            val entries = data.entries.map { (label, value) -> PieEntry(value, label) }
            val dataSet = PieDataSet(entries, "").apply {
                colors = data.colors
                valueTextColor = Color.WHITE
                valueTextSize  = 12f
                valueFormatter = PercentFormatter(chart)
                sliceSpace     = 3f
                selectionShift = 8f
            }
            val pieData = PieData(dataSet)
            chart.apply {
                this.data        = pieData
                description.isEnabled = false
                isDrawHoleEnabled     = true
                holeRadius            = 40f
                transparentCircleRadius = 45f
                setHoleColor(Color.TRANSPARENT)
                setTransparentCircleColor(Color.parseColor("#22FFFFFF"))
                setUsePercentValues(true)
                isRotationEnabled = true
                legend.apply {
                    textColor = Color.parseColor("#DDDDDD")
                    textSize  = 11f
                    isWordWrapEnabled = true
                }
                if (data.title.isNotBlank()) {
                    centerText = data.title
                    setCenterTextColor(Color.WHITE)
                    setCenterTextSize(13f)
                }
                setBackgroundColor(Color.TRANSPARENT)
                animateY(800)
                invalidate()
            }
        }
    }

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val txtMsg    : TextView           = view.findViewById(R.id.message_text)
        private val imgAvatar : ShapeableImageView = view.findViewById(R.id.img_user_avatar_msg)
        private val gridImages: GridLayout         = view.findViewById(R.id.grid_images_user)
        private val chipFile  : LinearLayout       = view.findViewById(R.id.container_file_chip)
        private val txtEmoji  : TextView           = view.findViewById(R.id.txt_file_emoji)
        private val txtFileName: TextView          = view.findViewById(R.id.txt_file_name)

        fun bind(msg: ChatMessage, profileUri: String?, cacheKey: Long) {
            val displayText = msg.text.removePrefix("[WEB_RESULT]:").trim()
            txtMsg.text = displayText
            txtMsg.visibility = if (displayText.isBlank()) View.GONE else View.VISIBLE
            gridImages.removeAllViews()
            val b64 = msg.base64Image
            if (!b64.isNullOrBlank()) {
                val parts = b64.split(",").filter { it.isNotBlank() }
                val bitmaps = parts.mapNotNull { encoded ->
                    try {
                        val bytes = Base64.decode(encoded, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (_: Exception) { null }
                }
                gridImages.visibility = View.VISIBLE
                bitmaps.forEachIndexed { index, bmp ->
                    val iv = ImageView(itemView.context).apply {
                        layoutParams = GridLayout.LayoutParams().apply {
                            width = dpToPx(82); height = dpToPx(82); setMargins(3,3,3,3)
                        }
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        setImageBitmap(bmp)
                        clipToOutline = true
                        outlineProvider = object : ViewOutlineProvider() {
                            override fun getOutline(v: View, o: android.graphics.Outline) =
                                o.setRoundRect(0, 0, v.width, v.height, dpToPx(8).toFloat())
                        }
                        setOnClickListener { openZoomDialog(context, bitmaps, index) }
                    }
                    gridImages.addView(iv)
                }
            } else {
                gridImages.visibility = View.GONE
            }
            val fileName = msg.fileName
            val mime     = msg.fileMimeType ?: ""
            if (!fileName.isNullOrBlank() && !mime.startsWith("image")) {
                chipFile.visibility = View.VISIBLE
                txtFileName.text    = fileName
                txtEmoji.text       = emojiForMime(mime, fileName)
            } else {
                chipFile.visibility = View.GONE
            }
            refreshAvatar(profileUri, cacheKey)
        }

        fun refreshAvatar(profileUri: String?, cacheKey: Long) {
            if (profileUri != null) {
                Glide.with(itemView.context)
                    .load(android.net.Uri.parse(profileUri))
                    .signature(ObjectKey(cacheKey))
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .placeholder(R.drawable.ic_user)
                    .error(R.drawable.ic_user)
                    .circleCrop()
                    .into(imgAvatar)
            } else {
                imgAvatar.setImageResource(R.drawable.ic_user)
            }
        }

        private fun openZoomDialog(context: Context, bitmaps: List<Bitmap>, startIndex: Int) {
            val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            dialog.setContentView(R.layout.dialog_image_zoom)
            dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            val vp      = dialog.findViewById<ViewPager2>(R.id.viewpager_zoom)
            val counter = dialog.findViewById<TextView>(R.id.txt_image_counter)
            val close   = dialog.findViewById<ImageButton>(R.id.btn_close_zoom)
            vp.adapter  = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, vt: Int) = object : RecyclerView.ViewHolder(
                    LayoutInflater.from(parent.context).inflate(R.layout.item_zoom_image, parent, false)) {}
                override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
                    val iv = h.itemView.findViewById<ImageView>(R.id.img_zoom_full)
                    iv.setImageBitmap(bitmaps[pos])
                    iv.scaleType = ImageView.ScaleType.MATRIX
                    attachZoomTouch(iv, bitmaps[pos])
                }
                override fun getItemCount() = bitmaps.size
            }
            vp.setCurrentItem(startIndex, false)
            counter.text = "${startIndex + 1} / ${bitmaps.size}"
            vp.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(p: Int) { counter.text = "${p+1} / ${bitmaps.size}" }
            })
            close.setOnClickListener { dialog.dismiss() }
            dialog.show()
        }

        private fun attachZoomTouch(iv: ImageView, bitmap: Bitmap) {
            val matrix = Matrix(); val saved = Matrix()
            val start = PointF(); val mid = PointF()
            var oldDist = 1f; var mode = 0
            iv.post {
                val s = minOf(iv.width.toFloat() / bitmap.width, iv.height.toFloat() / bitmap.height)
                matrix.setScale(s, s)
                matrix.postTranslate((iv.width - bitmap.width * s) / 2f, (iv.height - bitmap.height * s) / 2f)
                iv.imageMatrix = matrix
            }
            iv.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { saved.set(matrix); start.set(e.x, e.y); mode = 1 }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        oldDist = spacing(e)
                        if (oldDist > 5f) { saved.set(matrix); midPoint(mid, e); mode = 2 }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (mode == 1) { matrix.set(saved); matrix.postTranslate(e.x - start.x, e.y - start.y) }
                        else if (mode == 2) {
                            val nd = spacing(e)
                            if (nd > 5f) {
                                val sc = (nd / oldDist).coerceIn(scale(matrix) / 5f, 5f / scale(matrix))
                                matrix.set(saved); matrix.postScale(sc, sc, mid.x, mid.y)
                            }
                        }
                        iv.imageMatrix = matrix
                    }
                    else -> mode = 0
                }; true
            }
        }
        private fun spacing(e: MotionEvent) = if (e.pointerCount < 2) 0f else
            Math.sqrt(((e.getX(0)-e.getX(1)).let{it*it} + (e.getY(0)-e.getY(1)).let{it*it}).toDouble()).toFloat()
        private fun midPoint(p: PointF, e: MotionEvent) { p.set((e.getX(0)+e.getX(1))/2f, (e.getY(0)+e.getY(1))/2f) }
        private fun scale(m: Matrix): Float { val v = FloatArray(9); m.getValues(v); return v[Matrix.MSCALE_X] }
        private fun emojiForMime(mime: String, name: String) = when {
            mime.contains("pdf") -> "📄"
            mime.contains("excel")||mime.contains("spreadsheet")||name.endsWith(".xls")||name.endsWith(".xlsx") -> "📊"
            mime.contains("word")||mime.contains("document")||name.endsWith(".doc")||name.endsWith(".docx") -> "📝"
            mime.contains("xml")||name.endsWith(".xml") -> "🗂️"
            mime.contains("text")||name.endsWith(".txt") -> "📃"
            mime.contains("zip")||mime.contains("rar") -> "🗜️"
            mime.contains("audio") -> "🎵"
            mime.contains("video") -> "🎬"
            else -> "📎"
        }
        private fun dpToPx(dp: Int) = (dp * itemView.context.resources.displayMetrics.density).toInt()
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(a: ChatMessage, b: ChatMessage) = a.id == b.id
        override fun areContentsTheSame(a: ChatMessage, b: ChatMessage) = a == b
    }
}
