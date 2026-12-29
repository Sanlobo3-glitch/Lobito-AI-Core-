package com.lobito.feature.web
import com.lobito.core.ui.R as CoreR

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.lobito.feature.web.R



/**
 * 🐺 LOBITO — NewsAdapter v2.2 (Corregido)
 */
class NewsAdapter(
    private val articles: MutableList<NewsArticle>,
    private val onArticleClick: (String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_HERO      = 0
        const val TYPE_CARD      = 1
        const val TYPE_MINI      = 2
        const val TYPE_SECTION   = 3
    }

    inner class HeroVH(v: View) : RecyclerView.ViewHolder(v) {
        val image:      ImageView = v.findViewById(R.id.hero_image)
        val title:      TextView  = v.findViewById(R.id.hero_title)
        val source:     TextView  = v.findViewById(R.id.hero_source)
        val favicon:    ImageView = v.findViewById(R.id.hero_favicon)
        val category:   TextView  = v.findViewById(R.id.hero_category)
        val time:       TextView  = v.findViewById(R.id.hero_time)
        val bookmark:   ImageView = v.findViewById(R.id.hero_bookmark)
    }

    inner class CardVH(v: View) : RecyclerView.ViewHolder(v) {
        val image:    ImageView = v.findViewById(R.id.card_image)
        val title:    TextView  = v.findViewById(R.id.card_title)
        val source:   TextView  = v.findViewById(R.id.card_source)
        val favicon:  ImageView = v.findViewById(R.id.card_favicon)
        val time:     TextView  = v.findViewById(R.id.card_time)
        val bookmark: ImageView = v.findViewById(R.id.card_bookmark)
        val category: TextView  = v.findViewById(R.id.card_category)
    }

    inner class MiniVH(v: View) : RecyclerView.ViewHolder(v) {
        val title:    TextView  = v.findViewById(R.id.mini_title)
        val source:   TextView  = v.findViewById(R.id.mini_source)
        val favicon:  ImageView = v.findViewById(R.id.mini_favicon)
        val time:     TextView  = v.findViewById(R.id.mini_time)
        val bookmark: ImageView = v.findViewById(R.id.mini_bookmark)
        val dot:      View      = v.findViewById(R.id.mini_dot)
    }

    inner class SectionVH(v: View) : RecyclerView.ViewHolder(v) {
        val label: TextView = v.findViewById(R.id.section_label)
    }

    override fun getItemCount() = articles.size

    override fun getItemViewType(position: Int): Int {
        val a = articles[position]
        if (a.url == "SECTION_DIVIDER") return TYPE_SECTION
        if (position == 0 && a.imageUrl.isNotBlank()) return TYPE_HERO
        return if (a.imageUrl.isNotBlank()) TYPE_CARD else TYPE_MINI
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HERO    -> HeroVH(inf.inflate(R.layout.item_news_hero,    parent, false))
            TYPE_CARD    -> CardVH(inf.inflate(R.layout.item_news_card,    parent, false))
            TYPE_MINI    -> MiniVH(inf.inflate(R.layout.item_news_mini,    parent, false))
            else         -> SectionVH(inf.inflate(R.layout.item_news_section, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val article = articles[position]
        when (holder) {
            is HeroVH    -> bindHero(holder, article)
            is CardVH    -> bindCard(holder, article)
            is MiniVH    -> bindMini(holder, article)
            is SectionVH -> holder.label.text = article.title
        }
        animateEntry(holder.itemView, position)
    }

    private fun bindHero(h: HeroVH, a: NewsArticle) {
        h.title.text  = a.title
        h.source.text = a.source.ifBlank { a.domain() }
        h.time.text   = a.publishedAt.ifBlank { "Ahora" }
        h.category.visibility = if (a.category.isNotBlank()) View.VISIBLE else View.GONE
        if (a.category.isNotBlank()) h.category.text = a.category.uppercase()

        Glide.with(h.image.context)
            .load(a.imageUrl)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .transition(DrawableTransitionOptions.withCrossFade(300))
            .centerCrop()
            .into(h.image)

        loadFavicon(h.favicon, a, h.favicon.context)
        bindBookmark(h.bookmark, a, h.bookmark.context)
        h.itemView.setOnClickListener { onArticleClick(a.url) }
    }

    private fun bindCard(h: CardVH, a: NewsArticle) {
        h.title.text  = a.title
        h.source.text = a.source.ifBlank { a.domain() }
        h.time.text   = a.publishedAt.ifBlank { "" }
        h.category.visibility = if (a.category.isNotBlank()) View.VISIBLE else View.GONE
        if (a.category.isNotBlank()) h.category.text = a.category.uppercase()

        Glide.with(h.image.context)
            .load(a.imageUrl)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .transition(DrawableTransitionOptions.withCrossFade(200))
            .centerCrop()
            .placeholder(CoreR.drawable.ic_web)
            .into(h.image)

        loadFavicon(h.favicon, a, h.favicon.context)
        bindBookmark(h.bookmark, a, h.bookmark.context)
        h.itemView.setOnClickListener { onArticleClick(a.url) }
    }

    private fun bindMini(h: MiniVH, a: NewsArticle) {
        h.title.text  = a.title
        h.source.text = a.source.ifBlank { a.domain() }
        h.time.text   = a.publishedAt.ifBlank { "" }
        val colors = arrayOf("#A070FF", "#FF6B6B", "#00D4AA", "#FFD700", "#4ECDC4")
        h.dot.setBackgroundColor(Color.parseColor(colors[h.bindingAdapterPosition % colors.size]))

        loadFavicon(h.favicon, a, h.favicon.context)
        bindBookmark(h.bookmark, a, h.bookmark.context)
        h.itemView.setOnClickListener { onArticleClick(a.url) }
    }

    private fun loadFavicon(view: ImageView, a: NewsArticle, ctx: Context) {
        val faviconUrl = a.faviconResolved()
        Glide.with(ctx)
            .load(if (faviconUrl.isNotBlank()) faviconUrl else CoreR.drawable.ic_web)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .circleCrop()
            .placeholder(CoreR.drawable.ic_web)
            .into(view)
    }

    private fun bindBookmark(view: ImageView, a: NewsArticle, ctx: Context) {
        // Corregido: Usamos 'isBookmarked' del modelo si NewsFavoritesManager lo soporta
        // O consultamos directamente al Manager para sincronía total
        val isFav = NewsFavoritesManager.isFavorite(ctx, a.url)
        updateBookmarkIcon(view, isFav)

        view.setOnClickListener {
            NewsFavoritesManager.toggle(ctx, a)
            val nowFav = NewsFavoritesManager.isFavorite(ctx, a.url)
            updateBookmarkIcon(view, nowFav)
            animateBookmark(view)
        }
    }

    private fun updateBookmarkIcon(view: ImageView, saved: Boolean) {
        view.setImageResource(if (saved) CoreR.drawable.ic_bookmark_filled else CoreR.drawable.ic_bookmark_outline)
        view.setColorFilter(Color.parseColor(if (saved) "#A070FF" else "#888888"))
    }

    private fun animateBookmark(view: ImageView) {
        val scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.4f, 1f)
        val scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.4f, 1f)
        AnimatorSet().apply {
            playTogether(scaleX, scaleY)
            duration = 250
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun animateEntry(view: View, position: Int) {
        view.alpha = 0f
        view.translationY = 40f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(350)
            .setStartDelay((position * 60L).coerceAtMost(400L))
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    fun setData(newList: List<NewsArticle>) {
        articles.clear()
        articles.addAll(newList)
        notifyDataSetChanged()
    }
}
