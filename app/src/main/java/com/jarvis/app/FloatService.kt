package com.jarvis.app

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class FloatService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: LinearLayout? = null
    private lateinit var bp: WindowManager.LayoutParams
    private lateinit var pp: WindowManager.LayoutParams

    override fun onBind(i: android.content.Intent?): IBinder? = null

    private fun lp(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START }

    @SuppressLint("ClickableViewAccessibility", "SetJavaScriptEnabled")
    override fun onCreate() {
        super.onCreate()
        val ch = "jarvis"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(ch, "Jarvis", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, ch).setContentTitle("Jarvis activo").setSmallIcon(android.R.drawable.ic_dialog_info).build())

        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density

        // Burbuja
        val b = TextView(this).apply {
            text = "J"; textSize = 22f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#0A6FA0")); setStroke((3 * d).toInt(), Color.parseColor("#2FD0FF")) }
        }
        bp = lp((56 * d).toInt(), (56 * d).toInt()).apply { x = 20; y = 300 }
        bubble = b
        wm.addView(b, bp)

        // Panel
        val w = WebView(this).apply {
            settings.javaScriptEnabled = true
            setBackgroundColor(Color.BLACK)
            loadUrl("http://127.0.0.1:8080")
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#06304F"))
            setPadding((8 * d).toInt(), (4 * d).toInt(), (8 * d).toInt(), (4 * d).toInt())
        }
        val title = TextView(this).apply { text = "JARVIS  (arrastra aquí)"; setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        fun btn(t: String) = TextView(this).apply { text = t; textSize = 20f; setTextColor(Color.parseColor("#2FD0FF")); setPadding((14 * d).toInt(), 0, (14 * d).toInt(), 0) }
        val mini = btn("—"); val plus = btn("+"); val less = btn("−")
        bar.addView(title); bar.addView(less); bar.addView(plus); bar.addView(mini)
        val p = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(bar); addView(w, LinearLayout.LayoutParams(-1, 0, 1f)) }
        panel = p
        pp = lp((360 * d).toInt(), (240 * d).toInt()).apply { x = 40; y = 200; flags = 0 }
        p.visibility = View.GONE
        wm.addView(p, pp)

        // Arrastrar burbuja / tocar para abrir
        var sx = 0; var sy = 0; var tx = 0f; var ty = 0f; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = bp.x; sy = bp.y; tx = e.rawX; ty = e.rawY; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt(); val dy = (e.rawY - ty).toInt()
                    if (Math.abs(dx) > 8 || Math.abs(dy) > 8) moved = true
                    bp.x = sx + dx; bp.y = sy + dy; wm.updateViewLayout(b, bp)
                }
                MotionEvent.ACTION_UP -> if (!moved) { p.visibility = View.VISIBLE; b.visibility = View.GONE }
            }
            true
        }
        // Arrastrar panel desde la barra
        bar.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = pp.x; sy = pp.y; tx = e.rawX; ty = e.rawY }
                MotionEvent.ACTION_MOVE -> { pp.x = sx + (e.rawX - tx).toInt(); pp.y = sy + (e.rawY - ty).toInt(); wm.updateViewLayout(p, pp) }
            }
            true
        }
        mini.setOnClickListener { p.visibility = View.GONE; b.visibility = View.VISIBLE }
        plus.setOnClickListener { pp.width = (pp.width * 1.15).toInt(); pp.height = (pp.height * 1.15).toInt(); wm.updateViewLayout(p, pp) }
        less.setOnClickListener { pp.width = (pp.width * 0.87).toInt(); pp.height = (pp.height * 0.87).toInt(); wm.updateViewLayout(p, pp) }
    }

    override fun onDestroy() {
        bubble?.let { wm.removeView(it) }
        panel?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
