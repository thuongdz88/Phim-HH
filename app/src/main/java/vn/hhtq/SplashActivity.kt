package vn.hhtq

import android.app.Activity
import android.content.Intent
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.ImageView

class SplashActivity : Activity() {
    private var done = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        val iv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(0xFF05031A.toInt())
        }
        setContentView(iv)
        var delay = 1200L
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, R.raw.intro))
                iv.setImageDrawable(d)
                if (d is AnimatedImageDrawable) { d.start(); delay = 2500L }
            } catch (e: Exception) { }
        }
        handler.postDelayed({ next() }, delay)
    }

    private fun next() {
        if (done) return
        done = true
        startActivity(Intent(this, SourcesActivity::class.java))
        finish()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean { next(); return true }
    override fun onKeyDown(k: Int, e: KeyEvent?): Boolean { next(); return true }
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy() }
}
