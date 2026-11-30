package vn.hhtq

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var col: LinearLayout
    private lateinit var root: FrameLayout
    private var custom: View? = null
    private var callback: WebChromeClient.CustomViewCallback? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val start = intent.getStringExtra("url") ?: return finish()
        root = FrameLayout(this)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val addr = EditText(this).apply {
            setSingleLine(); inputType = InputType.TYPE_TEXT_VARIATION_URI; imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        }
        val go = Button(this).apply { text = "Đi" }
        val save = Button(this).apply { text = "Lưu trang" }
        val bar = LinearLayout(this).apply { addView(addr); addView(go); addView(save) }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.setSupportMultipleWindows(false)
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(v: WebView, u: String) { addr.setText(u) }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, cb: CustomViewCallback) {
                    custom = view; callback = cb
                    root.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                    col.visibility = View.GONE
                }
                override fun onHideCustomView() { exitFull() }
            }
        }
        val navigate = { web.loadUrl(fixUrl(addr.text.toString())) }
        go.setOnClickListener { navigate() }
        save.setOnClickListener {
            val u = web.url
            if (u != null) {
                saveSource(this, web.title?.takeIf { it.isNotBlank() } ?: u, u)
                Toast.makeText(this, "Đã lưu vào Nguồn của tôi", Toast.LENGTH_SHORT).show()
            }
        }
        addr.setOnEditorActionListener { _, _, _ -> navigate(); true }
        col.addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        col.addView(web, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(col, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(root)
        addr.setText(start)
        web.loadUrl(start)
    }

    private fun exitFull() {
        custom?.let { root.removeView(it) }
        custom = null; callback?.onCustomViewHidden(); callback = null
        col.visibility = View.VISIBLE
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            custom != null -> exitFull()
            web.canGoBack() -> web.goBack()
            else -> super.onBackPressed()
        }
    }

    override fun onPause() { web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }
}
