
package com.ljai.assistant

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import kotlin.concurrent.thread

class CaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var overlay: TextView? = null
    @Volatile private var running = false

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        val channel = "ljai_capture"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channel,
                    "LJ AI captura",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }

        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channel)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setContentTitle("LJ AI está lendo a tela")
            .setContentText("Volte ao aplicativo para parar.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()

        startForeground(1, notification)

        val code = intent?.getIntExtra(
            "resultCode",
            Activity.RESULT_CANCELED
        ) ?: Activity.RESULT_CANCELED

        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("data")
        }

        if (code == Activity.RESULT_OK && data != null) {
            startProjection(code, data)
        } else {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun startProjection(code: Int, data: Intent) {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        reader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        val manager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        projection = manager.getMediaProjection(code, data)

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    stopSelf()
                }
            },
            android.os.Handler(mainLooper)
        )

        display = projection?.createVirtualDisplay(
            "LJAI",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface,
            null,
            null
        )

        showOverlay()
        running = true

        thread(name = "LJAI-frame-reader") {
            while (running) {
                try {
                    val image = reader?.acquireLatestImage()

                    if (image != null) {
                        val plane = image.planes[0]
                        val buffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride

                        var sum = 0L
                        var count = 0

                        for (y in 0 until 12) {
                            for (x in 0 until 12) {
                                val offset =
                                    (y * (height / 12) * rowStride) +
                                    (x * (width / 12) * pixelStride)

                                if (offset + 2 < buffer.limit()) {
                                    val r = buffer.get(offset).toInt() and 255
                                    val g = buffer.get(offset + 1).toInt() and 255
                                    val b = buffer.get(offset + 2).toInt() and 255
                                    sum += (r + g + b) / 3
                                    count++
                                }
                            }
                        }

                        image.close()

                        val brightness =
                            if (count > 0) sum / count else 0

                        overlay?.post {
                            overlay?.text =
                                "LJ AI\nLeitura ativa\nBrilho: $brightness/255"
                        }
                    }

                    Thread.sleep(1000)
                } catch (_: Exception) {
                    Thread.sleep(1000)
                }
            }
        }
    }

    private fun showOverlay() {
        val windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        val view = TextView(this).apply {
            text = "LJ AI\nLeitura ativa"
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xDD17212B.toInt())
            setPadding(18, 14, 18, 14)
        }

        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.END
        params.x = 20
        params.y = 140

        try {
            windowManager.addView(view, params)
            overlay = view
        } catch (_: Exception) {
            overlay = null
        }
    }

    override fun onDestroy() {
        running = false

        try {
            overlay?.let {
                (getSystemService(WINDOW_SERVICE) as WindowManager)
                    .removeView(it)
            }
        } catch (_: Exception) {
        }

        display?.release()
        reader?.close()
        projection?.stop()

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
