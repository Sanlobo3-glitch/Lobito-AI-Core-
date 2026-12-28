package com.lobito.feature.web

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.lobito.feature.web.WebConstants.EXTRA_URL
import com.lobito.feature.web.BookmarkManager
import com.lobito.feature.web.WebEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {
    private var listener: HomeInteractionListener? = null
    private lateinit var searchBar: EditText
    private lateinit var quickAccessGrid: GridLayout
    private lateinit var textTime: TextView
    private lateinit var textDate: TextView
    private val ITEM_MARGIN_DP = 16

    override fun onAttach(context: Context) {
        super.onAttach(context)
        listener = (parentFragment as? HomeInteractionListener) ?: (context as? HomeInteractionListener)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)
        searchBar = view.findViewById(R.id.search_input)
        quickAccessGrid = view.findViewById(R.id.quick_access_grid)
        textTime = view.findViewById(R.id.text_time)
        textDate = view.findViewById(R.id.text_date)

        setupTimeAndDate()
        setupSearchListener()
        loadQuickAccessSites()
        return view
    }

    private fun setupTimeAndDate() {
        val sdfTime = SimpleDateFormat("HH:mm", Locale.getDefault())
        val sdfDate = SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", Locale.getDefault())
        val currentDate = Date()
        textTime.text = sdfTime.format(currentDate)
        textDate.text = sdfDate.format(currentDate)
    }

    private fun setupSearchListener() {
        searchBar.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                processSearch(searchBar.text.toString())
                searchBar.clearFocus()
                true
            } else false
        }
    }

    private fun processSearch(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return
        val activityContext = activity ?: return
        val intent = Intent(activityContext, WebViewActivity::class.java).apply {
            putExtra(EXTRA_URL, text)
        }
        activityContext.startActivity(intent)
    }

    private fun loadQuickAccessSites() {
        quickAccessGrid.removeAllViews()
        lifecycleScope.launch(Dispatchers.IO) {
            // BookmarkManager.getFavorites() ahora devuelve List<WebEntry>
            val favorites: List<WebEntry> = BookmarkManager.getFavorites()?.take(8) ?: emptyList()
            
            launch(Dispatchers.Main) {
                val inflater = LayoutInflater.from(context)
                val density = resources.displayMetrics.density
                val marginPx = (ITEM_MARGIN_DP * density).toInt()

                // Especificamos el tipo explícitamente para evitar la ambigüedad de Overload
                favorites.forEach { entry: WebEntry ->
                    val quickAccessItem = inflater.inflate(R.layout.item_quick_access, quickAccessGrid, false) as LinearLayout
                    val icon = quickAccessItem.findViewById<ImageView>(R.id.icon_favicon)
                    val text = quickAccessItem.findViewById<TextView>(R.id.text_title)

                    entry.faviconByteArray?.let {
                        if (it.isNotEmpty()) {
                            val bitmap = BitmapFactory.decodeByteArray(it, 0, it.size)
                            icon.setImageBitmap(bitmap)
                        } else {
                            icon.setImageResource(R.drawable.ic_link)
                        }
                    } ?: run {
                        icon.setImageResource(R.drawable.ic_link)
                        icon.setColorFilter(ContextCompat.getColor(requireContext(), android.R.color.white))
                    }

                    text.text = entry.title.split(" ").firstOrNull() ?: entry.title
                    quickAccessItem.setOnClickListener { processQuickAccessClick(entry.url) }

                    val params = GridLayout.LayoutParams(
                        GridLayout.spec(GridLayout.UNDEFINED, 1f),
                        GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    ).apply {
                        width = 0
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                        setMargins(marginPx, marginPx, marginPx, marginPx)
                    }
                    quickAccessGrid.addView(quickAccessItem, params)
                }
            }
        }
    }

    private fun processQuickAccessClick(url: String) {
        val activityContext = activity ?: return
        val intent = Intent(activityContext, WebViewActivity::class.java).apply {
            putExtra(EXTRA_URL, url)
        }
        activityContext.startActivity(intent)
    }
}
