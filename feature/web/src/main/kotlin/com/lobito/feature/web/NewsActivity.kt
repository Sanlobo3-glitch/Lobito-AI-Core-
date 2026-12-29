package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.feature.web.WebViewActivity
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.*
import org.json.JSONArray
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class NewsActivity : AppCompatActivity() {

    private lateinit var newsRecyclerView: RecyclerView
    private lateinit var newsAdapter: NewsAdapter
    private lateinit var tvTitle: TextView
    private lateinit var tvNewsCount: TextView
    private lateinit var filterScrollView: HorizontalScrollView
    private lateinit var filterContainer: LinearLayout
    private lateinit var loadingIndicator: View
    private lateinit var emptyState: View
    private lateinit var btnFavorites: View
    private lateinit var btnRefresh: View

    private var isFetchingNews = false
    private var currentTab = TAB_ALL
    private val allArticles = mutableListOf<NewsArticle>()
    private var currentCategoryFilter = ""
    
    private val newsDao by lazy { NewsDatabase.getDatabase(this).newsDao() }

    companion object {
        const val TAB_ALL       = 0
        const val TAB_FAVORITES = 1
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_news)
        supportActionBar?.hide()

        window.statusBarColor     = Color.parseColor("#0D0D1A")
        window.navigationBarColor = Color.parseColor("#0D0D1A")

        bindViews()
        setupTabs()
        setupRecyclerView()
        setupFilterChips()
        loadNews()
    }

    private fun bindViews() {
        newsRecyclerView  = findViewById(R.id.news_recycler)
        tvTitle           = findViewById(R.id.tv_news_title)
        tvNewsCount       = findViewById(R.id.tv_news_count)
        filterScrollView  = findViewById(R.id.filter_scroll)
        filterContainer   = findViewById(R.id.filter_container)
        loadingIndicator  = findViewById(R.id.news_loading)
        emptyState        = findViewById(R.id.news_empty_state)
        btnFavorites      = findViewById(R.id.btn_tab_favorites)
        btnRefresh        = findViewById(R.id.btn_refresh)

        val today = SimpleDateFormat("EEEE d MMM", Locale.getDefault()).format(Date())
        tvTitle.text = today.replaceFirstChar { it.uppercaseChar() }

        btnRefresh.setOnClickListener {
            it.animate().rotation(it.rotation + 360f).setDuration(500).start()
            fetchNewsFromSources()
        }

        findViewById<View>(R.id.btn_back_news)?.setOnClickListener { finish() }
    }

    private fun setupTabs() {
        val btnAll = findViewById<TextView>(R.id.btn_tab_all)
        val btnFav = findViewById<TextView>(R.id.btn_tab_favorites)

        btnAll.setOnClickListener {
            currentTab = TAB_ALL
            updateTabStyle(btnAll, btnFav as TextView)
            applyCurrentFilter()
        }

        (btnFav as TextView).setOnClickListener {
            currentTab = TAB_FAVORITES
            updateTabStyle(btnFav, btnAll)
            showFavorites()
        }
        updateTabStyle(btnAll, btnFav)
    }

    private fun updateTabStyle(active: TextView, inactive: TextView) {
        active.setTextColor(Color.WHITE)
        active.setBackgroundResource(CoreR.drawable.chip_active)
        inactive.setTextColor(Color.parseColor("#888888"))
        inactive.setBackgroundResource(CoreR.drawable.chip_inactive)
    }

    private fun applyCurrentFilter() {
        if (currentTab != TAB_ALL) return
        val filtered = if (currentCategoryFilter.isBlank()) {
            allArticles
        } else {
            val kw = currentCategoryFilter.lowercase()
            allArticles.filter {
                it.category.lowercase().contains(kw) || it.title.lowercase().contains(kw)
            }
        }
        newsAdapter.setData(filtered)
        updateCount(filtered.size)
        emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showFavorites() {
        val favs = NewsFavoritesManager.getAll(this)
        favs.forEach { it.isBookmarked = true }
        newsAdapter.setData(favs)
        updateCount(favs.size)
        emptyState.visibility = if (favs.isEmpty()) View.VISIBLE else View.GONE
    }

    private val categories = listOf("🌍 Todo", "🔬 Tecnología", "🌐 Mundo", "⚽ Deportes", "💰 Economía", "🎬 Entretenimiento", "🏥 Salud")

    private fun setupFilterChips() {
        categories.forEachIndexed { index, cat ->
            val chip = TextView(this).apply {
                text = cat
                textSize = 12f
                setPadding(32, 14, 32, 14)
                setTextColor(if (index == 0) Color.WHITE else Color.parseColor("#888888"))
                setBackgroundResource(if (index == 0) CoreR.drawable.chip_active else CoreR.drawable.chip_inactive)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 16, 0)
                layoutParams = lp
            }
            chip.setOnClickListener { filterByCategory(cat, chip) }
            filterContainer.addView(chip)
        }
    }

    private fun filterByCategory(category: String, selectedChip: TextView) {
        for (i in 0 until filterContainer.childCount) {
            val chip = filterContainer.getChildAt(i) as? TextView ?: continue
            chip.setTextColor(Color.parseColor("#888888"))
            chip.setBackgroundResource(CoreR.drawable.chip_inactive)
        }
        selectedChip.setTextColor(Color.WHITE)
        selectedChip.setBackgroundResource(CoreR.drawable.chip_active)

        currentCategoryFilter = if (category.startsWith("🌍")) "" else category.substringAfter(" ").trim()

        if (currentTab == TAB_FAVORITES) {
            currentTab = TAB_ALL
            updateTabStyle(findViewById(R.id.btn_tab_all), findViewById(R.id.btn_tab_favorites))
        }
        applyCurrentFilter()
    }

    private fun setupRecyclerView() {
        newsAdapter = NewsAdapter(mutableListOf()) { url ->
            startActivity(Intent(this, WebViewActivity::class.java).apply {
                putExtra("EXTRA_URL", url)
            })
        }
        newsRecyclerView.layoutManager = LinearLayoutManager(this)
        newsRecyclerView.adapter = newsAdapter

        newsRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                val lm = rv.layoutManager as LinearLayoutManager
                val last = lm.findLastVisibleItemPosition()
                if (last >= newsAdapter.itemCount - 5 && !isFetchingNews) {
                    fetchNewsFromSources()
                }
            }
        })
    }

    private fun loadNews() {
        lifecycleScope.launch {
            loadingIndicator.visibility = View.VISIBLE
            
            withContext(Dispatchers.IO) {
                val cachedEntities = newsDao.getCachedNews()
                val cachedArticles = cachedEntities.map { entity ->
                    NewsArticle(
                        title = entity.title,
                        source = entity.source,
                        url = entity.url,
                        imageUrl = entity.imageUrl,
                        publishedAt = entity.publishedAt,
                        category = entity.category
                    )
                }
                if (cachedArticles.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        allArticles.clear()
                        allArticles.addAll(cachedArticles)
                        applyCurrentFilter()
                        loadingIndicator.visibility = View.GONE
                    }
                }
            }
            
            fetchNewsFromSources()
        }
    }

    private fun fetchNewsFromSources() {
        if (isFetchingNews) return
        isFetchingNews = true
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val jsonString = assets.open("news_sources.json").bufferedReader().use { it.readText() }
                val jsonArray  = JSONArray(jsonString)
                val fetched    = mutableListOf<NewsArticle>()

                for (i in 0 until minOf(jsonArray.length(), 25)) {
                    try {
                        val obj = jsonArray.getJSONObject(i)
                        fetched.addAll(parseRss(obj.getString("url"), obj.optString("name", "")))
                    } catch (e: Exception) { continue }
                }

                if (fetched.isNotEmpty()) {
                    val withImage = fetched.filter { it.imageUrl.isNotBlank() && it.imageUrl.startsWith("http") }

                    val entitiesToCache = withImage.map { article ->
                        NewsEntity(
                            url = article.url,
                            title = article.title,
                            source = article.source,
                            imageUrl = article.imageUrl,
                            publishedAt = article.publishedAt,
                            category = article.category
                        )
                    }
                    newsDao.insertNews(entitiesToCache)
                    newsDao.trimOldNews()

                    withContext(Dispatchers.Main) {
                        val merged = (withImage + allArticles).distinctBy { it.url }.take(150)
                        allArticles.clear()
                        allArticles.addAll(merged)

                        if (currentTab == TAB_ALL) applyCurrentFilter()
                        loadingIndicator.visibility = View.GONE
                        isFetchingNews = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        loadingIndicator.visibility = View.GONE
                        isFetchingNews = false
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    loadingIndicator.visibility = View.GONE
                    isFetchingNews = false
                }
            }
        }
    }

    private fun parseRss(urlString: String, sourceName: String): List<NewsArticle> {
        val list = mutableListOf<NewsArticle>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
            val parser  = factory.newPullParser()
            val conn    = URL(urlString).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout    = 8000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 Lobito/2.0")
            parser.setInput(conn.inputStream, "UTF-8")

            var channelTitle = sourceName
            var inItem = false; var title = ""; var link = ""; var img = ""; var pubDate = ""
            var eventType = parser.eventType

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name ?: ""
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when {
                            tag == "item" -> { inItem = true; title = ""; link = ""; img = ""; pubDate = "" }
                            tag == "title" && !inItem -> { try { channelTitle = parser.nextText().trim() } catch(e:Exception){} }
                            tag == "title" && inItem -> title = parser.nextText().trim()
                            tag == "link" && inItem -> try { link = parser.nextText().trim() } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e) }
                            tag == "pubDate" && inItem -> pubDate = formatDate(parser.nextText().trim())
                            tag == "enclosure" && inItem -> img = parser.getAttributeValue(null, "url") ?: ""
                            (tag == "media:content" || tag == "media:thumbnail") && inItem -> if(img.isBlank()) img = parser.getAttributeValue(null, "url") ?: ""
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (tag == "item" && inItem) {
                            if (title.isNotBlank() && link.isNotBlank()) {
                                list.add(NewsArticle(title, channelTitle, link, img, pubDate, inferCategory(title)))
                            }
                            inItem = false
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) { android.util.Log.w("Lobito", "Error no critico", e) }
        return list
    }

    private fun extractSourceFromUrl(url: String): String {
        return try {
            val host = java.net.URL(url).host
            host.removePrefix("www.").split(".").firstOrNull()?.replaceFirstChar { it.uppercaseChar() } ?: host
        } catch (e: Exception) { "Lobito News" }
    }

    private fun formatDate(raw: String): String {
        return try {
            val date = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH).parse(raw)
            if (date != null) {
                val diff = System.currentTimeMillis() - date.time
                when {
                    diff < 3_600_000  -> "${diff / 60_000}m"
                    diff < 86_400_000 -> "${diff / 3_600_000}h"
                    else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(date)
                }
            } else ""
        } catch (e: Exception) { "" }
    }

    private fun inferCategory(title: String): String {
        val t = title.lowercase()
        return when {
            t.containsAny("ia", "ai", "tech", "tecnología", "google", "apple", "robot", "app") -> "Tecnología"
            t.containsAny("fútbol", "futbol", "deporte", "nba", "liga", "gol") -> "Deportes"
            t.containsAny("economía", "bolsa", "bitcoin", "dólar", "finanzas") -> "Economía"
            t.containsAny("salud", "médico", "virus", "vacuna", "oms") -> "Salud"
            t.containsAny("cine", "música", "netflix", "película", "estreno") -> "Entretenimiento"
            else -> "Mundo"
        }
    }

    private fun String.containsAny(vararg words: String) = words.any { this.contains(it) }

    private fun updateCount(count: Int) {
        tvNewsCount.text = if (count > 0) "$count noticias" else ""
    }
}
