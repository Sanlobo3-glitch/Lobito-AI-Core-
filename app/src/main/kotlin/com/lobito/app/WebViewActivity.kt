package com.lobito.app
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lobito.feature.web.WebViewActivity as WebView

class WebViewActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val i = Intent(this, WebView::class.java)
        i.putExtras(intent)
        startActivity(i)
        finish()
    }
}
