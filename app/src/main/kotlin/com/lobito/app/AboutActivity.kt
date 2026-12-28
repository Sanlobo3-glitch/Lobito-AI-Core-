package com.lobito.app

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        // Botón físico regresar nativo del encabezado
        findViewById<ImageButton>(R.id.btn_back_about).setOnClickListener {
            finish()
        }

        // Configuración de clics para los contenedores del diseño XML actual
        findViewById<LinearLayout>(R.id.option_user_agreement).setOnClickListener {
            enviarAlVisor("AGREEMENT")
        }

        findViewById<LinearLayout>(R.id.option_privacy_policy).setOnClickListener {
            enviarAlVisor("PRIVACY")
        }

        findViewById<LinearLayout>(R.id.option_disclaimer).setOnClickListener {
            enviarAlVisor("DISCLAIMER")
        }

        findViewById<LinearLayout>(R.id.option_check_updates).setOnClickListener {
            enviarAlVisor("UPDATES")
        }
    }

    private fun enviarAlVisor(documentType: String) {
        val intent = Intent(this, AboutContentActivity::class.java)
        intent.putExtra("CONTENT_TYPE", documentType)
        startActivity(intent)
    }
}
