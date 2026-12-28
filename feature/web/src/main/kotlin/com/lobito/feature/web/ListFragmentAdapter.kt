package com.lobito.feature.web

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * Adaptador para ViewPager2 en ListActivity que gestiona BookmarkListFragment y HistoryListFragment.
 */
class ListFragmentAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    private val fragments = mutableListOf<Fragment>()
    private val fragmentTitles = mutableListOf<String>()

    /**
     * Añade un fragmento y su título para la pestaña.
     */
    fun addFragment(fragment: Fragment, title: String) {
        fragments.add(fragment)
        fragmentTitles.add(title)
        notifyItemInserted(fragments.size - 1)
    }

    fun getPageTitle(position: Int): String {
        return fragmentTitles[position]
    }

    override fun getItemCount(): Int {
        return fragments.size
    }

    override fun createFragment(position: Int): Fragment {
        return fragments[position]
    }
}
