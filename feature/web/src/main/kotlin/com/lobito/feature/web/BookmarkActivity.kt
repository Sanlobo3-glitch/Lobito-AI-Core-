package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

@AndroidEntryPoint
class BookmarkActivity : AppCompatActivity() {

    @Inject lateinit var repository: BookmarkRepository
    private lateinit var list: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        // repository inyectado por Hilt

        val bg = Color.parseColor("#0D1117")
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        // Toolbar
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#161B22"))
            setPadding(32, 56, 32, 16)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val btnBack = TextView(this).apply {
            text = "←"; textSize = 22f; setTextColor(Color.WHITE)
            setPadding(16, 0, 24, 0)
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = "⭐ Marcadores"; textSize = 20f; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bar.addView(btnBack); bar.addView(title)

        // Empty view
        emptyView = TextView(this).apply {
            text = "No hay marcadores guardados"
            setTextColor(Color.GRAY)
            textSize = 16f
            setPadding(48, 64, 48, 0)
            visibility = View.GONE
        }

        // RecyclerView
        list = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@BookmarkActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        root.addView(bar)
        root.addView(emptyView)
        root.addView(list)
        setContentView(root)

        loadBookmarks()
    }

    private fun loadBookmarks() {
        val bookmarks = repository.getBookmarks()
        if (bookmarks.isEmpty()) {
            emptyView.visibility = View.VISIBLE
            list.visibility = View.GONE
            return
        }
        emptyView.visibility = View.GONE
        list.visibility = View.VISIBLE
        list.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            inner class BVH(v: View) : RecyclerView.ViewHolder(v) {
                val tvTitle: TextView = v.findViewById(android.R.id.text1)
                val tvUrl:   TextView = v.findViewById(android.R.id.text2)
            }
            override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val v = LinearLayout(this@BookmarkActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(48, 28, 48, 28)
                    setBackgroundColor(Color.parseColor("#0D1117"))
                    // Row: favicon + texts
                    val row = LinearLayout(this@BookmarkActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    }
                    val ivFavicon = android.widget.ImageView(this@BookmarkActivity).apply {
                        id = android.R.id.icon
                        val sz = (36 * resources.displayMetrics.density).toInt()
                        layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = 24 }
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                    }
                    val texts = LinearLayout(this@BookmarkActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    val tv1 = TextView(this@BookmarkActivity).apply {
                        id = android.R.id.text1
                        textSize = 15f; setTextColor(Color.WHITE)
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }
                    val tv2 = TextView(this@BookmarkActivity).apply {
                        id = android.R.id.text2
                        textSize = 12f; setTextColor(Color.parseColor("#8B949E"))
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }
                    val divider = View(this@BookmarkActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 1).apply { topMargin = 8 }
                        setBackgroundColor(Color.parseColor("#21262D"))
                    }
                    texts.addView(tv1); texts.addView(tv2)
                    row.addView(ivFavicon); row.addView(texts)
                    addView(row); addView(divider)
                }
                v.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                return BVH(v)
            }
            override fun getItemCount() = bookmarks.size
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val bvh = holder as BVH
                val bm = bookmarks[position]
                bvh.tvTitle.text = bm.title.ifEmpty { bm.url }
                bvh.tvUrl.text   = bm.url
                // Favicon — usar Google S2 como fallback
                val faviconIv = holder.itemView.findViewById<android.widget.ImageView>(android.R.id.icon)
                faviconIv?.let { iv ->
                    val faviconUrl = try {
                        val host = java.net.URL(bm.url).host
                        "https://www.google.com/s2/favicons?domain=$host&sz=64"
                    } catch (e: Exception) { "" }
                    if (faviconUrl.isNotEmpty()) {
                        Glide.with(this@BookmarkActivity)
                            .load(faviconUrl)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .circleCrop()
                            .placeholder(CoreR.drawable.ic_web)
                            .into(iv)
                    }
                }
                holder.itemView.setOnClickListener {
                    val intent = Intent(this@BookmarkActivity, WebViewActivity::class.java)
                        .putExtra("url", bm.url)
                    startActivity(intent)
                    finish()
                }
                holder.itemView.setOnLongClickListener {
                    android.app.AlertDialog.Builder(this@BookmarkActivity)
                        .setTitle("Eliminar marcador")
                        .setMessage(bm.title.ifEmpty { bm.url })
                        .setPositiveButton("Eliminar") { _, _ ->
                            repository.removeBookmark(bm.url)
                            loadBookmarks()
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                    true
                }
            }
        }
    }
}
