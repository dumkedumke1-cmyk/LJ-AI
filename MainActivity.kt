package com.ljai.assistant

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var projectionManager: MediaProjectionManager
    private val captureRequest = 4102
    private val overlayRequest = 4103

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        buildScreen()
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 4104)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(0xFF101522.toInt())
        }

        val title = TextView(this).apply {
            text = "LJ AI"
            textSize = 34f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "LEITOR VISUAL DE JOGOS"
            textSize = 13f
            setTextColor(0xFF9FB4D8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 36)
        }
        status = TextView(this).apply {
            text = "STATUS: AGUARDANDO"
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(12, 22, 12, 22)
        }

        val start = makeButton("INICIAR LEITURA")
        start.setOnClickListener { startReading() }

        val stop = makeButton("PARAR LEITURA")
        stop.setOnClickListener {
            stopService(Intent(this, CaptureService::class.java).setAction(CaptureService.ACTION_STOP))
            status.text = "STATUS: PARADA"
        }

        val info = TextView(this).apply {
            text = "A captura só começa após sua autorização no Android. A primeira versão mede características gerais da tela; ainda não identifica nem prevê resultados do jogo."
            textSize = 13f
            setTextColor(0xFFB9C4D8.toInt())
            setPadding(4, 28, 4, 0)
        }

        root.addView(title, matchWrap())
        root.addView(subtitle, matchWrap())
        root.addView(status, matchWrap())
        root.addView(start, matchWrap(18))
        root.addView(stop, matchWrap(12))
        root.addView(info, matchWrap())
        setContentView(root)
    }

    private fun makeButton(label: String): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 16f
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = top
        }

    private fun startReading() {
        if (!Settings.canDrawOverlays(this)) {
            status.text = "STATUS: AUTORIZAÇÃO DA JANELA FLUTUANTE"
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivityForResult(intent, overlayRequest)
            Toast.makeText(this, "Permita que LJ AI apareça sobre outros apps e toque em INICIAR novamente.", Toast.LENGTH_LONG).show()
            return
        }
        status.text = "STATUS: AGUARDANDO AUTORIZAÇÃO DE CAPTURA"
        startActivityForResult(projectionManager.createScreenCaptureIntent(), captureRequest)
    }

    @Deprecated("Using activity result for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == overlayRequest) {
            status.text = if (Settings.canDrawOverlays(this)) {
                "STATUS: PERMISSÃO CONCEDIDA — TOQUE EM INICIAR"
            } else {
                "STATUS: PERMISSÃO DE SOBREPOSIÇÃO NEGADA"
            }
        } else if (requestCode == captureRequest) {
            if (resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(this, CaptureService::class.java).apply {
                    putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                    putExtra(CaptureService.EXTRA_RESULT_DATA, data)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
                else startService(serviceIntent)
                status.text = "STATUS: SOLICITAÇÃO ENVIADA"
            } else {
                status.text = "STATUS: CAPTURA NÃO AUTORIZADA"
            }
        }
    }
}
