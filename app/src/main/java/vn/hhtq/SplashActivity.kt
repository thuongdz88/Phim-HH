package vn.hhtq

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class SplashActivity : Activity() {
    private var anim: ValueAnimator? = null
    private var done = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val dp = resources.displayMetrics.density
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF05031A.toInt()) }
        val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        root.addView(iv, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        if (Build.VERSION.SDK_INT >= 28) {
            try {
                val d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, R.raw.intro))
                iv.setImageDrawable(d)
                if (d is AnimatedImageDrawable) {
                    d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    d.start()
                }
            } catch (e: Exception) { }
        }

        val label = TextView(this).apply {
            text = "Đang tải... 0%"
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(0xFF4F8CFF.toInt())
            progressBackgroundTintList = ColorStateList.valueOf(0x44FFFFFF)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val side = (48 * dp).toInt()
            setPadding(side, 0, side, (36 * dp).toInt())
            addView(label, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, (8 * dp).toInt()).apply { topMargin = (10 * dp).toInt() })
        }
        root.addView(box, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        setContentView(root)

        anim = ValueAnimator.ofInt(0, 100).apply {
            duration = 3500
            interpolator = LinearInterpolator()
            addUpdateListener { v ->
                val p = v.animatedValue as Int
                bar.progress = p
                label.text = "Đang tải... $p%"
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: Animator) { next() }
            })
            start()
        }
    }

    private fun next() {
        if (done) return
        done = true
        startActivity(Intent(this, SourcesActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        anim?.removeAllListeners()
        anim?.cancel()
        super.onDestroy()
    }
}
