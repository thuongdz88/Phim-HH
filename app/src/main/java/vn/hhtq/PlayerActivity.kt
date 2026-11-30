package vn.hhtq

import android.app.Activity
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

val BOOST_DB = intArrayOf(0, 4, 8, 12)

class PlayerActivity : Activity() {
    private var player: ExoPlayer? = null
    private var enhancer: LoudnessEnhancer? = null
    private lateinit var label: TextView
    private lateinit var view: PlayerView
    private var level = 2

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        level = getSharedPreferences("src", MODE_PRIVATE).getInt("boost", 2).coerceIn(0, BOOST_DB.size - 1)
        view = PlayerView(this).apply { controllerShowTimeoutMs = 4000; isFocusable = true }
        label = TextView(this).apply {
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x99000000.toInt())
            setPadding(28, 14, 28, 14)
            visibility = View.GONE
        }
        val root = FrameLayout(this)
        root.addView(view)
        root.addView(label, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP or Gravity.END).apply { setMargins(0, 40, 40, 0) })
        setContentView(root)
        view.requestFocus()

        val url = intent.getStringExtra("url") ?: return finish()
        val p = ExoPlayer.Builder(this)
            .setSeekBackIncrementMs(10000)
            .setSeekForwardIncrementMs(10000)
            .build()
        p.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) { applyBoost(audioSessionId) }
        })
        p.setMediaItem(MediaItem.fromUri(url))
        p.prepare()
        p.playWhenReady = true
        view.player = p
        player = p
        applyBoost(p.audioSessionId)
    }

    private fun applyBoost(id: Int) {
        if (id <= 0) return
        try {
            enhancer?.release()
            val e = LoudnessEnhancer(id)
            e.setTargetGain(BOOST_DB[level] * 100)
            e.setEnabled(BOOST_DB[level] > 0)
            enhancer = e
        } catch (e: Exception) { }
    }

    private fun cycle() {
        level = (level + 1) % BOOST_DB.size
        getSharedPreferences("src", MODE_PRIVATE).edit().putInt("boost", level).apply()
        applyBoost(player?.audioSessionId ?: 0)
        label.text = "Âm lượng thêm: +${BOOST_DB[level]} dB"
        label.visibility = View.VISIBLE
        label.removeCallbacks(hide)
        label.postDelayed(hide, 2500)
    }

    private val hide = Runnable { label.visibility = View.GONE }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        when (e.keyCode) {
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_SETTINGS, KeyEvent.KEYCODE_PROG_YELLOW -> {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) cycle()
                return true
            }
        }
        return super.dispatchKeyEvent(e)
    }

    override fun onDestroy() {
        enhancer?.release()
        player?.release()
        super.onDestroy()
    }
}
