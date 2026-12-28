package com.lobito.app
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
/** TODO: Migrar a feature:web */
class NewsActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Toast.makeText(this, "Noticias — próximamente", Toast.LENGTH_SHORT).show()
        finish()
    }
}
