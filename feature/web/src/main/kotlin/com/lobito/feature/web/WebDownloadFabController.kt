package com.lobito.feature.web

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.progressindicator.CircularProgressIndicator

class WebDownloadFabController(
    private val activity: AppCompatActivity,
    private val fabContainer: android.widget.FrameLayout,
    private val fabButton: FloatingActionButton,
    private val fabProgressBar: CircularProgressIndicator
) {
    private val handler = Handler(Looper.getMainLooper())
    private var hideRunnable: Runnable? = null

    fun setup() {
        fabButton.setOnClickListener {
            activity.startActivity(Intent(activity, DownloadActivity::class.java))
            scheduleFabHide(0L)
        }

        DownloadHistory.registerListener(object : DownloadHistory.DownloadStatusListener {
            override fun onStatusChanged() {
                val all          = DownloadHistory.getAll()
                val active       = all.firstOrNull { it.status == DownloadStatus.RUNNING }
                val justFinished = all.firstOrNull {
                    it.status == DownloadStatus.SUCCESSFUL && !it.isReviewed &&
                    (System.currentTimeMillis() - it.timestamp < 60_000)
                }
                activity.runOnUiThread {
                    when {
                        active != null -> {
                            hideRunnable?.let { handler.removeCallbacks(it) }
                            fabContainer.visibility = View.VISIBLE
                            fabContainer.alpha      = 1f
                            fabProgressBar.setProgress(active.progress, true)
                            fabButton.setImageResource(android.R.drawable.stat_sys_download)
                        }
                        justFinished != null -> {
                            fabContainer.visibility = View.VISIBLE
                            fabContainer.alpha      = 1f
                            fabProgressBar.setProgress(100, true)
                            fabButton.setImageResource(android.R.drawable.stat_sys_download_done)
                            fabButton.animate().scaleX(1.15f).scaleY(1.15f).setDuration(150)
                                .withEndAction {
                                    fabButton.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                                }.start()
                            scheduleFabHide(8_000L)
                            DownloadHistory.markAsReviewed(activity)
                        }
                        else -> scheduleFabHide(0L)
                    }
                }
            }
        })
    }

    fun scheduleFabHide(delayMs: Long) {
        hideRunnable?.let { handler.removeCallbacks(it) }
        val r = Runnable {
            fabContainer.animate().alpha(0f).setDuration(400).withEndAction {
                fabContainer.visibility = View.GONE
                fabContainer.alpha      = 1f
            }.start()
        }
        hideRunnable = r
        if (delayMs <= 0L) r.run() else handler.postDelayed(r, delayMs)
    }
}
